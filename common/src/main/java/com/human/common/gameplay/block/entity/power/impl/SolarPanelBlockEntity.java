package com.human.common.gameplay.block.entity.power.impl;

import com.human.common.gameplay.block.entity.power.PowerNodeBlockEntity;
import com.human.common.gameplay.block.power.PowerMode;
import com.human.common.gameplay.power.PowerNode;
import com.human.common.registry.init.HumanBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tier-1 solar (1 unit = 1 FE): OFF at night or with no sky, LOW ({@value #LOW_OUTPUT}) at dawn, dusk or in daytime
 * rain, MED ({@value #MED_OUTPUT}) on a clear day, MAX ({@value #MAX_OUTPUT}) with clear sky from 10:00 to 14:59.
 * <p>
 * The band is sensed every {@value #SENSE_INTERVAL_TICKS} ticks and cached, so the grid reads it for free each tick.
 */
public class SolarPanelBlockEntity extends PowerNodeBlockEntity implements PowerNode.PowerProducer {

    /**
     * Sized against Oritech's Big Solar Panel (256 over a 2x3 footprint): ours is 2 blocks, so a quarter of its output,
     * about 32 FE/t per block at MED and 48 at MAX.
     */
    public static final long LOW_OUTPUT = 32;

    public static final long MED_OUTPUT = 64;

    public static final long MAX_OUTPUT = 96;

    private static final int SENSE_INTERVAL_TICKS = 40;

    private static final long DAY_LENGTH = 24000L;

    /** Minecraft's clock: 0 = 06:00. Daylight runs from ~23000 (05:00) round to ~13000 (19:00). */
    private static final long SUNRISE = 23000L;

    private static final long SUNSET = 13000L;

    /** The first and last daylight hour are dawn and dusk. */
    private static final long DAWN_END = 0L; // 06:00

    private static final long DUSK_START = 12000L; // 18:00

    /** The five hours around noon: 10:00-14:59. */
    private static final long PEAK_START = 4000L;

    private static final long PEAK_END = 9000L;

    private long cachedOutput;

    private PowerMode cachedMode = PowerMode.OFF;

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(HumanBlockEntityTypes.SOLAR_PANEL.get(), pos, state);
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
        var abovePos = blockPos.above();

        if (!level.canSeeSky(abovePos) || level.getBrightness(LightLayer.SKY, abovePos) == 0) {
            return PowerMode.OFF;
        }

        var time = level.getDayTime() % DAY_LENGTH;
        var isDaylight = time >= SUNRISE || time < SUNSET;

        if (!isDaylight) {
            return PowerMode.OFF;
        }

        if (level.isRaining()) {
            return PowerMode.LOW; // thunder is rain too
        }

        var isDawnOrDusk = time >= SUNRISE || time >= DUSK_START;

        if (isDawnOrDusk) {
            return PowerMode.LOW;
        }

        if (time >= PEAK_START && time < PEAK_END) {
            return PowerMode.MAX;
        }

        return PowerMode.MED;
    }

    @Override
    public long getAvailablePower() {
        return level == null || level.isClientSide ? 0 : cachedOutput;
    }

    @Override
    public long extractPower(long maxAmount) {
        return maxAmount;
    }

    /**
     * Cables connect on the bottom only. Cables, the grid walk and the wiring tool all read this one rule.
     */
    @Override
    public boolean canConnectOn(Direction direction) {
        return direction == Direction.DOWN;
    }

    /**
     * A panel joins the panels touching its four sides directly, so an array needs only one cable. Cables still connect
     * on the bottom only.
     */
    @Override
    public boolean joinsNeighbour(Direction direction, com.human.common.gameplay.block.entity.power.PowerNodeBlockEntity neighbour) {
        return direction.getAxis().isHorizontal() && neighbour instanceof SolarPanelBlockEntity;
    }
}
