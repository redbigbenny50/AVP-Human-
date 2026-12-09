package com.human.common.gameplay.power.external;

import com.human.common.gameplay.power.PowerNode;

/**
 * A cable face that offers energy to another mod's block that only pushes or pulls (Flux Networks plugs, Pipez pipes,
 * many generators). Made only where the cable could not reach into the block itself and the face is not OFF, so
 * nothing connects twice. Two buffers bridge it: pushed-in power waits for the grid as a producer; the outbound buffer
 * is filled at lowest priority, sized to about twice recent demand (at least {@value #MIN_OUTBOUND}, at most
 * {@link ExternalPortNodes#MAX_PER_TICK}). 1 unit = 1 FE; buffered power is lost when the face goes.
 */
public final class ExposedCableFace {

    /** The smallest outbound buffer, so a puller that starts from nothing finds something on its first try. */
    public static final long MIN_OUTBOUND = 1_000L;

    private final boolean receives;

    private final boolean gives;

    private long inbound;

    private long outbound;

    /** Pulled since the grid last filled the outbound buffer. */
    private long pulledSinceFill;

    /** A slowly falling high-water mark of how much is pulled per tick - what the outbound buffer is sized from. */
    private long recentDemand;

    private final Inbound inboundNode = new Inbound();

    private final Outbound outboundNode = new Outbound();

    private ExposedCableFace(boolean receives, boolean gives) {
        this.receives = receives;
        this.gives = gives;
    }

    /** The face for this mode, or null when the face offers nothing (OFF). */
    public static ExposedCableFace forMode(PortMode mode) {
        return switch (mode) {
            case OFF -> null;
            case IN -> new ExposedCableFace(true, false);
            case OUT -> new ExposedCableFace(false, true);
            default -> new ExposedCableFace(true, true);
        };
    }

    public PowerNode.PowerProducer inboundNode() {
        return inboundNode;
    }

    public PowerNode.PowerConsumer outboundNode() {
        return outboundNode;
    }

    public boolean canReceive() {
        return receives;
    }

    public boolean canExtract() {
        return gives;
    }

    /** Another mod pushes {@code amount} in; returns how much was taken. */
    public long receive(long amount, boolean simulate) {
        if (!receives || amount <= 0L) {
            return 0L;
        }
        var taken = Math.min(amount, ExternalPortNodes.MAX_PER_TICK - inbound);
        if (taken <= 0L) {
            return 0L;
        }
        if (!simulate) {
            inbound += taken;
        }
        return taken;
    }

    /** Another mod pulls up to {@code amount} out; returns how much it got. */
    public long extract(long amount, boolean simulate) {
        if (!gives || amount <= 0L) {
            return 0L;
        }
        var given = Math.min(amount, outbound);
        if (given <= 0L) {
            return 0L;
        }
        if (!simulate) {
            outbound -= given;
            pulledSinceFill += given;
        }
        return given;
    }

    /** What a pulling block sees as "stored" on this face. */
    public long stored() {
        return outbound;
    }

    public long capacity() {
        return ExternalPortNodes.MAX_PER_TICK;
    }

    /** For Fabric's transactions: everything an aborted transfer must put back. */
    public long[] snapshot() {
        return new long[] { inbound, outbound, pulledSinceFill };
    }

    public void restore(long[] snapshot) {
        inbound = snapshot[0];
        outbound = snapshot[1];
        pulledSinceFill = snapshot[2];
    }

    /** Power pushed in by another mod, handed to our grid. */
    private final class Inbound implements PowerNode.PowerProducer {

        @Override
        public long getAvailablePower() {
            return inbound;
        }

        @Override
        public long extractPower(long maxAmount) {
            var taken = Math.min(maxAmount, inbound);
            inbound -= Math.max(0L, taken);
            return Math.max(0L, taken);
        }
    }

    /** Our grid fills what another mod pulls - after every machine of ours has been served. */
    private final class Outbound implements PowerNode.PowerConsumer {

        @Override
        public long getRequestedPower() {
            if (!gives) {
                return 0L;
            }
            var target = Math.max(MIN_OUTBOUND, Math.min(ExternalPortNodes.MAX_PER_TICK, Math.max(recentDemand, pulledSinceFill) * 2L));
            return Math.max(0L, target - outbound);
        }

        @Override
        public long receivePower(long maxAmount) {
            // Once per tick that the grid fills us: fold this tick's pulls into the slowly falling demand mark.
            recentDemand = Math.max(pulledSinceFill, recentDemand - recentDemand / 20L);
            pulledSinceFill = 0L;

            var accepted = Math.max(0L, Math.min(maxAmount, getRequestedPower()));
            outbound += accepted;
            return accepted;
        }

        @Override
        public int getPowerPriority() {
            return PowerNode.PRIORITY_DEFERRABLE;
        }
    }
}
