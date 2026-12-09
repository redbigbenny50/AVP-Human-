package com.human.common.gameplay.block.entity.power.impl;

import com.human.common.gameplay.block.IndustrialFurnaceBlock;
import com.human.common.gameplay.block.entity.power.PowerNodeBlockEntity;
import com.human.common.gameplay.block.power.PowerMode;
import com.human.common.gameplay.power.PowerNode;
import com.human.common.registry.init.HumanBlockEntityTypes;
import com.human.common.registry.init.HumanBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/**
 * Heat into power. The four sides and the bottom carry heat plates; the top is the cable connection and is not read.
 * Each hot plate pays {@value #HEAT_PER_PLATE}, so five come to {@value #MAX_OUTPUT}, the top of the tier, and it runs
 * day and night in any weather. The light's band follows the hot-plate count.
 * <p>
 * Sensed every {@value #SENSE_INTERVAL_TICKS} ticks and cached; a neighbour change re-reads it on the next tick.
 */
public class ThermoelectricGeneratorBlockEntity extends PowerNodeBlockEntity implements PowerNode.PowerProducer {

    /**
     * Power per hot plate. A face is simply hot or cold, with no grading by heat source, so output is easy to predict.
     */
    public static final long HEAT_PER_PLATE = 200L;

    /**
     * The plated faces: the four sides and the bottom. UP is the cable connection, so heat on top counts for nothing.
     */
    private static final Direction[] PLATED_FACES = {
        Direction.NORTH,
        Direction.EAST,
        Direction.SOUTH,
        Direction.WEST,
        Direction.DOWN
    };

    private static final int SENSE_INTERVAL_TICKS = 40;

    /** Five plated faces at {@value #HEAT_PER_PLATE}. The top of tier 1. */
    public static final long MAX_OUTPUT = 1_000L;

    /**
     * What counts as hot. Torches, redstone torches and lanterns are deliberately absent: they are light, not heat, and
     * cheap enough to make a free generator. Lit furnaces also count, checked in {@link #isHot} since that needs the
     * block state.
     */
    private static final Set<Block> HOT_BLOCKS = Set.of(
        Blocks.LAVA,
        Blocks.LAVA_CAULDRON,
        Blocks.FIRE,
        Blocks.SOUL_FIRE,
        Blocks.CAMPFIRE,
        Blocks.SOUL_CAMPFIRE,
        Blocks.MAGMA_BLOCK
    );

    private long cachedOutput;

    private PowerMode cachedMode = PowerMode.OFF;

    /**
     * Set by a neighbour update so the next tick re-reads the plates, instead of the output lagging up to
     * {@value #SENSE_INTERVAL_TICKS} ticks. Read on the tick, so the re-read never runs inside another block's update.
     */
    private boolean senseNow = true;

    /** A block next to it changed - re-read the plates on the next tick. */
    public void neighbourChanged() {
        senseNow = true;
    }

    public ThermoelectricGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(HumanBlockEntityTypes.THERMOELECTRIC_GENERATOR.get(), pos, state);
    }

    @Override
    public void serverTick(Level level, BlockPos blockPos, BlockState blockState) {
        super.serverTick(level, blockPos, blockState);

        if (!senseNow && (level.getGameTime() + blockPos.hashCode()) % SENSE_INTERVAL_TICKS != 0) {
            return;
        }

        senseNow = false;

        var hotPlates = countHotPlates(level, blockPos);
        var heat = hotPlates * HEAT_PER_PLATE;
        // Bands follow the hot-plate count: 5 is max, 3-4 med, 1-2 low.
        var mode = hotPlates >= PLATED_FACES.length
            ? PowerMode.MAX
            : hotPlates >= 3 ? PowerMode.MED : hotPlates >= 1 ? PowerMode.LOW : PowerMode.OFF;

        cachedOutput = heat;
        cachedMode = mode;

        if (blockState.getValue(PowerMode.PROPERTY) != mode) {
            level.setBlock(blockPos, blockState.setValue(PowerMode.PROPERTY, mode), 3);
        }
    }

    private static int countHotPlates(Level level, BlockPos blockPos) {
        var hot = 0;

        for (var face : PLATED_FACES) {
            if (isHot(level.getBlockState(blockPos.relative(face)))) {
                hot++;
            }
        }

        return hot;
    }

    /** Hot or cold - no grading. A lit furnace counts; an idle one does not. */
    private static boolean isHot(BlockState state) {
        if (HOT_BLOCKS.contains(state.getBlock())) {
            return true;
        }

        if (state.is(Blocks.FURNACE)) {
            return state.getValue(FurnaceBlock.LIT);
        }

        if (state.is(Blocks.BLAST_FURNACE)) {
            return state.getValue(BlastFurnaceBlock.LIT);
        }

        if (state.is(Blocks.SMOKER)) {
            return state.getValue(SmokerBlock.LIT);
        }

        return state.is(HumanBlocks.INDUSTRIAL_FURNACE.get()) && state.getValue(IndustrialFurnaceBlock.LIT);
    }

    public PowerMode getPowerMode() {
        return cachedMode;
    }

    @Override
    public long getAvailablePower() {
        return level == null || level.isClientSide ? 0 : cachedOutput;
    }

    @Override
    public long extractPower(long maxAmount) {
        return maxAmount;
    }

    /** Cables connect on top only. Cables, the grid walk and the wiring tool all read this one rule. */
    @Override
    public boolean canConnectOn(Direction direction) {
        return direction == Direction.UP;
    }
}
