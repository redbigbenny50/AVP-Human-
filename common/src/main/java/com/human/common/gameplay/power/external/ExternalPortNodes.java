package com.human.common.gameplay.power.external;

import com.human.common.gameplay.power.PowerNode;
import org.jetbrains.annotations.Nullable;

/**
 * Stand-ins our grid uses for another mod's block on a cable face: {@link Consumer} (OUT, a machine we power),
 * {@link Producer} (IN, a generator feeding us) or {@link Store} (BOTH, a battery). Two-way blocks are stores, or the
 * grid would pour power in and pull it straight back every tick. 1 unit = 1 FE; at most {@value #MAX_PER_TICK} a tick
 * per face either way.
 */
public final class ExternalPortNodes {

    public static final long MAX_PER_TICK = 1_000_000L;

    private ExternalPortNodes() {}

    /** The node for this face in this mode, or null when the face connects nothing. */
    public static @Nullable PowerNode create(ExternalEnergy.Port port, PortMode mode) {
        if (!port.present() || mode == PortMode.OFF) {
            return null;
        }

        return switch (mode) {
            case OUT -> port.canReceive() ? new Consumer(port) : null;
            case IN -> port.canExtract() ? new Producer(port) : null;
            case BOTH -> port.canReceive() && port.canExtract() ? new Store(port) : null;
            default -> port.canReceive() && port.canExtract()
                ? new Store(port)
                : port.canReceive() ? new Consumer(port) : port.canExtract() ? new Producer(port) : null;
        };
    }

    /** Our grid powers their block. It may accept less than offered - the grid takes back the rest. */
    public static final class Consumer implements PowerNode.PowerConsumer {

        private final ExternalEnergy.Port port;

        Consumer(ExternalEnergy.Port port) {
            this.port = port;
        }

        @Override
        public long getRequestedPower() {
            return port.present() ? Math.max(0L, port.receive(MAX_PER_TICK, true)) : 0L;
        }

        @Override
        public long receivePower(long maxAmount) {
            return port.present() ? Math.max(0L, port.receive(Math.min(maxAmount, MAX_PER_TICK), false)) : 0L;
        }
    }

    /** Their block feeds our grid. */
    public static final class Producer implements PowerNode.PowerProducer {

        private final ExternalEnergy.Port port;

        Producer(ExternalEnergy.Port port) {
            this.port = port;
        }

        @Override
        public long getAvailablePower() {
            return port.present() ? Math.max(0L, port.extract(MAX_PER_TICK, true)) : 0L;
        }

        @Override
        public long extractPower(long maxAmount) {
            return port.present() ? Math.max(0L, port.extract(Math.min(maxAmount, MAX_PER_TICK), false)) : 0L;
        }
    }

    /** Their battery, used as one of ours. */
    public static final class Store implements PowerNode.PowerStore {

        private final ExternalEnergy.Port port;

        Store(ExternalEnergy.Port port) {
            this.port = port;
        }

        @Override
        public long getStoredPower() {
            return port.present() ? port.stored() : 0L;
        }

        @Override
        public long getCapacity() {
            return port.present() ? port.capacity() : 0L;
        }

        @Override
        public long getRequestedPower() {
            return port.present() ? Math.max(0L, port.receive(MAX_PER_TICK, true)) : 0L;
        }

        @Override
        public long receivePower(long maxAmount) {
            return port.present() ? Math.max(0L, port.receive(Math.min(maxAmount, MAX_PER_TICK), false)) : 0L;
        }

        @Override
        public long getAvailablePower() {
            return port.present() ? Math.max(0L, port.extract(MAX_PER_TICK, true)) : 0L;
        }

        @Override
        public long extractPower(long maxAmount) {
            return port.present() ? Math.max(0L, port.extract(Math.min(maxAmount, MAX_PER_TICK), false)) : 0L;
        }
    }
}
