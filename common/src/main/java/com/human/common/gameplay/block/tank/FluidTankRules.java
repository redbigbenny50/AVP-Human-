package com.human.common.gameplay.block.tank;

/**
 * The tank's limits: square footprint 1 x 1 to 5 x 5, 1 to 32 tall, 64 buckets per block, so the biggest tank holds
 * 51,200 buckets. Kept here until avp_human has a config system. 51.2 million mB fits NeoForge's int millibuckets; the
 * Fabric bridge converts droplets in long.
 */
public final class FluidTankRules {

    public static final int MAX_WIDTH = 5;

    public static final int MAX_HEIGHT = 32;

    public static final int BUCKETS_PER_BLOCK = 64;

    public static final int MB_PER_BLOCK = BUCKETS_PER_BLOCK * 1000;

    /**
     * A re-form only looks at blocks that could share a tank with the block that changed: within {@code MAX_WIDTH - 1}
     * sideways and {@code MAX_HEIGHT - 1} up or down, plus the whole of any existing tank reaching into that box. So
     * the work per place or break is bounded by the tank size limits, never by the size of a tank farm.
     */
    public static final int REFORM_REACH_XZ = MAX_WIDTH - 1;

    public static final int REFORM_REACH_Y = MAX_HEIGHT - 1;

    private FluidTankRules() {}
}
