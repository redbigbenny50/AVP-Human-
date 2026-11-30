package com.human.common.gameplay.aquarium;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Nov 2 - the joinable lab aquarium tank. [stated] Nov 2: tank blocks placed together form one tank when they fill a
 * solid box, up to 20 wide x 20 deep x 18 tall (Nov 28; it was 7 x 5 x 5); the frame, glass and housings show only on
 * the OUTSIDE (no bars on the glass); "make it look more industrial like a labs tank"; a LOW light source (light level
 * 5 from the top row, where the light strip is).
 * <p>
 * The six booleans say which faces join another block of the same tank (set by {@link AquariumFormation}); the block
 * model draws frame, glass, base housing and top housing only on faces that do not. {@link #FACING} - one value for the
 * whole tank, the master's - puts the base readout on the front.
 * </p>
 */
public class AquariumTankBlock extends BaseEntityBlock {

    public static final MapCodec<AquariumTankBlock> CODEC = simpleCodec(AquariumTankBlock::new);

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;

    public static final BooleanProperty EAST = BlockStateProperties.EAST;

    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;

    public static final BooleanProperty WEST = BlockStateProperties.WEST;

    public static final BooleanProperty UP = BlockStateProperties.UP;

    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    /** [stated] Nov 2: "make it a brighter light" - the lamp strip along the top row, as bright as glowstone. */
    public static final int LIGHT = 15;

    /** [stated] Nov 2: "the aquarium doesnt light up in the center" - every other block of the tank glows too. */
    public static final int LIGHT_BODY = 10;

    public AquariumTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(
            stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(NORTH, false)
                .setValue(EAST, false)
                .setValue(SOUTH, false)
                .setValue(WEST, false)
                .setValue(UP, false)
                .setValue(DOWN, false)
        );
    }

    /** The top row (nothing of its tank above it) is the lamp strip; every block below it glows more softly. */
    public static int lightOf(BlockState state) {
        return state.getValue(UP) ? LIGHT_BODY : LIGHT;
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> builder) {
        builder.add(FACING, NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** The look of one block of a tank: which faces join the rest of it, and the whole tank's facing. */
    public BlockState shapeState(boolean formed, Direction facing, int x, int y, int z, int sx, int sy, int sz) {
        var state = defaultBlockState().setValue(FACING, facing);

        if (!formed) {
            return state;
        }

        return state.setValue(WEST, x > 0)
            .setValue(EAST, x < sx - 1)
            .setValue(DOWN, y > 0)
            .setValue(UP, y < sy - 1)
            .setValue(NORTH, z > 0)
            .setValue(SOUTH, z < sz - 1);
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean propagatesSkylightDown(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return true;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new AquariumTankBlockEntity(pos, state);
    }

    @Override
    protected void onPlace(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState old,
        boolean moving
    ) {
        super.onPlace(state, level, pos, old, moving);

        // ⚠ The formation re-sets these blocks to new STATES of the same block; only a real placement re-forms.
        if (!old.is(this) && level instanceof ServerLevel serverLevel) {
            AquariumFormation.reform(serverLevel, pos);
        }
    }

    @Override
    protected void onRemove(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState next,
        boolean moving
    ) {
        if (!next.is(this) && level instanceof ServerLevel serverLevel) {
            // [stated] Nov 2 data rule: nothing is lost. The master's fish and decorations are lifted out BEFORE the
            // block entity goes, the rest of the tank re-forms, and they go back into the tank that is left; only what
            // no longer fits drops here as items.
            var held = level.getBlockEntity(pos) instanceof AquariumTankBlockEntity tank && tank.isMaster()
                ? tank.takeAll()
                : java.util.List.<ItemStack>of();
            super.onRemove(state, level, pos, next, moving);
            AquariumFormation.reformAround(serverLevel, pos, held);
            return;
        }

        super.onRemove(state, level, pos, next, moving);
    }

    /**
     * [stated] Nov 2: "Shift right clicking the tank brings up an inventory". Vanilla only reaches a block with an
     * empty hand while sneaking (sneaking with an item in hand uses the item), so this is sneak + empty hand.
     */
    @Override
    protected @NotNull net.minecraft.world.InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        if (!player.isSecondaryUseActive()) {
            return net.minecraft.world.InteractionResult.PASS;
        }

        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AquariumTankBlockEntity block && block.master() != null) {
            var tank = block.master();
            player.openMenu(
                new net.minecraft.world.SimpleMenuProvider(
                    (id, inventory, p) -> AquariumMenu.server(id, inventory, tank),
                    Component.translatable("block.avp_human.aquarium_tank")
                )
            );
        }

        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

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
        if (!(level.getBlockEntity(pos) instanceof AquariumTankBlockEntity block) || block.master() == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        var tank = block.master();

        // A fish bucket: the fish goes in, the player keeps an empty bucket.
        if (AquariumCreatures.isFishBucket(stack)) {
            if (!level.isClientSide) {
                if (!tank.fits(stack)) {
                    // [stated] Nov 2: refused, naming the size of tank it needs
                    var needed = AquariumCreatures.requiredLength(stack);
                    player.displayClientMessage(
                        needed > AquariumSizes.LONGEST_TANK
                            ? Component.translatable("message.avp_human.aquarium.too_big")
                            : Component.translatable("message.avp_human.aquarium.too_small", needed),
                        true
                    );
                } else if (tank.fishCount() >= tank.fishCapacity()) {
                    player.displayClientMessage(Component.translatable("message.avp_human.aquarium.full_fish", tank.fishCapacity()), true);
                } else {
                    tank.addFish(stack.copyWithCount(1));
                    // an egg is spent one at a time; a bucket or net becomes its empty self
                    AquariumCreatures.spend(player, hand, stack);

                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
                }
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        // An empty bucket scoops the last fish back out, as the very bucket it came in.
        if (stack.is(Items.BUCKET) && tank.fishCount() > 0) {
            if (!level.isClientSide) {
                var fish = tank.removeLastFish();

                // a bucket carries a bucketed fish out; a net-caught creature comes out in its own full net
                if (AquariumCreatures.needsBucket(fish)) {
                    stack.shrink(1);
                }

                if (stack.isEmpty()) {
                    player.setItemInHand(hand, fish);
                } else if (!player.getInventory().add(fish)) {
                    player.drop(fish, false);
                }

                level.playSound(null, pos, SoundEvents.BUCKET_FILL_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        // Coral, coral fans, kelp, seagrass, sea pickles: placed small on the sand.
        if (stack.is(com.human.common.registry.tag.HumanItemTags.AQUARIUM_DECORATIONS)) {
            if (!level.isClientSide) {
                if (tank.decorCount() >= tank.decorCapacity()) {
                    player.displayClientMessage(
                        Component.translatable("message.avp_human.aquarium.full_decor", tank.decorCapacity()),
                        true
                    );
                } else {
                    tank.addDecor(stack.copyWithCount(1));

                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }

                    level.playSound(null, pos, SoundEvents.WET_GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                }
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
