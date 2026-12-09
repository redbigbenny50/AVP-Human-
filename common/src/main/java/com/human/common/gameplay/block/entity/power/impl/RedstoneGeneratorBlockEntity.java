package com.human.common.gameplay.block.entity.power.impl;

import com.human.common.gameplay.block.entity.power.PowerNodeBlockEntity;
import com.human.common.gameplay.power.PowerNode;
import com.human.common.registry.init.HumanBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The redstone generator: an endless but small power source, {@link #OUTPUT} FE a tick with no fuel or conditions.
 * Enough for one low-power device such as a desk terminal. Like every producer, it offers its output each tick and the
 * grid takes what it needs.
 */
public class RedstoneGeneratorBlockEntity extends PowerNodeBlockEntity implements PowerNode.PowerProducer {

    /** FE per tick, forever. */
    public static final long OUTPUT = 16L;

    public RedstoneGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(HumanBlockEntityTypes.REDSTONE_GENERATOR.get(), pos, state);
    }

    @Override
    public long getAvailablePower() {
        return level == null || level.isClientSide ? 0L : OUTPUT;
    }

    @Override
    public long extractPower(long maxAmount) {
        // Never more than its output, whatever is asked.
        return Math.max(0L, Math.min(maxAmount, OUTPUT));
    }
}
