package com.human.common.gameplay.power;

public sealed interface PowerNode {

    non-sealed interface PowerConsumer extends PowerNode {

        /**
         * Returns how much power this consumer wants to receive this tick.
         */
        long getRequestedPower();

        /**
         * Called by the power grid to offer power to this consumer.
         *
         * @param maxAmount the maximum amount offered
         * @return the amount actually accepted
         */
        long receivePower(long maxAmount);

        /**
         * Serving order when the grid cannot meet demand: lower is served first, and consumers sharing a priority split
         * what is left proportionally. Anything whose failure is irreversible (a cryotube's occupant) belongs below
         * {@value #PRIORITY_DEFAULT}; machines that can simply wait belong above it.
         */
        default int getPowerPriority() {
            return PRIORITY_DEFAULT;
        }
    }

    /** Life support and anything else whose failure is irreversible. */
    int PRIORITY_CRITICAL = 0;

    int PRIORITY_DEFAULT = 100;

    /** Work that can wait for a better tick: furnaces, fabricators, chargers. */
    int PRIORITY_DEFERRABLE = 200;

    non-sealed interface PowerProducer extends PowerNode {

        /**
         * Returns how much power this producer is willing to provide this tick.
         */
        long getAvailablePower();

        /**
         * Called by the power grid to extract power from this producer.
         *
         * @param maxAmount the maximum amount to extract
         * @return the actual amount extracted
         */
        long extractPower(long maxAmount);
    }

    non-sealed interface PowerStore extends PowerNode, PowerConsumer, PowerProducer {

        long getStoredPower();

        /**
         * The most this store can hold. Read by the wiring tool's grid readout and nothing else - the grid itself never
         * needs it, because a store already caps what it asks for in {@link PowerConsumer#getRequestedPower()}.
         */
        default long getCapacity() {
            return 0L;
        }

        /**
         * Discharge order when the grid is short: lower goes first, and {@link #STORE_NEVER_DISCHARGES} never gives
         * power up. A reserve store sits in a higher band, so it gives nothing while any primary has charge and takes
         * over when they run dry or a cut cable leaves it alone on its grid - no detector block needed.
         */
        default int getStorePriority() {
            return STORE_PRIMARY;
        }

        /**
         * How much of the stored power is held back for CRITICAL machines only - the emergency reserve module. The grid
         * never draws this part for anything else: it is only drawn to cover what Critical machines still lack once
         * generators and every store's unreserved power have been used.
         */
        default long getReservedPower() {
            return 0L;
        }
    }

    /** Discharges whenever the grid is short. */
    int STORE_PRIMARY = 0;

    /** Holds its charge until every primary is empty or gone. */
    int STORE_RESERVE = 100;

    /** A pure sink: charges, never discharges. Compared with ==, so it must not collide with a real band. */
    int STORE_NEVER_DISCHARGES = Integer.MAX_VALUE;
}
