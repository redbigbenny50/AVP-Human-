package com.human.common.gameplay.block.entity.power.impl;

import com.human.common.gameplay.block.entity.power.PowerConsumerBlockEntity;
import com.human.common.registry.init.HumanBlockEntityTypes;
import com.human.compatibility.avp_alien.AVPAlien;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The resonator: while powered it holds a {@value #RADIUS}-block sphere where xenos are slowed, then put to sleep, and
 * eggs cannot open (the effects are avp_alien's Resonance; this block only pulses). Draws {@value #POWER_PER_TICK} FE a
 * tick from a cable underneath or a bound fuse panel, and pulses once a second. Shift-right-click with the wiring tool
 * shows the sphere. Without avp_alien it has nothing to act on, so it draws nothing and stays idle.
 */
public class ResonatorBlockEntity extends PowerConsumerBlockEntity {

    public static final long POWER_PER_TICK = 500L;

    /** The field's reach; kept equal to avp_alien's Resonance.RADIUS (the human side draws it without avp_alien). */
    public static final int RADIUS = 32;

    private static final int PULSE_INTERVAL_TICKS = 20;

    /** How long it keeps showing as running after power stops, so a grid short for a tick does not flicker the spin. */
    private static final int ACTIVE_GRACE_TICKS = 20;

    /** Server: the game time it was last powered (not saved - it only smooths the running state). */
    private long lastPoweredTick = Long.MIN_VALUE / 2;

    private final ResonatorAnimationDispatcher animationDispatcher;

    public ResonatorBlockEntity(BlockPos pos, BlockState blockState) {
        super(HumanBlockEntityTypes.RESONATOR.get(), pos, blockState);
        this.animationDispatcher = new ResonatorAnimationDispatcher();
    }

    /** Nothing to do without avp_alien (no xenos to slow), so it asks for no power then. */
    @Override
    public long getRequestedPower() {
        return AVPAlien.MOD.isLoaded() ? POWER_PER_TICK : 0L;
    }

    /** Power only from a cable underneath (or a fuse panel, which is wireless). */
    @Override
    public boolean canConnectOn(Direction direction) {
        return direction == Direction.DOWN;
    }

    /**
     * Server: only keeps the ACTIVE block state right, changed only when it flips. The animation plays on the client,
     * so {@link #clientTick} reads that state and plays the matching clip.
     */
    @Override
    public void unpoweredTick(Level level, BlockPos blockPos, BlockState blockState) {
        if (level.getGameTime() - lastPoweredTick > ACTIVE_GRACE_TICKS) {
            setActive(level, blockPos, blockState, false);
        }
    }

    /** CLIENT, every tick: spin while running, wind down when not. Both requests are no-ops once already playing. */
    public void clientTick(BlockState state) {
        if (
            state.hasProperty(com.human.common.gameplay.block.power.ResonatorBlock.ACTIVE)
                && state.getValue(com.human.common.gameplay.block.power.ResonatorBlock.ACTIVE)
        ) {
            animationDispatcher.powered(this);
        } else {
            animationDispatcher.unpowered(this);
        }
    }

    private static void setActive(Level level, BlockPos pos, BlockState state, boolean active) {
        var property = com.human.common.gameplay.block.power.ResonatorBlock.ACTIVE;

        if (!state.hasProperty(property) || state.getValue(property) == active) {
            return;
        }

        // UPDATE_CLIENTS only: the same block in a new state keeps its block entity, and neighbours need nothing.
        level.setBlock(pos, state.setValue(property, active), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }

    @Override
    public void poweredTick(Level level, BlockPos blockPos, BlockState blockState) {
        lastPoweredTick = level.getGameTime();
        setActive(level, blockPos, blockState, true);

        // Offset by position so many resonators do not all pulse on the same tick.
        if ((level.getGameTime() + blockPos.asLong()) % PULSE_INTERVAL_TICKS != 0) {
            return;
        }

        if (level instanceof ServerLevel serverLevel && AVPAlien.MOD.isLoaded()) {
            com.human.compatibility.avp_alien.AlienResonanceBridge.pulse(serverLevel, blockPos);
        }
    }
}
