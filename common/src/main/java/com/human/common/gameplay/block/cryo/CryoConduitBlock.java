package com.human.common.gameplay.block.cryo;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The cryoconduit. [stated] Oct 1: it works like the power cable - a CONNECTION ONLY - and links a cryotube controller
 * to its cryotanks. It has no block entity, no tick and stores nothing; the controller walks the conduit when it needs
 * to know which tanks it feeds.
 * <p>
 * Each face is one of three things: nothing, an arm to the next conduit, or an arm ending in a FLANGE where it seats on
 * a {@link CryoConduitEndpoint} that accepts it on that face. [stated] The flow is one way, controller to tanks, so the
 * flange has no in/out colour and nothing to switch.
 * </p>
 * The models are his: {@code cryoconduit_core}, {@code cryoconduit_side} and {@code cryoconduit_flange}, all pointing
 * north and turned by the blockstate.
 */
/**
 * Nov 7 - [stated] "the facade block ... also needs to be placed on cryoconduits like the other pipes and cables": a
 * cryoconduit takes a BLib facade cover exactly as a cable does - right-click with a facade to cover it, with a solid
 * block to disguise (or swap) the cover, sneak with empty hands to take the disguise back. Covered, it is as solid as
 * its facade (outline and collision); disguised, it blocks light like a real wall. The cover lives in a
 * CryoConduitBlockEntity, which only a covered conduit has.
 */
public class CryoConduitBlock extends Block implements net.minecraft.world.level.block.EntityBlock, com.blib.api.common.block.v1.facade.FacadeCoverable {

    public static final MapCodec<CryoConduitBlock> CODEC = simpleCodec(CryoConduitBlock::new);

    public enum Link implements StringRepresentable {

        NONE("none"),
        CONDUIT("conduit"),
        ENDPOINT("endpoint");

        private final String name;

        Link(String name) {
            this.name = name;
        }

        @Override
        public @NotNull String getSerializedName() {
            return name;
        }

        public boolean connected() {
            return this != NONE;
        }
    }

    public static final Map<Direction, EnumProperty<Link>> LINKS = new EnumMap<>(Direction.class);

    static {
        for (var direction : Direction.values()) {
            LINKS.put(direction, EnumProperty.create(direction.getSerializedName(), Link.class));
        }
    }

    /** 4x4 conduit through the middle, as his models draw it. */
    private static final VoxelShape CORE = Block.box(6, 6, 6, 10, 10, 10);

    private static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Direction.class);

    private static final Map<Direction, VoxelShape> FLANGES = new EnumMap<>(Direction.class);

    static {
        ARMS.put(Direction.NORTH, Block.box(6, 6, 0, 10, 10, 6));
        ARMS.put(Direction.SOUTH, Block.box(6, 6, 10, 10, 10, 16));
        ARMS.put(Direction.WEST, Block.box(0, 6, 6, 6, 10, 10));
        ARMS.put(Direction.EAST, Block.box(10, 6, 6, 16, 10, 10));
        ARMS.put(Direction.DOWN, Block.box(6, 0, 6, 10, 6, 10));
        ARMS.put(Direction.UP, Block.box(6, 10, 6, 10, 16, 10));

        // The 6x6 flange, two deep, seated on the face - the same footprint as the controller's ports.
        FLANGES.put(Direction.NORTH, Block.box(5, 5, 0, 11, 11, 2));
        FLANGES.put(Direction.SOUTH, Block.box(5, 5, 14, 11, 11, 16));
        FLANGES.put(Direction.WEST, Block.box(0, 5, 5, 2, 11, 11));
        FLANGES.put(Direction.EAST, Block.box(14, 5, 5, 16, 11, 11));
        FLANGES.put(Direction.DOWN, Block.box(5, 0, 5, 11, 2, 11));
        FLANGES.put(Direction.UP, Block.box(5, 14, 5, 11, 16, 11));
    }

    /** One shape per state, built on first use (729 states, most never placed). Concurrent: render threads ask too. */
    private final Map<BlockState, VoxelShape> shapeCache = new ConcurrentHashMap<>();

    public CryoConduitBlock(Properties properties) {
        super(properties);

        var state = stateDefinition.any();

        for (var property : LINKS.values()) {
            state = state.setValue(property, Link.NONE);
        }

        state = state.setValue(
            com.blib.api.common.block.v1.facade.FacadeCover.COVER,
            com.blib.api.common.block.v1.facade.FacadeCover.State.NONE
        );

        registerDefaultState(state);
    }

    @Override
    protected @NotNull MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        LINKS.values().forEach(builder::add);
        builder.add(com.blib.api.common.block.v1.facade.FacadeCover.COVER);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = defaultBlockState();

        for (var direction : Direction.values()) {
            var neighbourPos = pos.relative(direction);
            state = state.setValue(LINKS.get(direction), linkTo(level, neighbourPos, direction));
        }

        return state;
    }

    @Override
    protected @NotNull BlockState updateShape(
        @NotNull BlockState state,
        @NotNull Direction direction,
        @NotNull BlockState neighbourState,
        @NotNull LevelAccessor level,
        @NotNull BlockPos pos,
        @NotNull BlockPos neighbourPos
    ) {
        return state.setValue(LINKS.get(direction), linkTo(neighbourState, direction));
    }

    /**
     * ⚠ Only ever called for a neighbour whose chunk is loaded: placement and {@code updateShape} both happen because
     * that neighbour is there to be read. Nothing here walks further than one block.
     */
    private static Link linkTo(BlockGetter level, BlockPos neighbourPos, Direction direction) {
        return linkTo(level.getBlockState(neighbourPos), direction);
    }

    /**
     * @param direction the direction from this conduit to the neighbour
     */
    public static Link linkTo(BlockState neighbour, Direction direction) {
        if (neighbour.getBlock() instanceof CryoConduitBlock) {
            return Link.CONDUIT;
        }

        if (
            neighbour.getBlock() instanceof CryoConduitEndpoint endpoint
                && endpoint.acceptsCryoConduit(neighbour, direction.getOpposite())
        ) {
            return Link.ENDPOINT;
        }

        return Link.NONE;
    }

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        var conduit = shapeCache.computeIfAbsent(state, CryoConduitBlock::buildShape);

        // Nov 7 - a covered conduit is also its facade's shape (outline, ray hit and, below, collision).
        if (com.blib.api.common.block.v1.facade.FacadeCover.state(state) != com.blib.api.common.block.v1.facade.FacadeCover.State.NONE) {
            return Shapes.or(conduit, com.blib.api.common.block.v1.facade.FacadeCover.coverShape(state, level, pos));
        }

        return conduit;
    }

    @Override
    protected @NotNull VoxelShape getCollisionShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return getShape(state, level, pos, context);
    }

    // ---- Nov 7 - facade covers, as on cables (see CableBlock)

    @Override
    public @org.jetbrains.annotations.Nullable net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(
        @NotNull BlockPos pos,
        @NotNull BlockState state
    ) {
        return com.blib.api.common.block.v1.facade.FacadeCover.state(state) != com.blib.api.common.block.v1.facade.FacadeCover.State.NONE
            ? new CryoConduitBlockEntity(pos, state)
            : null;
    }

    @Override
    protected boolean propagatesSkylightDown(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        // A disguised cover is a wall here; a bare or frame-only conduit lets light through, as before.
        return !com.blib.api.common.block.v1.facade.FacadeCover.blocksLight(state);
    }

    @Override
    protected int getLightBlock(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return com.blib.api.common.block.v1.facade.FacadeCover.blocksLight(state) ? level.getMaxLightLevel() : 0;
    }

    @Override
    protected @NotNull net.minecraft.world.ItemInteractionResult useItemOn(
        @NotNull net.minecraft.world.item.ItemStack stack,
        @NotNull BlockState state,
        @NotNull net.minecraft.world.level.Level level,
        @NotNull BlockPos pos,
        @NotNull net.minecraft.world.entity.player.Player player,
        @NotNull net.minecraft.world.InteractionHand hand,
        @NotNull net.minecraft.world.phys.BlockHitResult hitResult
    ) {
        // A facade in hand adds a cover; a solid full block disguises it (or swaps the disguise).
        var covered = com.blib.api.common.block.v1.facade.FacadeCover.tryUseItem(stack, state, level, pos, player, hand, hitResult);

        if (covered != net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            return covered;
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    protected @NotNull net.minecraft.world.InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull net.minecraft.world.level.Level level,
        @NotNull BlockPos pos,
        @NotNull net.minecraft.world.entity.player.Player player,
        @NotNull net.minecraft.world.phys.BlockHitResult hitResult
    ) {
        // Sneak with both hands empty: the cover's disguise comes back.
        var undisguised = com.blib.api.common.block.v1.facade.FacadeCover.tryUndisguise(state, level, pos, player);

        if (undisguised != net.minecraft.world.InteractionResult.PASS) {
            return undisguised;
        }

        return super.useWithoutItem(state, level, pos, player, hitResult);
    }

    @Override
    protected void onRemove(
        @NotNull BlockState state,
        @NotNull net.minecraft.world.level.Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState newState,
        boolean movedByPiston
    ) {
        // The conduit itself is gone (exploded, replaced): drop its facade cover and the cover's disguise block.
        com.blib.api.common.block.v1.facade.FacadeCover.dropContents(level, pos, state, newState);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    private static VoxelShape buildShape(BlockState state) {
        var shape = CORE;

        for (var direction : Direction.values()) {
            var link = state.getValue(LINKS.get(direction));

            if (link.connected()) {
                shape = Shapes.or(shape, ARMS.get(direction));
            }

            if (link == Link.ENDPOINT) {
                shape = Shapes.or(shape, FLANGES.get(direction));
            }
        }

        return shape.optimize();
    }
}
