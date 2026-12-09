package com.human.common.gameplay.power.grid;

import com.human.common.gameplay.power.PowerNode;
import com.human.common.gameplay.power.diag.PowerDiagnostics;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One connected power network and its per-tick accounting. Each tick: poll every node once, serve consumers from
 * producers first, cover any shortfall from stores, extract from producers exactly what was delivered, then charge
 * stores from leftover generation (so batteries never charge and discharge on one tick). When short, consumers are
 * served by priority, split proportionally within a band, then a rotating second pass gives the remainder to
 * all-or-nothing machines that got nothing, so they take turns instead of all stopping.
 */
public class PowerGrid {

    private final Set<PowerNode.PowerConsumer> consumers;

    private final Set<PowerNode.PowerProducer> producers;

    private final Set<PowerNode.PowerStore> stores;

    /**
     * Reused across ticks and never escapes this class (grids tick on the server thread), to avoid allocating lists per
     * grid per tick.
     */
    private final List<Offer<PowerNode.PowerProducer>> supplyBuffer;

    private final List<Offer<PowerNode.PowerConsumer>> demandBuffer;

    /**
     * Two output buffers on purpose: {@code chargeStores} passes its list back into {@code drawFromProducers}, and a
     * shared buffer would be cleared mid-iteration, leaving producers unbilled and minting power.
     */
    private final List<Offer<PowerNode.PowerProducer>> unusedBuffer;

    private final List<Offer<PowerNode.PowerProducer>> unusedBufferNested;

    private long lastGenerated = -1L;

    private long lastDelivered = -1L;

    private long lastDemand = -1L;

    private long lastStored = -1L;

    private int diagnosticTicks;

    /**
     * Generation offered on the last tick this grid ran, so machines can ask "is there power here?" without polling
     * every producer again.
     */
    private long lastSupply;

    private net.minecraft.world.level.Level diagnosticLevel;

    /** Set by the manager so a log line can name the dimension. Diagnostics only; nothing else reads it. */
    public void setDiagnosticLevel(net.minecraft.world.level.Level level) {
        this.diagnosticLevel = level;
    }

    public PowerGrid() {
        this.consumers = new HashSet<>();
        this.producers = new HashSet<>();
        this.stores = new HashSet<>();
        this.supplyBuffer = new ArrayList<>();
        this.demandBuffer = new ArrayList<>();
        this.unusedBuffer = new ArrayList<>();
        this.unusedBufferNested = new ArrayList<>();
    }

    public void add(PowerNode node) {
        switch (node) {
            case PowerNode.PowerStore powerStore -> stores.add(powerStore);
            case PowerNode.PowerConsumer powerConsumer -> consumers.add(powerConsumer);
            case PowerNode.PowerProducer powerProducer -> producers.add(powerProducer);
        }
    }

    public void remove(PowerNode node) {
        switch (node) {
            case PowerNode.PowerStore powerStore -> stores.remove(powerStore);
            case PowerNode.PowerConsumer powerConsumer -> consumers.remove(powerConsumer);
            case PowerNode.PowerProducer powerProducer -> producers.remove(powerProducer);
        }
    }

    /** True when nothing is wired into this grid, so the manager can drop it. */
    public boolean isEmpty() {
        return consumers.isEmpty() && producers.isEmpty() && stores.isEmpty();
    }

    /** One node and the single number it gave us this tick. */
    private record Offer<T>(
        T node,
        long amount
    ) {}

    public void tick() {
        // Idle fast path: with no consumers and no storage there is nothing to move, so skip polling the producers.
        if (consumers.isEmpty() && stores.isEmpty()) {
            return;
        }

        // Step 1: poll once. Everything below works from these snapshots, never a fresh call.
        var supply = supplyBuffer;

        supply.clear();

        var totalSupply = 0L;

        for (var producer : producers) {
            var available = Math.max(0L, producer.getAvailablePower());

            if (available > 0L) {
                supply.add(new Offer<>(producer, available));
                totalSupply += available;
            }
        }

        var demand = demandBuffer;

        demand.clear();

        var totalDemand = 0L;
        var criticalDemand = 0L;

        for (var consumer : consumers) {
            // A device bound to a fuse panel is powered through the panel only, never by cable.
            if (isOnFusePanel(consumer)) {
                continue;
            }

            var requested = Math.max(0L, consumer.getRequestedPower());

            if (requested > 0L) {
                demand.add(new Offer<>(consumer, requested));
                totalDemand += requested;

                if (consumer.getPowerPriority() <= PowerNode.PRIORITY_CRITICAL) {
                    criticalDemand += requested;
                }
            }
        }

        lastSupply = totalSupply;

        if (totalDemand == 0L) {
            chargeStores(supply);
            return;
        }

        // Steps 2 and 3: producers first, then top up from stores.
        var budget = Math.min(totalDemand, totalSupply);
        var fromStores = 0L;

        if (budget < totalDemand) {
            fromStores = drawFromStores(totalDemand - budget, Math.max(0L, criticalDemand - totalSupply));
            budget += fromStores;
        }

        if (budget <= 0L) {
            return;
        }

        // Step 4: deliver, and count what was really taken.
        var delivered = distribute(demand, budget, totalDemand, shortageTurn++);

        // Step 5: pay for exactly what was delivered, producers first, stores only for the rest. Store power withdrawn
        // in
        // step 3 that a consumer declined must go back, or power is destroyed.
        var fromProducers = Math.min(delivered, totalSupply);
        var storePowerUsed = Math.max(0L, delivered - fromProducers);
        var unspentStorePower = fromStores - storePowerUsed;

        var unusedSupply = drawFromProducers(supply, fromProducers, unusedBuffer);

        if (unspentStorePower > 0L) {
            returnToStores(unspentStorePower);
        }

        // Generation nobody wanted tops up storage, extracted from producers as the stores accept it. Store totals are
        // only
        // measured for the diagnostics log, and only when it is on.
        var diagnostics = PowerDiagnostics.isEnabled();
        var storedBefore = diagnostics ? totalStored() : 0L;

        chargeStores(unusedSupply);

        if (diagnostics) {
            report(totalSupply, delivered, fromStores, totalStored() - storedBefore);
        }
    }

    private long totalStored() {
        var total = 0L;

        for (var store : stores) {
            total += Math.max(0L, store.getStoredPower());
        }

        return total;
    }

    /** Writes one diagnostic line, but only when something moved or the heartbeat is due. */
    private void report(long generated, long delivered, long fromStores, long toStores) {
        var stored = totalStored();
        var demand = 0L;

        for (var consumer : consumers) {
            if (!isOnFusePanel(consumer)) {
                demand += Math.max(0L, consumer.getRequestedPower());
            }
        }

        var moved = generated != lastGenerated
            || delivered != lastDelivered
            || demand != lastDemand
            || stored != lastStored;

        diagnosticTicks++;

        if (!moved && diagnosticTicks % PowerDiagnostics.heartbeatTicks() != 0) {
            return;
        }

        lastGenerated = generated;
        lastDelivered = delivered;
        lastDemand = demand;
        lastStored = stored;

        PowerDiagnostics.logTick(
            System.identityHashCode(this) & 0xFFFF,
            diagnosticDimension(),
            // No position: PowerNode exposes none. Dimension plus node counts identify a grid well enough.
            null,
            producers.size(),
            consumers.size(),
            stores.size(),
            generated,
            demand,
            delivered,
            fromStores,
            toStores,
            stored
        );
    }

    private String diagnosticDimension() {
        return diagnosticLevel == null ? "?" : diagnosticLevel.dimension().location().toString();
    }

    /** Rotates the shortage pass's first consumer every tick (see distribute). */
    private int shortageTurn;

    /**
     * Hands out {@code budget} across the consumers: priority bands in order, proportional inside a band.
     *
     * @return the total actually accepted, which may be less than the budget if consumers refuse it
     */
    private static long distribute(
        List<Offer<PowerNode.PowerConsumer>> demand,
        long budget,
        long totalDemand,
        int turn
    ) {
        var delivered = 0L;
        var remaining = budget;

        if (budget >= totalDemand) {
            // Everyone gets what they asked for; no ordering needed.
            for (var entry : demand) {
                delivered += Math.max(0L, entry.node().receivePower(entry.amount()));
            }

            return delivered;
        }

        // Short. Lower priority number is served first. The sort is skipped when every consumer shares a priority, the
        // common case.
        var uniformPriority = true;
        var firstPriority = demand.get(0).node().getPowerPriority();

        for (var entry : demand) {
            if (entry.node().getPowerPriority() != firstPriority) {
                uniformPriority = false;
                break;
            }
        }

        List<Offer<PowerNode.PowerConsumer>> ordered;

        if (uniformPriority) {
            ordered = demand;
        } else {
            ordered = new ArrayList<>(demand);
            ordered.sort(Comparator.comparingInt(entry -> entry.node().getPowerPriority()));
        }

        // Machines on PowerConsumerBlockEntity take their full request or nothing, so a proportional share in a
        // shortage is
        // always refused. A second pass gives what the split left to the band's consumers that got nothing, each its
        // full
        // request while it fits, from a turn that rotates every tick. A consumer that took part power is never offered
        // twice.
        var accepted = new long[ordered.size()];
        var index = 0;

        while (index < ordered.size() && remaining > 0L) {
            var priority = ordered.get(index).node().getPowerPriority();
            var bandEnd = index;
            var bandDemand = 0L;

            while (bandEnd < ordered.size() && ordered.get(bandEnd).node().getPowerPriority() == priority) {
                bandDemand += ordered.get(bandEnd).amount();
                bandEnd++;
            }

            var bandBudget = Math.min(remaining, bandDemand);

            for (var entry = index; entry < bandEnd && remaining > 0L; entry++) {
                var offer = ordered.get(entry);
                // Proportional share of this band's budget, never more than remaining.
                var share = bandDemand == 0L
                    ? 0L
                    : Math.min(remaining, Math.floorDiv(offer.amount() * bandBudget, bandDemand));

                if (share <= 0L) {
                    continue;
                }

                var took = Math.max(0L, Math.min(share, offer.node().receivePower(share)));

                accepted[entry] = took;
                delivered += took;
                remaining -= took;
            }

            // Second pass: what the split left, to this band's consumers that got nothing, in rotating turn.
            var bandSize = bandEnd - index;

            for (var step = 0; step < bandSize && remaining > 0L; step++) {
                var entry = index + Math.floorMod(turn + step, bandSize);

                if (accepted[entry] > 0L) {
                    continue;
                }

                var offer = ordered.get(entry);
                var give = Math.min(remaining, offer.amount());
                var took = Math.max(0L, Math.min(give, offer.node().receivePower(give)));

                accepted[entry] = took;
                delivered += took;
                remaining -= took;
            }

            index = bandEnd;
        }

        return delivered;
    }

    /**
     * Takes exactly {@code owed} from producers, in order.
     *
     * @return what each producer still has on offer and has NOT been extracted for
     */
    private List<Offer<PowerNode.PowerProducer>> drawFromProducers(
        List<Offer<PowerNode.PowerProducer>> supply,
        long owed,
        List<Offer<PowerNode.PowerProducer>> out
    ) {
        var remaining = owed;
        var unused = out;

        unused.clear();

        for (var offer : supply) {
            if (remaining <= 0L) {
                // Not extracted: untaken generation is simply never produced.
                unused.add(offer);
                continue;
            }

            var take = Math.min(remaining, offer.amount());
            var extracted = Math.max(0L, Math.min(take, offer.node().extractPower(take)));

            remaining -= extracted;

            if (offer.amount() > extracted) {
                unused.add(new Offer<>(offer.node(), offer.amount() - extracted));
            }
        }

        return unused;
    }

    /** Puts store power back that was withdrawn for a consumer which then declined it. */
    private void returnToStores(long amount) {
        var remaining = amount;

        for (var store : stores) {
            if (remaining <= 0L) {
                break;
            }

            remaining -= Math.max(0L, store.receivePower(remaining));
        }
    }

    /**
     * Takes what the producers could not cover, primaries before reserves. The sort is skipped when all share a band.
     */
    private long drawFromStores(long needed, long criticalShortfall) {
        var remaining = needed;
        var drawn = 0L;

        // Pass 1: unreserved power only, which any machine may use.
        for (var store : orderedStores()) {
            if (remaining <= 0L) {
                break;
            }

            if (store.getStorePriority() == PowerNode.STORE_NEVER_DISCHARGES) {
                continue;
            }

            var usable = Math.max(0L, store.getStoredPower() - Math.max(0L, store.getReservedPower()));

            if (usable <= 0L) {
                continue;
            }

            var extracted = Math.max(0L, store.extractPower(Math.min(remaining, usable)));

            drawn += extracted;
            remaining -= extracted;
        }

        // Pass 2: emergency reserves, only for what Critical machines still lack. distribute() serves Critical first,
        // so
        // reserve power can never reach a Normal or Low machine.
        var reserveAllowance = Math.min(remaining, Math.max(0L, criticalShortfall - drawn));

        for (var store : orderedStores()) {
            if (reserveAllowance <= 0L) {
                break;
            }

            if (store.getStorePriority() == PowerNode.STORE_NEVER_DISCHARGES || store.getReservedPower() <= 0L) {
                continue;
            }

            var extracted = Math.max(0L, store.extractPower(reserveAllowance));

            drawn += extracted;
            reserveAllowance -= extracted;
        }

        return drawn;
    }

    /** Stores in discharge order. Returns the live set untouched when they all share a band. */
    private Iterable<PowerNode.PowerStore> orderedStores() {
        if (stores.size() < 2) {
            return stores;
        }

        var first = Integer.MIN_VALUE;
        var mixed = false;

        for (var store : stores) {
            var priority = store.getStorePriority();

            if (first == Integer.MIN_VALUE) {
                first = priority;
            } else if (priority != first) {
                mixed = true;
                break;
            }
        }

        if (!mixed) {
            return stores;
        }

        var ordered = new ArrayList<>(stores);

        ordered.sort(Comparator.comparingInt(PowerNode.PowerStore::getStorePriority));

        return ordered;
    }

    /** Banks leftover generation; stores are charged and producers billed for exactly that amount. */
    private void chargeStores(List<Offer<PowerNode.PowerProducer>> supply) {
        var surplus = 0L;

        for (var offer : supply) {
            surplus += offer.amount();
        }

        if (surplus <= 0L) {
            return;
        }

        var remaining = surplus;

        // Same order as discharge: primaries fill first, so reserves only top up from what is genuinely spare.
        for (var store : orderedStores()) {
            if (remaining <= 0L) {
                break;
            }

            remaining -= Math.max(0L, store.receivePower(remaining));
        }

        // Writes to the nested buffer: supply here is unusedBuffer, which must not be cleared mid-iteration.
        drawFromProducers(supply, surplus - remaining, unusedBufferNested);
    }

    public void addAll(Collection<? extends PowerNode> nodes) {
        nodes.forEach(this::add);
    }

    public void removeAll(Collection<? extends PowerNode> nodes) {
        nodes.forEach(this::remove);
    }

    /**
     * Whether this grid could power a machine right now: something generated last tick, or a dischargeable store holds
     * charge. Reads last tick's numbers only, so any machine may call it; it drives the ON light, not delivery.
     */
    public boolean hasSupply() {
        if (lastSupply > 0L) {
            return true;
        }

        for (var store : stores) {
            if (store.getStorePriority() != PowerNode.STORE_NEVER_DISCHARGES && store.getStoredPower() > 0L) {
                return true;
            }
        }

        return false;
    }

    /** One reading of the whole grid, for the wiring tool. Polls every node, so only call it from a player action. */
    public Snapshot snapshot() {
        var generation = 0L;
        var demand = 0L;
        var stored = 0L;
        var capacity = 0L;

        for (var producer : producers) {
            generation += Math.max(0L, producer.getAvailablePower());
        }

        for (var consumer : consumers) {
            if (!isOnFusePanel(consumer)) {
                demand += Math.max(0L, consumer.getRequestedPower());
            }
        }

        for (var store : stores) {
            stored += Math.max(0L, store.getStoredPower());
            capacity += Math.max(0L, store.getCapacity());
        }

        return new Snapshot(producers.size(), consumers.size(), stores.size(), generation, demand, stored, capacity);
    }

    public record Snapshot(
        int producers,
        int consumers,
        int stores,
        long generation,
        long demand,
        long stored,
        long capacity
    ) {}

    public Set<PowerNode.PowerConsumer> getConsumers() {
        return Collections.unmodifiableSet(consumers);
    }

    public Set<PowerNode.PowerProducer> getProducers() {
        return Collections.unmodifiableSet(producers);
    }

    public Set<PowerNode.PowerStore> getStores() {
        return Collections.unmodifiableSet(stores);
    }

    /** A consumer bound to a fuse panel draws through the panel, so every grid it touches by cable leaves it out. */
    private static boolean isOnFusePanel(PowerNode.PowerConsumer consumer) {
        return consumer instanceof com.human.common.gameplay.block.entity.power.PowerConsumerBlockEntity device
            && device.getFusePanel() != null;
    }
}
