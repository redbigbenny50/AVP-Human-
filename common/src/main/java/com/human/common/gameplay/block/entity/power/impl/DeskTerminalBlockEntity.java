package com.human.common.gameplay.block.entity.power.impl;

import com.human.common.gameplay.block.entity.power.PowerConsumerBlockEntity;
import com.human.common.gameplay.menu.terminal.DeskTerminalMenu;
import com.human.common.registry.init.HumanBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The desk terminal. Powered only through a fuse panel it is bound to with the wiring tool, or a redstone generator
 * directly beneath it; no face takes a cable. It draws {@value #DRAW_PER_TICK} FE/t only while starting up or while
 * someone has its screen open. With no power after {@value #BOOT_TICKS} ticks the player is told why, and losing power
 * closes the screen (see {@link DeskTerminalMenu#stillValid}). Start-up state is not saved.
 */
public class DeskTerminalBlockEntity extends PowerConsumerBlockEntity {

    /** FE a tick while starting up or in use: one redstone generator's output, so one generator runs one terminal. */
    public static final long DRAW_PER_TICK = RedstoneGeneratorBlockEntity.OUTPUT;

    /** How long a start-up waits for power before giving up. */
    public static final int BOOT_TICKS = 40;

    /** A screen stays valid this many ticks past the last delivery, so one late grid tick never closes it. */
    public static final int ONLINE_GRACE_TICKS = 10;

    private long lastPoweredTick = Long.MIN_VALUE / 2;

    private @Nullable UUID pendingOpener;

    private long bootUntil;

    public DeskTerminalBlockEntity(BlockPos pos, BlockState blockState) {
        super(HumanBlockEntityTypes.DESK_TERMINAL.get(), pos, blockState);
    }

    /**
     * No cables. The bottom face connects only when a redstone generator sits directly beneath; the grid joins touching
     * power blocks without a cable, like stacked batteries.
     */
    @Override
    public boolean canConnectOn(Direction direction) {
        return direction == Direction.DOWN
            && level != null
            && level.isLoaded(getBlockPos().below())
            && level.getBlockState(getBlockPos().below()).is(com.human.common.registry.init.HumanBlocks.REDSTONE_GENERATOR.get());
    }

    /** Whether the terminal had power within the last {@value #ONLINE_GRACE_TICKS} ticks. */
    public boolean isOnline() {
        return level != null && level.getGameTime() - lastPoweredTick <= ONLINE_GRACE_TICKS;
    }

    /** A player right-clicked it: open now if it is running, otherwise start it up. */
    public void requestOpen(ServerPlayer player) {
        if (isOnline()) {
            openFor(player);
            return;
        }

        pendingOpener = player.getUUID();
        bootUntil = player.serverLevel().getGameTime() + BOOT_TICKS;
        player.displayClientMessage(Component.translatable("message.avp_human.terminal.booting"), true);
    }

    private void openFor(ServerPlayer player) {
        var pos = getBlockPos();

        player.openMenu(
            new SimpleMenuProvider(
                (id, inventory, opener) -> new DeskTerminalMenu(id, inventory, pos),
                Component.translatable("gui.avp_human.terminal.title")
            )
        );
        com.human.common.network.HumanServerListener.sendSentryNetwork(player);
    }

    @Override
    public void poweredTick(Level level, BlockPos blockPos, BlockState blockState) {
        lastPoweredTick = level.getGameTime();

        if (pendingOpener == null) {
            return;
        }

        var opener = pendingOpener;
        pendingOpener = null;

        if (
            level instanceof ServerLevel serverLevel
                && serverLevel.getPlayerByUUID(opener) instanceof ServerPlayer player
                && player.distanceToSqr(blockPos.getCenter()) <= 64.0D
        ) {
            openFor(player);
        }
    }

    @Override
    public void unpoweredTick(Level level, BlockPos blockPos, BlockState blockState) {
        if (pendingOpener == null || level.getGameTime() < bootUntil) {
            return;
        }

        var opener = pendingOpener;
        pendingOpener = null;

        if (level instanceof ServerLevel serverLevel && serverLevel.getPlayerByUUID(opener) instanceof ServerPlayer player) {
            // On its own generator it cannot be short of power, so "not wired" is only said when it truly has neither.
            player.displayClientMessage(
                Component.translatable(
                    getFusePanel() == null && !canConnectOn(Direction.DOWN)
                        ? "message.avp_human.terminal.not_wired"
                        : "message.avp_human.terminal.no_power"
                ),
                true
            );
        }
    }

    /** Power while starting up for someone, or while anyone has the screen open - nothing otherwise. */
    @Override
    public long getRequestedPower() {
        return pendingOpener != null || hasViewer() ? DRAW_PER_TICK : 0L;
    }

    private boolean hasViewer() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }

        for (var player : serverLevel.players()) {
            if (player.containerMenu instanceof DeskTerminalMenu menu && menu.isFor(getBlockPos())) {
                return true;
            }
        }

        return false;
    }
}
