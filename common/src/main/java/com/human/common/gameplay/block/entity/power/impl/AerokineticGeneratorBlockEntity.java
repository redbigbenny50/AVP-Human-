package com.human.common.gameplay.block.entity.power.impl;

import com.human.common.gameplay.block.entity.power.PowerNodeBlockEntity;
import com.human.common.gameplay.block.power.PowerMode;
import com.human.common.gameplay.power.PowerNode;
import com.human.common.registry.init.HumanBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Wind: one of the four power modes, sensed every {@value #SENSE_INTERVAL_TICKS} ticks and cached. OFF with no sky
 * above the rotor; LOW on low or sheltered ground; MED from {@value #MED_HEIGHT} up or on exposed terrain (mountains,
 * hills, ocean, beach); MAX from {@value #MAX_HEIGHT} up, or in a thunderstorm at any height.
 */
public class AerokineticGeneratorBlockEntity extends PowerNodeBlockEntity implements PowerNode.PowerProducer {

    /**
     * Between solar (32/64/96 over 2 blocks) and a hydro section (64/128/256) at each band. MAX is the most generous
     * step on purpose: the turbine only reaches it very high up or in a thunderstorm.
     */
    public static final long LOW_OUTPUT = 48;

    public static final long MED_OUTPUT = 96;

    public static final long MAX_OUTPUT = 160;

    public static final int MED_HEIGHT = 80;

    public static final int MAX_HEIGHT = 160;

    private static final int SENSE_INTERVAL_TICKS = 40;

    private long cachedOutput;

    private PowerMode cachedMode = PowerMode.OFF;

    public AerokineticGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(HumanBlockEntityTypes.AEROKINETIC_GENERATOR.get(), pos, state);
    }

    @Override
    public void serverTick(Level level, BlockPos blockPos, BlockState blockState) {
        super.serverTick(level, blockPos, blockState);

        if ((level.getGameTime() + blockPos.hashCode()) % SENSE_INTERVAL_TICKS != 0) {
            return;
        }

        var mode = sense(level, blockPos);

        if (mode != cachedMode) {
            cachedMode = mode;
            cachedOutput = switch (mode) {
                case OFF -> 0;
                case LOW -> LOW_OUTPUT;
                case MED -> MED_OUTPUT;
                case MAX -> MAX_OUTPUT;
            };
        }

        if (blockState.getValue(PowerMode.PROPERTY) != mode) {
            level.setBlock(blockPos, blockState.setValue(PowerMode.PROPERTY, mode), 3);
        }
    }

    private static PowerMode sense(Level level, BlockPos blockPos) {
        if (!level.canSeeSky(blockPos.above())) {
            return PowerMode.OFF;
        }

        var height = blockPos.getY();

        if (height >= MAX_HEIGHT) {
            return PowerMode.MAX;
        }

        var biome = level.getBiome(blockPos);
        var exposed = biome.is(BiomeTags.IS_MOUNTAIN)
            || biome.is(BiomeTags.IS_HILL)
            || biome.is(BiomeTags.IS_OCEAN)
            || biome.is(BiomeTags.IS_BEACH);

        // A thunderstorm is MAX at any height, as long as the turbine can see sky (checked at the top of this method).
        if (level.isThundering()) {
            return PowerMode.MAX;
        }

        if (height >= MED_HEIGHT || exposed) {
            return PowerMode.MED;
        }

        return PowerMode.LOW;
    }

    @Override
    public long getAvailablePower() {
        return level == null || level.isClientSide ? 0 : cachedOutput;
    }

    @Override
    public long extractPower(long maxAmount) {
        return maxAmount;
    }

    /** Cables connect on the bottom only. Cables, the grid walk and the wiring tool all read this one rule. */
    @Override
    public boolean canConnectOn(Direction direction) {
        return direction == Direction.DOWN;
    }
}
