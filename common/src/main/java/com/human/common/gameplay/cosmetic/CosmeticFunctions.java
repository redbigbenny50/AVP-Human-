package com.human.common.gameplay.cosmetic;

import com.human.common.registry.init.HumanMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * [stated] Nov 20 - the furniture that now DOES something, approved with the Furnishing Better Worlds catalogues:
 * <ul>
 * <li>sink, water cooler, water dispenser - fill a glass bottle or a bucket with water; the sink also washes dye off
 * leather armour and the top pattern off a banner, as a cauldron does, without ever running dry;</li>
 * <li>[stated] Nov 21 - sink: an empty-hand click on it turns the faucet on and the basin fills with water; click again
 * and it drains ({@link #FILLED}). A placed sink starts empty;</li>
 * <li>microwave, ration warmer - cook one raw food on the spot, by the smoker's recipes;</li>
 * <li>stove - up to 4 raw foods on the burners, cooked by the campfire's recipes and times, popped out done;</li>
 * <li>vending machine, food dispenser - one emerald buys a random snack;</li>
 * <li>trash, recycling and biohazard bins - 9 slots, emptied for good when the last viewer closes the lid
 * ({@link CosmeticStorage});</li>
 * <li>counter unit - 9 slots under the counter ({@link CosmeticStorage});</li>
 * <li>desk lamp, work light, portable light, surgical light - real light, switched with a right-click;</li>
 * <li>switch panel - a lever; keypad and access panel - a button;</li>
 * <li>toilet, exam bed - seats, added here because the generated seat table has none for them;</li>
 * <li>maintenance and geology workbenches - the crafting grid; bench grinder - the grindstone; table saw - the
 * stonecutter (sneak + right-click still starts and stops their wheels and blade);</li>
 * <li>decontamination shower - clears radiation; wall clock - tells the time.</li>
 * </ul>
 * Everything runs on a click; only the stove ticks, and only while something is cooking. Kept in this hand-written
 * class so regenerating the model tables never loses it.
 */
public final class CosmeticFunctions {

    /** Light pieces: on by default, since a lamp the player places is meant to light the room. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** Switch panel, keypad and access panel. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    /** [stated] Nov 21 - the sink's basin: filled by turning the faucet on, drained by turning it off. */
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");

    /** Light level of a lit piece - a torch's worth less one, so torches still read as the brighter source. */
    public static final int LIGHT = 13;

    /** How long the keypad and access panel stay on - a stone button's 20 ticks. */
    private static final int BUTTON_TICKS = 20;

    public static final Set<CosmeticDesign> WATER = EnumSet.of(
        CosmeticDesign.SINK_UNIT,
        CosmeticDesign.WATER_COOLER,
        CosmeticDesign.WATER_DISPENSER
    );

    public static final Set<CosmeticDesign> QUICK_COOK = EnumSet.of(CosmeticDesign.MICROWAVE, CosmeticDesign.RATION_WARMER);

    public static final Set<CosmeticDesign> VENDING = EnumSet.of(CosmeticDesign.VENDING_MACHINE, CosmeticDesign.FOOD_DISPENSER);

    public static final Set<CosmeticDesign> TRASH = EnumSet.of(
        CosmeticDesign.TRASH_BIN,
        CosmeticDesign.RECYCLING_BIN,
        CosmeticDesign.BIOHAZARD_BIN
    );

    public static final Set<CosmeticDesign> LIGHTS = EnumSet.of(
        CosmeticDesign.DESK_LAMP,
        CosmeticDesign.WORK_LIGHT,
        CosmeticDesign.PORTABLE_LIGHT,
        CosmeticDesign.SURGICAL_LIGHT
    );

    public static final Set<CosmeticDesign> CRAFTING = EnumSet.of(
        CosmeticDesign.MAINTENANCE_WORKBENCH,
        CosmeticDesign.GEOLOGY_WORKBENCH
    );

    /**
     * Seats the generated table does not have: {x, surfaceY, z, turn} in model pixels, as CosmeticModelTables.SEATS.
     */
    private static final Map<CosmeticDesign, float[][]> EXTRA_SEATS = Map.of(
        // seat lid top at 10 px, centred on the bowl
        CosmeticDesign.TOILET,
        new float[][] { { 0.0F, 10.0F, -1.0F, 0.0F } },
        // mattress top at 12 px, sat on the mattress's middle
        CosmeticDesign.EXAM_BED,
        new float[][] { { 6.0F, 12.0F, 0.0F, 0.0F } }
    );

    /** The snacks a vending machine or food dispenser drops for an emerald. */
    private static final List<Item> SNACKS = List.of(
        Items.COOKIE,
        Items.BREAD,
        Items.APPLE,
        Items.DRIED_KELP,
        Items.BAKED_POTATO,
        Items.HONEY_BOTTLE,
        Items.PUMPKIN_PIE,
        Items.SWEET_BERRIES
    );

    /** Each function's tooltip/info key, for the item tooltip and the recipe viewers' information pages. */
    public static final Map<CosmeticDesign, String> HINTS = hints();

    private CosmeticFunctions() {}

    private static Map<CosmeticDesign, String> hints() {
        var out = new java.util.EnumMap<CosmeticDesign, String>(CosmeticDesign.class);
        WATER.forEach(design -> out.put(design, "water"));
        out.put(CosmeticDesign.SINK_UNIT, "sink");
        QUICK_COOK.forEach(design -> out.put(design, "quick_cook"));
        out.put(CosmeticDesign.STOVE, "stove");
        VENDING.forEach(design -> out.put(design, "vending"));
        TRASH.forEach(design -> out.put(design, "trash"));
        LIGHTS.forEach(design -> out.put(design, "light"));
        out.put(CosmeticDesign.SWITCH_PANEL, "lever");
        out.put(CosmeticDesign.KEYPAD, "button");
        out.put(CosmeticDesign.ACCESS_PANEL, "button");
        CRAFTING.forEach(design -> out.put(design, "crafting"));
        out.put(CosmeticDesign.BENCH_GRINDER, "grindstone");
        out.put(CosmeticDesign.TABLE_SAW, "stonecutter");
        out.put(CosmeticDesign.DECONTAMINATION_SHOWER, "decon");
        out.put(CosmeticDesign.WALL_CLOCK, "clock");
        return java.util.Collections.unmodifiableMap(out);
    }

    // ------------------------------------------------------------------------------------------------------------
    // What a design has
    // ------------------------------------------------------------------------------------------------------------

    public static boolean lights(CosmeticDesign design) {
        return LIGHTS.contains(design);
    }

    /** Pieces with a basin that fills and drains: the sink, in all three editions. */
    public static boolean fills(CosmeticDesign design) {
        return design == CosmeticDesign.SINK_UNIT;
    }

    public static boolean isLever(CosmeticDesign design) {
        return design == CosmeticDesign.SWITCH_PANEL;
    }

    public static boolean isButton(CosmeticDesign design) {
        return design == CosmeticDesign.KEYPAD || design == CosmeticDesign.ACCESS_PANEL;
    }

    public static boolean isRedstone(CosmeticDesign design) {
        return isLever(design) || isButton(design);
    }

    public static boolean isTrash(CosmeticDesign design) {
        return TRASH.contains(design);
    }

    /** Pieces whose right-click opens a vanilla work screen; sneaking falls through to their spin toggle. */
    public static boolean opensScreen(CosmeticDesign design) {
        return CRAFTING.contains(design) || design == CosmeticDesign.BENCH_GRINDER || design == CosmeticDesign.TABLE_SAW;
    }

    /** The seats of a design: the generated table's, or this class's extra ones, or null. */
    public static float @Nullable [][] seats(CosmeticDesign design) {
        var seats = CosmeticModelTables.SEATS.get(design.id());
        return seats != null ? seats : EXTRA_SEATS.get(design);
    }

    public static boolean hasSeats(CosmeticDesign design) {
        return seats(design) != null;
    }

    /** Light emitted by a state - read by the shared block properties of every cosmetic piece. */
    public static int lightLevel(BlockState state) {
        return state.hasProperty(LIT) && state.getValue(LIT) ? LIGHT : 0;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Right-click with an item
    // ------------------------------------------------------------------------------------------------------------

    /** The result of using {@code stack} on a piece, or null when the piece does nothing with it (other uses run). */
    public static @Nullable ItemInteractionResult useItem(
        CosmeticBlock block,
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand
    ) {
        var design = block.design();

        if (WATER.contains(design)) {
            var filled = fillWater(stack, level, pos, player, hand);

            if (filled != null) {
                return filled;
            }

            if (design == CosmeticDesign.SINK_UNIT) {
                var washed = wash(stack, level, pos, player, hand);

                if (washed != null) {
                    return washed;
                }
            }
        }

        if (QUICK_COOK.contains(design)) {
            return quickCook(stack, level, pos, player, hand);
        }

        if (design == CosmeticDesign.STOVE) {
            return stove(stack, state, block, level, pos, player);
        }

        if (VENDING.contains(design) && stack.is(Items.EMERALD)) {
            if (!level.isClientSide) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }

                give(player, new ItemStack(SNACKS.get(level.random.nextInt(SNACKS.size()))));
                sound(level, pos, SoundEvents.DISPENSER_DISPENSE, 0.7F, 1.2F);
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return null;
    }

    /** A glass bottle becomes a water bottle, an empty bucket a water bucket. Never runs dry. */
    private static @Nullable ItemInteractionResult fillWater(
        ItemStack stack,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand
    ) {
        ItemStack result;
        SoundEvent sound;

        if (stack.is(Items.GLASS_BOTTLE)) {
            result = PotionContents.createItemStack(Items.POTION, Potions.WATER);
            sound = SoundEvents.BOTTLE_FILL;
        } else if (stack.is(Items.BUCKET)) {
            result = new ItemStack(Items.WATER_BUCKET);
            sound = SoundEvents.BUCKET_FILL;
        } else {
            return null;
        }

        if (!level.isClientSide) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, result));
            sound(level, pos, sound, 1.0F, 1.0F);
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * The sink's cauldron wash: dyed leather (anything in the dyeable tag) loses its dye; a banner loses its top
     * pattern. A stack of banners washes one, the rest stay in the hand.
     */
    private static @Nullable ItemInteractionResult wash(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (stack.is(ItemTags.DYEABLE) && stack.has(DataComponents.DYED_COLOR)) {
            if (!level.isClientSide) {
                stack.remove(DataComponents.DYED_COLOR);
                sound(level, pos, SoundEvents.BOTTLE_FILL, 0.6F, 0.8F);
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.getItem() instanceof BannerItem) {
            var layers = stack.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY);

            if (layers.layers().isEmpty()) {
                return null;
            }

            if (!level.isClientSide) {
                var washed = stack.copyWithCount(1);
                washed.set(DataComponents.BANNER_PATTERNS, layers.removeLast());

                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }

                if (stack.isEmpty()) {
                    player.setItemInHand(hand, washed);
                } else {
                    give(player, washed);
                }

                sound(level, pos, SoundEvents.BOTTLE_FILL, 0.6F, 0.8F);
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return null;
    }

    /** One raw food, cooked by the smoker's recipe for it, straight into the player's hands. Null for anything else. */
    private static @Nullable ItemInteractionResult quickCook(
        ItemStack stack,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand
    ) {
        if (stack.isEmpty()) {
            return null;
        }

        var input = new SingleRecipeInput(stack);
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMOKING, input, level);

        if (recipe.isEmpty()) {
            return null;
        }

        if (!level.isClientSide) {
            var cooked = recipe.get().value().assemble(input, level.registryAccess());

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }

            give(player, cooked);
            sound(level, pos, SoundEvents.NOTE_BLOCK_BELL.value(), 0.6F, 1.8F);
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A raw food goes on a free burner. Null (other uses run) for an item the campfire would not cook. */
    private static @Nullable ItemInteractionResult stove(
        ItemStack stack,
        BlockState state,
        CosmeticBlock block,
        Level level,
        BlockPos pos,
        Player player
    ) {
        if (stack.isEmpty()) {
            return null;
        }

        var input = new SingleRecipeInput(stack);
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, input, level);

        if (recipe.isEmpty()) {
            return null;
        }

        if (!level.isClientSide && level.getBlockEntity(block.corePos(pos, state)) instanceof CosmeticBlockEntity stove) {
            var time = recipe.get().value().getCookingTime();

            if (stove.placeStoveFood(player.getAbilities().instabuild ? stack.copyWithCount(1) : stack.split(1), time)) {
                sound(level, pos, SoundEvents.CAMPFIRE_CRACKLE, 1.0F, 1.0F);
            } else {
                player.displayClientMessage(Component.translatable("message.avp_human.cosmetic.stove_full"), true);
            }
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Right-click with an empty hand
    // ------------------------------------------------------------------------------------------------------------

    /** The result of an empty-hand click, or null when the piece has no function for it (seats, doors etc. run). */
    public static @Nullable InteractionResult useEmpty(CosmeticBlock block, BlockState state, Level level, BlockPos pos, Player player) {
        var design = block.design();

        // Sneaking falls through to the wheel/blade toggle on the grinder and the saw.
        if (opensScreen(design) && !player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                player.openMenu(screen(design, ContainerLevelAccess.create(level, block.corePos(pos, state))));
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // [stated] Nov 21 - the faucet: on fills the basin, off drains it.
        if (state.hasProperty(FILLED)) {
            if (!level.isClientSide) {
                var filled = !state.getValue(FILLED);
                level.setBlock(pos, state.setValue(FILLED, filled), Block.UPDATE_ALL);
                sound(level, pos, filled ? SoundEvents.BUCKET_EMPTY : SoundEvents.BUCKET_FILL, 0.6F, filled ? 1.1F : 0.9F);
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (state.hasProperty(LIT)) {
            if (!level.isClientSide) {
                var lit = !state.getValue(LIT);
                block.setOnEveryCell(level, pos, state, LIT, lit);
                sound(level, pos, SoundEvents.LEVER_CLICK, 0.4F, lit ? 0.7F : 0.6F);
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (state.hasProperty(POWERED)) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }

            if (isLever(design)) {
                var on = !state.getValue(POWERED);
                level.setBlock(pos, state.setValue(POWERED, on), Block.UPDATE_ALL);
                updateRedstone(block, level, pos, state);
                sound(level, pos, SoundEvents.LEVER_CLICK, 0.3F, on ? 0.6F : 0.5F);
            } else if (!state.getValue(POWERED)) {
                level.setBlock(pos, state.setValue(POWERED, true), Block.UPDATE_ALL);
                updateRedstone(block, level, pos, state);
                level.scheduleTick(pos, block, BUTTON_TICKS);
                sound(level, pos, SoundEvents.STONE_BUTTON_CLICK_ON, 0.3F, 0.6F);
            }

            return InteractionResult.CONSUME;
        }

        if (design == CosmeticDesign.DECONTAMINATION_SHOWER) {
            if (!level.isClientSide) {
                var cleaned = player.removeEffect(HumanMobEffects.getRadiationHolder());
                sound(level, pos, SoundEvents.BUCKET_EMPTY, 0.8F, 1.3F);
                player.displayClientMessage(
                    Component.translatable(cleaned ? "message.avp_human.cosmetic.decon_clean" : "message.avp_human.cosmetic.decon_nothing"),
                    true
                );
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (design == CosmeticDesign.WALL_CLOCK) {
            if (!level.isClientSide) {
                // Day time 0 is 6:00 in the morning.
                var ticks = Math.floorMod(level.getDayTime() + 6000L, 24000L);
                var hours = (int) (ticks / 1000L);
                var minutes = (int) (ticks % 1000L * 60L / 1000L);
                player.displayClientMessage(
                    Component.translatable(
                        "message.avp_human.cosmetic.clock",
                        String.format(java.util.Locale.ROOT, "%02d:%02d", hours, minutes)
                    ),
                    true
                );
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return null;
    }

    /** The vanilla work screen a piece opens, kept valid while the player stays within reach of the piece. */
    private static SimpleMenuProvider screen(CosmeticDesign design, ContainerLevelAccess access) {
        if (design == CosmeticDesign.BENCH_GRINDER) {
            return new SimpleMenuProvider(
                (id, inventory, player) -> new GrindstoneMenu(id, inventory, access) {

                    @Override
                    public boolean stillValid(Player player) {
                        return near(access, player);
                    }
                },
                Component.translatable("container.grindstone_title")
            );
        }

        if (design == CosmeticDesign.TABLE_SAW) {
            return new SimpleMenuProvider(
                (id, inventory, player) -> new StonecutterMenu(id, inventory, access) {

                    @Override
                    public boolean stillValid(Player player) {
                        return near(access, player);
                    }
                },
                Component.translatable("container.stonecutter")
            );
        }

        return new SimpleMenuProvider(
            (id, inventory, player) -> crafting(id, inventory, access),
            Component.translatable("container.crafting")
        );
    }

    private static AbstractContainerMenu crafting(int id, Inventory inventory, ContainerLevelAccess access) {
        return new CraftingMenu(id, inventory, access) {

            @Override
            public boolean stillValid(Player player) {
                return near(access, player);
            }
        };
    }

    /**
     * Vanilla's menus check for their own block (a crafting table, a grindstone, a stonecutter); these check for any
     * cosmetic piece still standing at the spot, within vanilla's 8-block reach.
     */
    private static boolean near(ContainerLevelAccess access, Player player) {
        return access.evaluate(
            (level, pos) -> level.getBlockState(pos).getBlock() instanceof CosmeticBlock
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0,
            true
        );
    }

    // ------------------------------------------------------------------------------------------------------------
    // Redstone - the switch panel is a lever, the keypad and access panel are buttons
    // ------------------------------------------------------------------------------------------------------------

    /** The side a panel is fixed to: the wall behind it, or the floor/ceiling it lies on. */
    public static Direction attachedTo(BlockState state) {
        if (state.hasProperty(CosmeticBlock.MOUNT)) {
            switch (state.getValue(CosmeticBlock.MOUNT)) {
                case FLOOR -> {
                    return Direction.DOWN;
                }
                case CEILING -> {
                    return Direction.UP;
                }
                default -> {}
            }
        }

        return state.getValue(CosmeticBlock.FACING).getOpposite();
    }

    /** Weak power on every side, as a lever or button gives. */
    public static int signal(BlockState state) {
        return state.hasProperty(POWERED) && state.getValue(POWERED) ? 15 : 0;
    }

    /** Strong power only into the block the panel is fixed to (the query comes from that block, facing out). */
    public static int directSignal(BlockState state, Direction direction) {
        return signal(state) > 0 && direction == attachedTo(state).getOpposite() ? 15 : 0;
    }

    /** Tells the panel's neighbours, and the neighbours of the block it is fixed to, that its power changed. */
    public static void updateRedstone(Block block, Level level, BlockPos pos, BlockState state) {
        level.updateNeighborsAt(pos, block);
        level.updateNeighborsAt(pos.relative(attachedTo(state)), block);
    }

    /** The button's release, 20 ticks after it was pressed. */
    public static void release(Block block, BlockState state, ServerLevel level, BlockPos pos) {
        if (state.hasProperty(POWERED) && state.getValue(POWERED) && isButton(((CosmeticBlock) block).design())) {
            level.setBlock(pos, state.setValue(POWERED, false), Block.UPDATE_ALL);
            updateRedstone(block, level, pos, state);
            sound(level, pos, SoundEvents.STONE_BUTTON_CLICK_OFF, 0.3F, 0.5F);
        }
    }

    // ------------------------------------------------------------------------------------------------------------

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static void sound(Level level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
    }
}
