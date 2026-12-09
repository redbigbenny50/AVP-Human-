package com.human.common.gameplay.item.pipe;

import com.human.common.gameplay.cosmetic.CosmeticCrafterBlock;
import com.human.common.gameplay.cosmetic.CosmeticCrafterBlockEntity;
import com.human.common.gameplay.fabrication.FabricatorBlock;
import com.human.common.gameplay.fabrication.FabricatorBlockEntity;
import com.human.common.gameplay.quarry.QuarryTerminalBlock;
import com.human.common.gameplay.quarry.QuarryTerminalBlockEntity;
import com.human.common.gameplay.quarry.QuarryTerminalPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Item ports of the blocks whose ports are not plain containers (fabricator, cosmetic crafter, quarry terminal), as
 * sided containers for other mods' item transport through the NeoForge item handler and Fabric item storage.
 * <p>
 * The conditions match {@link PipeItemAccess#open}'s exactly, so other mods meet the same ports our pipes do. Change
 * one, change both.
 */
public final class PortViews {

    private PortViews() {}

    /** Whether this block is one of the three, so the loaders know where to register. */
    public static boolean handles(Block block) {
        return block instanceof FabricatorBlock || block instanceof CosmeticCrafterBlock || block instanceof QuarryTerminalBlock
            || block instanceof com.human.common.gameplay.block.LatexCauldronBlock
            || block instanceof com.human.common.gameplay.cosmetic.CosmeticBlock cosmetic
                && com.human.common.gameplay.cosmetic.CosmeticFunctions.isTrash(cosmetic.design());
    }

    /** The port on this face of this block, or null where it has none. */
    public static @Nullable WorldlyContainer view(Level level, BlockPos pos, BlockState state, @Nullable Direction side) {
        if (side == null) {
            return null;
        }
        if (
            state.getBlock() instanceof FabricatorBlock
                && level.getBlockEntity(FabricatorBlock.corePos(pos, state)) instanceof FabricatorBlockEntity fabricator
        ) {
            return fabricator.portView();
        }
        if (state.getBlock() instanceof CosmeticCrafterBlock crafterBlock) {
            if (
                CosmeticCrafterBlock.isItemPort(state, side)
                    && level.getBlockEntity(crafterBlock.corePos(pos, state)) instanceof CosmeticCrafterBlockEntity crafter
            ) {
                return crafter.portView();
            }
            return null;
        }
        // The latex cauldron's bottom: the cured latex block, for other mods' pipes as for ours.
        if (state.getBlock() instanceof com.human.common.gameplay.block.LatexCauldronBlock cauldron) {
            return side == Direction.DOWN ? cauldron.getContainer(state, level, pos) : null;
        }
        // Trash, recycling and biohazard bins destroy what goes in.
        if (
            state.getBlock() instanceof com.human.common.gameplay.cosmetic.CosmeticBlock cosmetic
                && com.human.common.gameplay.cosmetic.CosmeticFunctions.isTrash(cosmetic.design())
        ) {
            return com.human.common.gameplay.cosmetic.TrashIntake.INSTANCE;
        }
        if (state.getBlock() instanceof QuarryTerminalBlock) {
            if (
                side == Direction.UP && state.getValue(QuarryTerminalBlock.PART) == QuarryTerminalPart.BACK_CW
                    && level.getBlockEntity(QuarryTerminalBlock.brainPos(pos, state)) instanceof QuarryTerminalBlockEntity terminal
            ) {
                return terminal.portView();
            }
            return null;
        }
        return null;
    }
}
