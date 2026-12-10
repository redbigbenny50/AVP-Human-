package com.human.common.gameplay.block.tank;

import com.human.common.gameplay.fluid.FluidContainerInteractions;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A multiblock fluid tank block, one per edition. Blocks merge into one square tank up to 5 x 5 x 32 and split when one
 * breaks ({@link FluidTankFormation}); 64 buckets per block, held by the controller ({@link FluidTankBlockEntity}).
 * <p>
 * Pipes: top in, bottom out to begin with; a bare-hand click on a port cycles in, out and both. A side pipe is a port
 * both ways and its own flange picks the direction. Sneak + empty hand toggles windows. The item keeps no fluid.
 */
public class FluidTankBlock extends BaseEntityBlock {

    public static final EnumProperty<TankAxisPos> X_POS = EnumProperty.create("x_pos", TankAxisPos.class);

    public static final EnumProperty<TankAxisPos> Z_POS = EnumProperty.create("z_pos", TankAxisPos.class);

    public static final EnumProperty<TankHeightPos> Y_POS = EnumProperty.create("y_pos", TankHeightPos.class);

    public static final EnumProperty<TankWindow> X_WINDOW = EnumProperty.create("x_window", TankWindow.class);

    public static final EnumProperty<TankWindow> Z_WINDOW = EnumProperty.create("z_window", TankWindow.class);

    private final FluidTankEdition edition;

    private final MapCodec<FluidTankBlock> codec;

    public FluidTankBlock(FluidTankEdition edition, Properties properties) {
        super(properties);
        this.edition = edition;
        this.codec = simpleCodec(settings -> edition.hasPanels() ? new WyFluidTankBlock(settings) : new FluidTankBlock(edition, settings));

        registerDefaultState(
            stateDefinition.any()
                .setValue(X_POS, TankAxisPos.SINGLE)
                .setValue(Z_POS, TankAxisPos.SINGLE)
                .setValue(Y_POS, TankHeightPos.SINGLE)
                .setValue(X_WINDOW, TankWindow.FULL)
                .setValue(Z_WINDOW, TankWindow.FULL)
        );
    }

    public FluidTankEdition getEdition() {
        return edition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(X_POS, Z_POS, Y_POS, X_WINDOW, Z_WINDOW);
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new FluidTankBlockEntity(pos, state);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Forming
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Vanilla calls onPlace on every state change, properties included. Forming stamps tank blocks with setBlock, so a
     * change where the block was already a tank is ignored, or every stamp would start another re-form.
     */
    @Override
    protected void onPlace(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState oldState,
        boolean movedByPiston
    ) {
        super.onPlace(state, level, pos, oldState, movedByPiston);

        // Not when the block is being moved (Sable ships, Create contraptions): re-forming per block mid-move split the
        // tank and spilled its fluid. ShipMoves puts the tank right once the whole batch is in place.
        if (!level.isClientSide && !oldState.is(this) && !movedByPiston) {
            FluidTankFormation.onPlaced(level, pos, this);

            if (level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank) {
                tank.refreshPipes();
            }
        }
    }

    /** A neighbour changed - a pipe may have been attached or removed, so the valves are re-checked. */
    @Override
    protected void neighborChanged(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Block neighborBlock,
        @NotNull BlockPos neighborPos,
        boolean movedByPiston
    ) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);

        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank) {
            tank.refreshPipes();
        }
    }

    /**
     * Same guard as onPlace. For a real removal, what this block knew about its tank is captured BEFORE super removes
     * the block entity - if it was the controller, that is the only copy of the tank's fluid.
     */
    @Override
    protected void onRemove(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState newState,
        boolean movedByPiston
    ) {
        // A moved block (see onPlace) leaves without re-forming what it left: the rest is moving too.
        if (level.isClientSide || newState.is(this) || movedByPiston) {
            super.onRemove(state, level, pos, newState, movedByPiston);
            return;
        }

        FluidTankFormation.Removed removed = null;

        if (level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank && tank.hasTank()) {
            var controller = tank.controller();

            if (controller != null) {
                removed = new FluidTankFormation.Removed(
                    pos.immutable(),
                    controller.getBlockPos().immutable(),
                    controller.getContent(),
                    controller.getWidth() * controller.getWidth() * controller.getHeight(),
                    controller.hasWindows(),
                    controller.unreadFluid()
                );
            }
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
        FluidTankFormation.onRemoved(level, pos, this, removed);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Using it
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected @NotNull ItemInteractionResult useItemOn(
        @NotNull ItemStack stack,
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull InteractionHand hand,
        @NotNull BlockHitResult hit
    ) {
        if (!(level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank) || !tank.hasTank()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        return FluidContainerInteractions.useItem(stack, level, pos, player, hand, tank);
    }

    /**
     * Bare hand. Sneaking: windows on or off for the whole tank. Otherwise, on the top or bottom where a pipe is
     * attached: that port steps through in, out and both. Anywhere else: what is inside.
     */
    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (!(level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank)) {
            return InteractionResult.PASS;
        }

        var controller = tank.controller();

        if (controller == null) {
            return InteractionResult.PASS;
        }

        if (player.isShiftKeyDown()) {
            var windows = !controller.hasWindows();

            FluidTankFormation.setWindows(level, controller, windows);
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6F, windows ? 1.2F : 0.9F);
            player.displayClientMessage(
                Component.translatable(windows ? "message.avp_human.fluid_tank.windows_on" : "message.avp_human.fluid_tank.windows_off"),
                true
            );
        } else if (
            hit.getDirection().getAxis().isVertical()
                && com.human.common.gameplay.fluid.FluidConnections.isConnected(level, pos, hit.getDirection())
                && !(level.getBlockState(pos.relative(hit.getDirection())).getBlock() instanceof FluidTankBlock)
        ) {
            // Top and bottom ports cycle through in, out and both. Sides have no setting of their own (the pipe's
            // flange decides), so a side click just says what is inside.
            var face = hit.getDirection();
            var port = tank.cyclePort(face);
            var mode = port == FluidTankBlockEntity.PORT_IN ? "in" : port == FluidTankBlockEntity.PORT_OUT ? "out" : "both";

            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6F, 1.05F);
            player.displayClientMessage(
                Component.translatable("message.avp_human.fluid_tank." + (face == Direction.UP ? "top" : "bottom") + "_port_" + mode),
                true
            );
        } else {
            player.displayClientMessage(FluidContainerInteractions.describe(tank), true);
        }

        return InteractionResult.CONSUME;
    }

    @Override
    protected boolean hasAnalogOutputSignal(@NotNull BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank ? tank.signal() : 0;
    }
}
