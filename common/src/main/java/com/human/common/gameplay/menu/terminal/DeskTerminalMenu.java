package com.human.common.gameplay.menu.terminal;

import com.human.common.registry.init.HumanMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The desk terminal's screen: a Cryolink-style list of the turrets on the network; clicking one with a camera lens
 * looks through it. No slots; the list arrives as its own packet. The open menu authorises camera requests, so the
 * server honours one only from a player with a terminal open and still standing at it.
 */
public class DeskTerminalMenu extends AbstractContainerMenu {

    /** Server only: the terminal this screen is for. */
    private final @Nullable BlockPos terminal;

    public DeskTerminalMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, null);
    }

    public DeskTerminalMenu(int containerId, Inventory inventory, @Nullable BlockPos terminal) {
        super(HumanMenuTypes.DESK_TERMINAL.get(), containerId);
        this.terminal = terminal;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        return ItemStack.EMPTY;
    }

    /** Server only: whether this screen belongs to the terminal at {@code pos}. */
    public boolean isFor(BlockPos pos) {
        return pos.equals(terminal);
    }

    /**
     * Still at the terminal, the terminal is still there, and it still has power; a terminal that loses power closes
     * on everyone using it.
     */
    @Override
    public boolean stillValid(@NotNull Player player) {
        return terminal == null
            || player.level().getBlockState(terminal).is(com.human.common.registry.init.HumanBlocks.DESK_TERMINAL_BLOCK.get())
                && player.distanceToSqr(terminal.getCenter()) <= 64.0D
                && player.level()
                    .getBlockEntity(
                        terminal
                    ) instanceof com.human.common.gameplay.block.entity.power.impl.DeskTerminalBlockEntity desk
                && desk.isOnline();
    }
}
