package com.human.common.gameplay.cosmetic;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A piece of cosmetic furniture: one {@link CosmeticDesign} in one {@link CosmeticStyle}. Baked designs draw through
 * their blockstate model on the core cell, animated ones through {@link CosmeticBlockEntity}; other cells are invisible
 * and only give the footprint collision. A block carries only the properties its design uses ({@link #FABRIC},
 * {@link #MOUNT}, {@link #OPEN}, {@link #SPINNING}, cell, contents). Vanilla builds the state definition before any
 * field is set, so the design and edition are handed over through {@link #BUILDING} by {@link #create}.
 */
public class CosmeticBlock extends CosmeticMultiblock implements EntityBlock, net.minecraft.world.WorldlyContainerHolder {

    public static final EnumProperty<CosmeticFabric> FABRIC = EnumProperty.create("fabric", CosmeticFabric.class);

    public static final EnumProperty<CosmeticMount> MOUNT = EnumProperty.create("mount", CosmeticMount.class);

    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    public static final BooleanProperty SPINNING = BooleanProperty.create("spinning");

    /** The design + edition being constructed on this thread - read by {@link #createBlockStateDefinition}. */
    private record Building(
        CosmeticDesign design,
        CosmeticStyle style
    ) {}

    private static final ThreadLocal<Building> BUILDING = new ThreadLocal<>();

    /** The registry name of the block being constructed on this thread, or null outside {@link #create}. */
    protected static @Nullable String buildingName() {
        var building = BUILDING.get();

        return building == null ? null : building.design().blockName(building.style());
    }

    private final CosmeticDesign design;

    private final CosmeticStyle style;

    protected CosmeticBlock(Properties properties, CosmeticDesign design, CosmeticStyle style) {
        super(properties, design.blockName(style));
        this.design = design;
        this.style = style;
        var state = defaultBlockState();

        // A boolean property's first value is true; these start shut and still.
        if (state.hasProperty(OPEN)) {
            state = state.setValue(OPEN, false);
        }

        if (state.hasProperty(SPINNING)) {
            state = state.setValue(SPINNING, false);
        }

        // Lamps start switched on (a lamp is placed to light the room); panels start unpowered.
        if (state.hasProperty(CosmeticFunctions.LIT)) {
            state = state.setValue(CosmeticFunctions.LIT, true);
        }

        if (state.hasProperty(CosmeticFunctions.POWERED)) {
            state = state.setValue(CosmeticFunctions.POWERED, false);
        }

        // A sink starts with an empty basin; the faucet fills it.
        if (state.hasProperty(CosmeticFunctions.FILLED)) {
            state = state.setValue(CosmeticFunctions.FILLED, false);
        }

        registerDefaultState(state);
    }

    /**
     * Makes the block for a design: the only way these blocks are created, so the state definition knows the design.
     */
    public static CosmeticBlock create(Properties properties, CosmeticDesign design, CosmeticStyle style) {
        BUILDING.set(new Building(design, style));

        try {
            return design.hasContents()
                ? new CosmeticSpecimenBlock(properties, design, style)
                : new CosmeticBlock(properties, design, style);
        } finally {
            BUILDING.remove();
        }
    }

    /** Pieces that take a filled map: the holotable (3D projection) and the wall display (flat map). */
    public static boolean isMapDisplay(CosmeticDesign design) {
        return design == CosmeticDesign.MAPPING_TABLE || design == CosmeticDesign.WALL_DISPLAY_ARRAY
            || design == CosmeticDesign.BRIEFING_TABLE;
    }

    public static boolean dyeable(CosmeticDesign design) {
        return CosmeticModelTables.FABRIC.containsKey(design.id());
    }

    public static boolean hasDoors(CosmeticDesign design) {
        return CosmeticModelTables.MOTIONS.getOrDefault(design.id(), List.of()).stream().anyMatch(motion -> !motion.spin());
    }

    public static boolean spins(CosmeticDesign design) {
        return CosmeticModelTables.MOTIONS.getOrDefault(design.id(), List.of()).stream().anyMatch(CosmeticMotion::spin);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        var constructing = BUILDING.get();

        if (constructing == null) {
            return;
        }

        var building = constructing.design();

        if (dyeable(building)) {
            builder.add(FABRIC);
        }

        if (building.mount() == CosmeticDesign.Mount.WALL) {
            builder.add(MOUNT);
        }

        if (hasDoors(building)) {
            builder.add(OPEN);
        }

        if (spins(building)) {
            builder.add(SPINNING);
        }

        if (CosmeticFunctions.lights(building)) {
            builder.add(CosmeticFunctions.LIT);
        }

        if (CosmeticFunctions.isRedstone(building)) {
            builder.add(CosmeticFunctions.POWERED);
        }

        if (CosmeticFunctions.fills(building)) {
            builder.add(CosmeticFunctions.FILLED);
        }
    }

    /**
     * A trash, recycling or biohazard bin takes items from pipes and hoppers and destroys them; others give nothing.
     */
    @Override
    public net.minecraft.world.@Nullable WorldlyContainer getContainer(
        @NotNull BlockState state,
        net.minecraft.world.level.@NotNull LevelAccessor level,
        @NotNull BlockPos pos
    ) {
        return CosmeticFunctions.isTrash(design) ? TrashIntake.INSTANCE : null;
    }

    public CosmeticDesign design() {
        return design;
    }

    public CosmeticStyle style() {
        return style;
    }

    @Override
    public int[][] cells() {
        return design.cells();
    }

    /**
     * Also asked during construction, before {@link #design} is set, so it falls back to the design handed over through
     * {@link #BUILDING}.
     */
    @Override
    protected int cellCount() {
        if (design != null) {
            return design.cells().length;
        }

        var constructing = BUILDING.get();

        return constructing == null ? MAX_CELLS : constructing.design().cells().length;
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(properties -> create(properties, design, style));
    }

    // ------------------------------------------------------------------------------------------------------------
    // Placement - wall pieces mount on any face
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Wall pieces face out of the wall that was clicked; on a floor or ceiling they face back toward the player, so a
     * panel lying flat reads the right way up from where it was placed. Everything else faces the player.
     */
    @Override
    protected @Nullable Direction placementFacing(BlockPlaceContext context) {
        var face = context.getClickedFace();

        if (design.mount() == CosmeticDesign.Mount.WALL && face.getAxis().isHorizontal()) {
            return face;
        }

        return super.placementFacing(context);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        var state = super.getStateForPlacement(context);

        if (state == null || !state.hasProperty(MOUNT)) {
            return state;
        }

        var mount = switch (context.getClickedFace()) {
            case UP -> CosmeticMount.FLOOR;
            case DOWN -> CosmeticMount.CEILING;
            default -> CosmeticMount.WALL;
        };

        return state.setValue(MOUNT, mount);
    }

    @Override
    protected int mountIndex(BlockState state) {
        return state.hasProperty(MOUNT) ? state.getValue(MOUNT).ordinal() : 0;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Interaction - dye the fabric; open doors / start spinners
    // ------------------------------------------------------------------------------------------------------------

    /**
     * The armor stand: armor goes into its slot, swapping with what is there; an empty hand takes the top-most piece
     * off. An armor case swaps its whole set with the stand, as on a vanilla armor stand; nothing is dropped or
     * destroyed. Null for anything else, so other items act as usual.
     */
    private @org.jetbrains.annotations.Nullable ItemInteractionResult useArmorStand(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand
    ) {
        if (!(level.getBlockEntity(corePos(pos, state)) instanceof CosmeticBlockEntity stand)) {
            return null;
        }

        if (stack.getItem() instanceof com.human.common.gameplay.item.ArmorCaseItem) {
            if (!level.isClientSide) {
                var contents = stack.getOrDefault(
                    com.human.common.registry.init.HumanDataComponents.ARMOR_CASE_CONTAINER.get(),
                    com.human.common.gameplay.component.ArmorCaseContainerContents.EMPTY
                );
                // A slot holding a removed mod's piece is skipped: the stand's piece would go over it.
                var head = contents.isUnread("head")
                    ? contents.head()
                    : stand.setStandArmor(net.minecraft.world.entity.EquipmentSlot.HEAD, contents.head().copy());
                var chest = contents.isUnread("chest")
                    ? contents.chest()
                    : stand.setStandArmor(net.minecraft.world.entity.EquipmentSlot.CHEST, contents.chest().copy());
                var legs = contents.isUnread("legs")
                    ? contents.legs()
                    : stand.setStandArmor(net.minecraft.world.entity.EquipmentSlot.LEGS, contents.legs().copy());
                var feet = contents.isUnread("feet")
                    ? contents.feet()
                    : stand.setStandArmor(net.minecraft.world.entity.EquipmentSlot.FEET, contents.feet().copy());
                stack.set(
                    com.human.common.registry.init.HumanDataComponents.ARMOR_CASE_CONTAINER.get(),
                    contents.withPieces(head, chest, legs, feet)
                );
                level.playSound(
                    null,
                    pos,
                    net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_GENERIC.value(),
                    net.minecraft.sounds.SoundSource.BLOCKS,
                    1.0F,
                    1.0F
                );
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.isEmpty()) {
            if (stand.allStandArmor().isEmpty()) {
                return null;
            }

            if (!level.isClientSide) {
                player.setItemInHand(hand, stand.takeStandArmor());
                level.playSound(
                    null,
                    pos,
                    net.minecraft.sounds.SoundEvents.ARMOR_STAND_HIT,
                    net.minecraft.sounds.SoundSource.BLOCKS,
                    0.6F,
                    1.2F
                );
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        var slot = player.getEquipmentSlotForItem(stack);

        if (slot.getType() != net.minecraft.world.entity.EquipmentSlot.Type.HUMANOID_ARMOR) {
            return null;
        }

        if (!level.isClientSide) {
            var piece = player.getAbilities().instabuild ? stack.copyWithCount(1) : stack.split(1);
            var old = stand.setStandArmor(slot, piece);

            if (!old.isEmpty()) {
                if (stack.isEmpty()) {
                    player.setItemInHand(hand, old);
                } else if (!player.getInventory().add(old)) {
                    player.drop(old, false);
                }
            }

            level.playSound(
                null,
                pos,
                net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_GENERIC.value(),
                net.minecraft.sounds.SoundSource.BLOCKS,
                1.0F,
                1.0F
            );
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * The specimen jar (see {@link CosmeticJarPlants}): right-click with a plant or an organic item and it is shown
     * inside; an empty hand empties the jar. The item is NOT used up - it only picks what is shown - so nothing is
     * given back and nothing drops. Null for anything else, so other items act as usual.
     */
    private @org.jetbrains.annotations.Nullable ItemInteractionResult useSpecimenJar(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos
    ) {
        if (!(level.getBlockEntity(corePos(pos, state)) instanceof CosmeticBlockEntity jar)) {
            return null;
        }

        if (stack.isEmpty()) {
            // An empty hand on an empty jar: nothing to do, and nothing else to try.
            if (jar.jarItem() == null) {
                return null;
            }
        } else if (!CosmeticJarPlants.accepts(level, stack)) {
            return null;
        }

        var item = stack.isEmpty() ? null : stack.getItem();

        if (!level.isClientSide && item != jar.jarItem()) {
            jar.setJarItem(item);
            level.playSound(
                null,
                pos,
                item == null
                    ? net.minecraft.sounds.SoundEvents.ITEM_FRAME_REMOVE_ITEM
                    : net.minecraft.sounds.SoundEvents.ITEM_FRAME_ADD_ITEM,
                net.minecraft.sounds.SoundSource.BLOCKS,
                1.0F,
                1.0F
            );
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * A mob in the specimen jar (see {@link JarSpecimens}): a full Specimen Net holding a small land mob puts it in an
     * empty or item-showing jar; an empty net takes it out. While a mob is inside nothing else goes in or out. Null
     * when none of this applies, so the jar's item handling runs.
     */
    private @org.jetbrains.annotations.Nullable ItemInteractionResult useSpecimenJarMob(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand
    ) {
        if (!(level.getBlockEntity(corePos(pos, state)) instanceof CosmeticBlockEntity jar)) {
            return null;
        }

        var heldNet = stack.getItem() instanceof com.human.common.gameplay.aquarium.SpecimenNetItem held ? held : null;
        var mob = jar.jarMob();

        if (mob != null) {
            if (heldNet != null && !heldNet.isFull()) {
                if (!level.isClientSide) {
                    var full = com.human.common.gameplay.aquarium.SpecimenNetItem.withJarCreature(mob);
                    jar.setJarMob(null);
                    giveInPlace(player, hand, stack, full);
                    level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_FILL_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
                }

                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }

            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.avp_human.cosmetic.jar_mob_inside"), true);
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (heldNet == null || !heldNet.isFull()) {
            return null;
        }

        if (!level.isClientSide) {
            var creature = com.human.common.gameplay.aquarium.SpecimenNetItem.jarCreature(stack);

            if (com.human.common.gameplay.aquarium.SpecimenNetItem.holdsSeaCreature(stack)) {
                player.displayClientMessage(Component.translatable("message.avp_human.cosmetic.jar_needs_water"), true);
            } else if (creature == null || !JarSpecimens.fits(player, (net.minecraft.server.level.ServerLevel) level, creature)) {
                player.displayClientMessage(Component.translatable("message.avp_human.cosmetic.jar_mob_refused"), true);
            } else {
                jar.setJarMob(creature);

                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, new ItemStack(com.human.common.registry.init.HumanAquarium.SPECIMEN_NET.get()));
                }

                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Swaps one of the held stack for {@code result} without ever leaving the hand empty: the game wipes a hand whose
     * stack it sees emptied after a use. In creative the held item is kept and the result added.
     */
    static void giveInPlace(Player player, InteractionHand hand, ItemStack held, ItemStack result) {
        if (player.getAbilities().instabuild) {
            if (!player.getInventory().add(result)) {
                player.drop(result, false);
            }
        } else if (held.getCount() <= 1) {
            player.setItemInHand(hand, result);
        } else {
            held.shrink(1);

            if (!player.getInventory().add(result)) {
                player.drop(result, false);
            }
        }
    }

    /** A jar placed from an item carrying a mob keeps that mob. */
    @Override
    public void setPlacedBy(
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState state,
        @org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity placer,
        @NotNull ItemStack stack
    ) {
        super.setPlacedBy(level, pos, state, placer, stack);

        if (!level.isClientSide && design == CosmeticDesign.SPECIMEN_JAR) {
            var mob = JarSpecimens.fromItem(stack);

            if (mob != null && level.getBlockEntity(corePos(pos, state)) instanceof CosmeticBlockEntity jar) {
                jar.setJarMob(mob);

                // The game also copied the item's components onto the jar, mob and all. That copy is dropped: the jar
                // keeps its mob in one place only, so it can never be copied back out (creative pick-block) twice.
                var rest = net.minecraft.core.component.DataComponentMap.builder().addAll(jar.components());
                rest.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, null);
                jar.setComponents(rest.build());
            }
        }
    }

    /**
     * A broken jar's dropped item carries its mob. If the drop rules give no jar (an explosion), one is added anyway,
     * so a mob is never lost.
     */
    @Override
    protected @NotNull List<ItemStack> getDrops(
        @NotNull BlockState state,
        net.minecraft.world.level.storage.loot.LootParams.@NotNull Builder params
    ) {
        var drops = super.getDrops(state, params);

        if (
            design != CosmeticDesign.SPECIMEN_JAR
                || !(params.getOptionalParameter(
                    net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY
                ) instanceof CosmeticBlockEntity jar)
                || jar.jarMob() == null
        ) {
            return drops;
        }

        var out = new java.util.ArrayList<>(drops);

        for (var drop : out) {
            if (drop.is(asItem())) {
                if (drop.getCount() > 1) {
                    drop.shrink(1);
                    break;
                }

                JarSpecimens.toItem(drop, jar.jarMob());
                return out;
            }
        }

        var carrier = new ItemStack(asItem());
        JarSpecimens.toItem(carrier, jar.jarMob());
        out.add(carrier);
        return out;
    }

    /** Broken in creative (which drops nothing), a jar with a mob still drops, carrying it - as a shulker box does. */
    @Override
    protected void beforeCoreBroken(Level level, BlockPos core, Player player) {
        super.beforeCoreBroken(level, core, player);

        if (
            player.isCreative()
                && design == CosmeticDesign.SPECIMEN_JAR
                && level.getBlockEntity(core) instanceof CosmeticBlockEntity jar
                && jar.jarMob() != null
        ) {
            var carrier = new ItemStack(asItem());
            JarSpecimens.toItem(carrier, jar.jarMob());
            Block.popResource(level, core, carrier);
        }
    }

    /** The old aquarium's fish handling, or null when the item is not a fish or an empty bucket. */
    private @org.jetbrains.annotations.Nullable ItemInteractionResult useOldAquarium(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand
    ) {
        if (!(level.getBlockEntity(corePos(pos, state)) instanceof CosmeticBlockEntity tank)) {
            return null;
        }

        if (com.human.common.gameplay.aquarium.AquariumCreatures.isFishBucket(stack)) {
            if (!level.isClientSide) {
                var needed = com.human.common.gameplay.aquarium.AquariumCreatures.requiredLength(stack);

                if (needed > CosmeticBlockEntity.OLD_AQUARIUM_LENGTH) {
                    player.displayClientMessage(
                        needed > com.human.common.gameplay.aquarium.AquariumSizes.LONGEST_TANK
                            ? net.minecraft.network.chat.Component.translatable("message.avp_human.aquarium.too_big")
                            : net.minecraft.network.chat.Component.translatable("message.avp_human.aquarium.too_small", needed),
                        true
                    );
                } else if (tank.tankFish().size() >= CosmeticBlockEntity.OLD_AQUARIUM_FISH) {
                    player.displayClientMessage(
                        net.minecraft.network.chat.Component.translatable(
                            "message.avp_human.aquarium.full_fish",
                            CosmeticBlockEntity.OLD_AQUARIUM_FISH
                        ),
                        true
                    );
                } else {
                    tank.addTankFish(stack.copyWithCount(1));
                    com.human.common.gameplay.aquarium.AquariumCreatures.spend(player, hand, stack);

                    level.playSound(
                        null,
                        pos,
                        net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_FISH,
                        net.minecraft.sounds.SoundSource.BLOCKS,
                        1.0F,
                        1.0F
                    );
                }
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.is(net.minecraft.world.item.Items.BUCKET) && !tank.tankFish().isEmpty()) {
            if (!level.isClientSide) {
                var fish = tank.removeLastTankFish();

                // Stored whole (see AquariumCreatures.spend), so it comes back whole and the bucket in hand is kept.
                if (!player.getInventory().add(fish)) {
                    player.drop(fish, false);
                }

                level.playSound(
                    null,
                    pos,
                    net.minecraft.sounds.SoundEvents.BUCKET_FILL_FISH,
                    net.minecraft.sounds.SoundSource.BLOCKS,
                    1.0F,
                    1.0F
                );
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return null;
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
        // Armor goes on, and comes off with an empty hand.
        if (design == CosmeticDesign.ARMOR_STAND) {
            var standResult = useArmorStand(stack, state, level, pos, player, hand);

            if (standResult != null) {
                return standResult;
            }
        }

        // The specimen jar: a mob via the net, else a plant or organic item goes in; an empty hand empties it.
        if (design == CosmeticDesign.SPECIMEN_JAR) {
            var jarResult = useSpecimenJarMob(stack, state, level, pos, player, hand);

            if (jarResult == null) {
                jarResult = useSpecimenJar(stack, state, level, pos);
            }

            if (jarResult != null) {
                return jarResult;
            }
        }

        // The old 2-wide aquarium: same fish rules as the lab tank, at most 2, nothing too big for 2 long.
        if (design == CosmeticDesign.AQUATIC_TERRARIUM) {
            var tankResult = useOldAquarium(stack, state, level, pos, player, hand);

            if (tankResult != null) {
                return tankResult;
            }
        }

        // Water, the sink's wash, quick cooking, the stove's burners and the vending machines.
        var function = CosmeticFunctions.useItem(this, stack, state, level, pos, player, hand);

        if (function != null) {
            return function;
        }

        // Holotable / wall display: a filled map goes onto an empty one.
        if (isMapDisplay(design) && stack.is(net.minecraft.world.item.Items.FILLED_MAP)) {
            var table = level.getBlockEntity(corePos(pos, state));

            if (table instanceof CosmeticBlockEntity holo && holo.holoMap().isEmpty()) {
                if (!level.isClientSide) {
                    holo.setHoloMap(stack.copyWithCount(1));

                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }

                    level.playSound(
                        null,
                        pos,
                        com.human.common.registry.init.HumanSoundEvents.BLOCK_COSMETIC_MAP_IN.get(),
                        SoundSource.BLOCKS,
                        0.4F,
                        1.6F
                    );
                }

                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        var racked = useMount(stack, state, level, pos, player, hand, hit);

        if (racked != null) {
            return racked;
        }

        if (state.hasProperty(FABRIC) && stack.getItem() instanceof DyeItem dye) {
            var fabric = CosmeticFabric.of(dye.getDyeColor());

            if (state.getValue(FABRIC) == fabric) {
                return ItemInteractionResult.CONSUME;
            }

            if (!level.isClientSide) {
                setOnEveryCell(level, pos, state, FABRIC, fabric);
                level.playSound(
                    null,
                    pos,
                    com.human.common.registry.init.HumanSoundEvents.BLOCK_COSMETIC_DYE.get(),
                    SoundSource.BLOCKS,
                    1.0F,
                    1.0F
                );
            }

            // The dye is not used up.
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        if (CosmeticBunks.isBunk(design)) {
            return sleep(state, level, pos, player, hit);
        }

        // Work screens, lamps, switch panels and buttons, the decontamination shower and the clock.
        var function = CosmeticFunctions.useEmpty(this, state, level, pos, player);

        if (function != null) {
            return function;
        }

        // Holotable: sneak toggles the rotation; otherwise (and on the wall display) an empty hand takes the map back.
        if (isMapDisplay(design) && !(design == CosmeticDesign.MAPPING_TABLE && player.isShiftKeyDown())) {
            var table = level.getBlockEntity(corePos(pos, state));

            if (table instanceof CosmeticBlockEntity holo && !holo.holoMap().isEmpty()) {
                if (!level.isClientSide) {
                    var map = holo.holoMap();
                    holo.setHoloMap(ItemStack.EMPTY);

                    if (!player.getInventory().add(map)) {
                        player.drop(map, false);
                    }

                    level.playSound(
                        null,
                        pos,
                        com.human.common.registry.init.HumanSoundEvents.BLOCK_COSMETIC_MAP_OUT.get(),
                        SoundSource.BLOCKS,
                        0.4F,
                        1.6F
                    );
                }

                return InteractionResult.sidedSuccess(level.isClientSide);
            }

            return InteractionResult.PASS;
        }

        var sat = sit(state, level, pos, player, hit);

        if (sat != null) {
            return sat;
        }

        // Storage: the chest screen; its doors follow the viewers (see CosmeticStorage), not the click.
        if (CosmeticStorage.has(design)) {
            if (
                !level.isClientSide && level.getBlockEntity(corePos(pos, state)) instanceof CosmeticBlockEntity decor && decor
                    .storage() != null
            ) {
                player.openMenu(CosmeticStorage.menu(decor.storage(), getName()));
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (state.hasProperty(OPEN)) {
            var open = !state.getValue(OPEN);

            if (!level.isClientSide) {
                setOnEveryCell(level, pos, state, OPEN, open);
                level.playSound(null, pos, doorSound(design, open), SoundSource.BLOCKS, 0.8F, open ? 1.0F : 1.1F);
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (state.hasProperty(SPINNING)) {
            var spinning = !state.getValue(SPINNING);

            if (!level.isClientSide) {
                setOnEveryCell(level, pos, state, SPINNING, spinning);
                level.playSound(
                    null,
                    pos,
                    com.human.common.registry.init.HumanSoundEvents.BLOCK_COSMETIC_MACHINE_SWITCH.get(),
                    SoundSource.BLOCKS,
                    0.6F,
                    spinning ? 0.6F : 0.5F
                );
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Weapon racks - right-click the mount you are looking at to put a gun in or take it out; no lock
    // ------------------------------------------------------------------------------------------------------------

    /** The rack result, or null when this is not a rack or no mount was aimed at (so other interactions run). */
    private @Nullable ItemInteractionResult useMount(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand,
        BlockHitResult hit
    ) {
        var mounts = CosmeticModelTables.SLOTS.get(design.id());

        if (mounts == null) {
            return null;
        }

        // A case or locker has to be opened first; the click then opens it (useWithoutItem).
        if (state.hasProperty(OPEN) && !state.getValue(OPEN)) {
            return null;
        }

        var core = corePos(pos, state);

        if (!(level.getBlockEntity(core) instanceof CosmeticBlockEntity rack) || !rack.hasMounts()) {
            return null;
        }

        var mount = mountAt(mounts, core, state, hit.getLocation());

        if (mount < 0) {
            return null;
        }

        var held = rack.getItem(mount);

        if (held.isEmpty()) {
            if (stack.isEmpty()) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }

            // Pistols go only on the single (wall) rack and are refused on the tall racks; the armory display case
            // lays guns flat, so a pistol fits there too.
            if (
                stack.is(com.human.common.registry.tag.HumanItemTags.SIDEARMS)
                    && design != CosmeticDesign.WALL_WEAPON_RACK
                    && design != CosmeticDesign.ARMORY_DISPLAY_CASE
            ) {
                if (!level.isClientSide) {
                    player.displayClientMessage(
                        net.minecraft.network.chat.Component.translatable("message.avp_human.cosmetic.sidearm_wall_rack_only"),
                        true
                    );
                }

                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }

            if (!level.isClientSide) {
                rack.setItem(mount, stack.copyWithCount(1));

                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }

                level.playSound(
                    null,
                    pos,
                    com.human.common.registry.init.HumanSoundEvents.BLOCK_COSMETIC_ITEM_PLACE.get(),
                    SoundSource.BLOCKS,
                    1.0F,
                    0.8F
                );
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide) {
            rack.setItem(mount, ItemStack.EMPTY);

            if (stack.isEmpty()) {
                player.setItemInHand(hand, held);
            } else if (!player.getInventory().add(held)) {
                player.drop(held, false);
            }

            level.playSound(
                null,
                pos,
                com.human.common.registry.init.HumanSoundEvents.BLOCK_COSMETIC_ITEM_TAKE.get(),
                SoundSource.BLOCKS,
                1.0F,
                0.8F
            );
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * The mount under {@code hit}, or -1. The hit is turned back into the model's own pixels - the exact inverse of how
     * the piece is drawn (facing turn about Y, then for floor/ceiling mounts the X turn about the block middle) - and
     * the nearest mount whose clickable area holds it wins.
     */
    private int mountAt(float[][] mounts, BlockPos core, BlockState state, net.minecraft.world.phys.Vec3 hit) {
        double x = (hit.x - core.getX()) * 16 - 8, y = (hit.y - core.getY()) * 16, z = (hit.z - core.getZ()) * 16 - 8;

        // undo the facing turn (BLib: north 0, south 180, west 90, east 270 degrees about +Y)
        double a = Math.toRadians(switch (state.getValue(FACING)) {
            case SOUTH -> 180;
            case WEST -> 90;
            case EAST -> 270;
            default -> 0;
        });
        double mx = x * Math.cos(a) - z * Math.sin(a), mz = x * Math.sin(a) + z * Math.cos(a);
        double my = y;

        // undo a floor (+90) / ceiling (-90) X turn about the block middle
        var mount = state.hasProperty(MOUNT) ? state.getValue(MOUNT) : CosmeticMount.WALL;

        if (mount != CosmeticMount.WALL) {
            double p = Math.toRadians(mount == CosmeticMount.FLOOR ? 90 : -90);
            double yy = my - 8;
            double ny = yy * Math.cos(p) + mz * Math.sin(p), nz = -yy * Math.sin(p) + mz * Math.cos(p);
            my = ny + 8;
            mz = nz;
        }

        int best = -1;
        double bestDistance = Double.MAX_VALUE;

        for (int i = 0; i < mounts.length; i++) {
            var m = mounts[i];
            double dx = Math.abs(mx - m[0]), dy = Math.abs(my - m[1]);

            if (dx <= m[5] + 1 && dy <= m[6] + 1 && dx + dy < bestDistance) {
                best = i;
                bestDistance = dx + dy;
            }
        }

        return best;
    }

    /** A rack's guns drop when its core goes - broken, blown up or replaced - so nothing is ever lost. */
    @Override
    protected void onRemove(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState newState,
        boolean movedByPiston
    ) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CosmeticBlockEntity decor) {
            if (decor.hasMounts()) {
                net.minecraft.world.Containers.dropContents(level, pos, decor.items());
            }

            if (!decor.holoMap().isEmpty()) {
                net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, decor.holoMap());
            }

            if (decor.storage() != null) {
                net.minecraft.world.Containers.dropContents(level, pos, decor.storage());
            }

            // the armor stand's armor drops - never deleted
            for (var piece : decor.allStandArmor()) {
                net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, piece.copy());
            }

            // the old aquarium's fish come out as their buckets (or full nets) - never deleted
            for (var fish : decor.tankFish()) {
                net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, fish.copy());
            }

            // food still on the stove's burners comes off raw - never deleted
            for (var food : decor.stoveFood()) {
                net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, food.copy());
            }
        }

        // a switched-on panel taken away must switch off whatever it was powering
        if (!state.is(newState.getBlock()) && CosmeticFunctions.signal(state) > 0) {
            CosmeticFunctions.updateRedstone(this, level, pos, state);
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Bunk beds - sleep through the night and set the respawn point; two sleepers
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Sleeps the player in the bunk they clicked (the top one for a click on the upper block). Refusals are vanilla's
     * own. On success the respawn point is forced to the floor in front of the bunk, so respawning needs no hook.
     */
    private InteractionResult sleep(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        var core = corePos(pos, state);
        var facing = state.getValue(FACING);
        var sleepingPos = CosmeticBunks.sleepingPos(this, core, facing, hit.getLocation().y);

        if (CosmeticBunks.occupied(level, sleepingPos)) {
            player.displayClientMessage(Component.translatable("block.minecraft.bed.occupied"), true);
            return InteractionResult.CONSUME;
        }

        player.startSleepInBed(sleepingPos).ifLeft(problem -> {
            if (problem.getMessage() != null) {
                player.displayClientMessage(problem.getMessage(), true);
            }
        }).ifRight(slept -> {
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                serverPlayer.setRespawnPosition(
                    level.dimension(),
                    CosmeticBunks.respawnPoint(sleepingPos, core, facing),
                    facing.getOpposite().toYRot(),
                    true,
                    false
                );
            }
        });

        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Seating - chairs, the sofa and other seating seat the player
    // ------------------------------------------------------------------------------------------------------------

    /** Sits the player on the free seat nearest the click; null when this piece has no seats (or the player sneaks). */
    private @Nullable InteractionResult sit(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        var seats = CosmeticFunctions.seats(design);

        if (seats == null || player.isShiftKeyDown() || player.isPassenger()) {
            return null;
        }

        var core = corePos(pos, state);
        var facing = state.getValue(FACING);
        Vec3 best = null;
        float bestTurn = 0;
        var bestDistance = Double.MAX_VALUE;

        for (var seat : seats) {
            var at = modelToWorld(core, facing, seat[0], seat[1], seat[2]);
            var distance = at.distanceToSqr(hit.getLocation());

            if (distance < bestDistance && !CosmeticSeatEntity.occupied(level, at)) {
                best = at;
                bestTurn = seat[3];
                bestDistance = distance;
            }
        }

        if (best == null) {
            return InteractionResult.sidedSuccess(level.isClientSide); // every seat taken: swallow the click
        }

        if (!level.isClientSide) {
            var seat = CosmeticSeatEntity.create(level, core, best, facing);
            level.addFreshEntity(seat);
            player.setYRot(facing.toYRot() + bestTurn);
            player.setYHeadRot(player.getYRot());
            player.startRiding(seat);
            level.playSound(
                null,
                pos,
                com.human.common.registry.init.HumanSoundEvents.BLOCK_COSMETIC_SIT.get(),
                SoundSource.BLOCKS,
                0.8F,
                0.9F
            );
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * A point in the model's own pixels, in the world: the same turn the piece is drawn with (BLib: north 0, south 180,
     * west 90, east 270 degrees about +Y, right-handed) about the core block's bottom centre.
     */
    public static Vec3 modelToWorld(BlockPos core, Direction facing, double x, double y, double z) {
        var a = Math.toRadians(switch (facing) {
            case SOUTH -> 180;
            case WEST -> 90;
            case EAST -> 270;
            default -> 0;
        });
        var wx = x * Math.cos(a) + z * Math.sin(a);
        var wz = -x * Math.sin(a) + z * Math.cos(a);

        return new Vec3(core.getX() + 0.5 + wx / 16.0, core.getY() + y / 16.0, core.getZ() + 0.5 + wz / 16.0);
    }

    /** Pieces that open with a lid or a case latch rather than a door - they sound like a case, not a cabinet. */
    private static final java.util.Set<CosmeticDesign> LIDDED = java.util.EnumSet.of(
        CosmeticDesign.TOOL_CHEST,
        CosmeticDesign.SAMPLE_FREEZER,
        CosmeticDesign.CARGO_CRATE,
        CosmeticDesign.FIELD_SUPPLY_CASE,
        CosmeticDesign.TISSUE_STORAGE,
        CosmeticDesign.TRASH_BIN,
        CosmeticDesign.RECYCLING_BIN,
        CosmeticDesign.BIOHAZARD_BIN
    );

    /** The opening or closing sound for a piece: a case for lidded pieces, a cabinet door for everything else. */
    public static SoundEvent doorSound(CosmeticDesign design, boolean open) {
        if (LIDDED.contains(design)) {
            return open
                ? com.human.common.registry.init.HumanSoundEvents.BLOCK_COSMETIC_LID_OPEN.get()
                : com.human.common.registry.init.HumanSoundEvents.BLOCK_COSMETIC_LID_CLOSE.get();
        }

        return open
            ? com.human.common.registry.init.HumanSoundEvents.BLOCK_COSMETIC_DOOR_OPEN.get()
            : com.human.common.registry.init.HumanSoundEvents.BLOCK_COSMETIC_DOOR_CLOSE.get();
    }

    /** Every cell carries the same value, so the whole piece agrees whichever block is looked at. */
    protected <V extends Comparable<V>> void setOnEveryCell(Level level, BlockPos pos, BlockState state, Property<V> property, V value) {
        var core = corePos(pos, state);
        var coreState = level.getBlockState(core);

        if (!coreState.is(this)) {
            return;
        }

        for (var cell : cells()) {
            var cellPos = cellPos(core, coreState.getValue(FACING), cell);
            var cellState = level.getBlockState(cellPos);

            if (cellState.is(this) && cellState.hasProperty(property)) {
                level.setBlock(cellPos, cellState.setValue(property, value), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** The fabric tint of this block in {@code state} - read by the block-colour hook. */
    public int fabricTint(BlockState state) {
        var fabric = state.hasProperty(FABRIC) ? state.getValue(FABRIC) : CosmeticFabric.DEFAULT;

        return fabric.tint(design.blockName(style));
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        Item.@NotNull TooltipContext context,
        @NotNull List<Component> tooltip,
        @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltip, flag);

        if (dyeable(design)) {
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.dye_hint").withStyle(ChatFormatting.GRAY));
        }

        if (CosmeticStorage.has(design)) {
            tooltip.add(
                Component.translatable("tooltip.avp_human.cosmetic.storage_hint", CosmeticStorage.SLOTS.get(design))
                    .withStyle(ChatFormatting.GRAY)
            );
        } else if (hasDoors(design)) {
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.door_hint").withStyle(ChatFormatting.GRAY));
        }

        // the grinder and the saw open their work screens on a right-click; their spin is sneak + right-click (own
        // hint)
        if (spins(design) && design != CosmeticDesign.MAPPING_TABLE && !CosmeticFunctions.opensScreen(design)) {
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.spin_hint").withStyle(ChatFormatting.GRAY));
        }

        if (CosmeticModelTables.SLOT_BONES.containsKey(design.id())) {
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.shelf_hint").withStyle(ChatFormatting.GRAY));
        } else if (CosmeticModelTables.SLOTS.containsKey(design.id())) {
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.rack_hint").withStyle(ChatFormatting.GRAY));
        }

        if (design == CosmeticDesign.SPECIMEN_JAR) {
            var mob = JarSpecimens.fromItem(stack);

            if (mob != null) {
                tooltip.add(
                    Component.translatable("tooltip.avp_human.cosmetic.jar_holds", JarSpecimens.name(mob)).withStyle(ChatFormatting.GRAY)
                );
                tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.jar_release_hint").withStyle(ChatFormatting.DARK_GRAY));
            } else {
                tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.jar_catch_hint").withStyle(ChatFormatting.GRAY));
            }

            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.jar_hint").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.jar_empty_hint").withStyle(ChatFormatting.GRAY));
        }

        if (CosmeticFunctions.hasSeats(design)) {
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.seat_hint").withStyle(ChatFormatting.GRAY));
        }

        var function = CosmeticFunctions.HINTS.get(design);

        if (function != null) {
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic." + function + "_hint").withStyle(ChatFormatting.GRAY));
        }

        if (CosmeticBunks.isBunk(design)) {
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.bunk_hint").withStyle(ChatFormatting.GRAY));
        }

        if (design == CosmeticDesign.MAPPING_TABLE) {
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.holo_hint").withStyle(ChatFormatting.GRAY));
        }

        if (design == CosmeticDesign.WALL_DISPLAY_ARRAY || design == CosmeticDesign.BRIEFING_TABLE) {
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.wall_map_hint").withStyle(ChatFormatting.GRAY));
        }

        if (design.mount() == CosmeticDesign.Mount.WALL) {
            tooltip.add(Component.translatable("tooltip.avp_human.cosmetic.mount_hint").withStyle(ChatFormatting.GRAY));
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Redstone - the switch panel is a lever, the keypad and access panel are buttons
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected boolean isSignalSource(@NotNull BlockState state) {
        return state.hasProperty(CosmeticFunctions.POWERED);
    }

    @Override
    protected int getSignal(
        @NotNull BlockState state,
        net.minecraft.world.level.@NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull Direction direction
    ) {
        return CosmeticFunctions.signal(state);
    }

    @Override
    protected int getDirectSignal(
        @NotNull BlockState state,
        net.minecraft.world.level.@NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull Direction direction
    ) {
        return CosmeticFunctions.directSignal(state, direction);
    }

    /**
     * While the stove cooks, each loaded burner puffs smoke and the stove sizzles now and then. Client-side display
     * ticks only, like a campfire's.
     */
    @Override
    public void animateTick(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        net.minecraft.util.@NotNull RandomSource random
    ) {
        if (
            design != CosmeticDesign.STOVE || cell(state) != 0
                || !(level.getBlockEntity(pos) instanceof CosmeticBlockEntity stove) || !stove.isStoveCooking()
        ) {
            return;
        }

        var facing = state.getValue(FACING);

        for (int i = 0; i < CosmeticBlockEntity.STOVE_BURNERS; i++) {
            if (stove.stoveFoodAt(i).isEmpty() || random.nextFloat() > 0.35F) {
                continue;
            }

            var spot = CosmeticBlockEntity.STOVE_BURNER_SPOTS[i];
            var at = modelToWorld(pos, facing, spot[0], CosmeticBlockEntity.STOVE_HOB_TOP + 1, spot[1]);
            level.addParticle(
                net.minecraft.core.particles.ParticleTypes.SMOKE,
                at.x + (random.nextDouble() - 0.5) * 0.15,
                at.y,
                at.z + (random.nextDouble() - 0.5) * 0.15,
                0.0,
                0.03,
                0.0
            );
        }

        if (random.nextInt(4) == 0) {
            level.playLocalSound(
                pos,
                net.minecraft.sounds.SoundEvents.SMOKER_SMOKE,
                net.minecraft.sounds.SoundSource.BLOCKS,
                0.5F + random.nextFloat() * 0.3F,
                0.9F + random.nextFloat() * 0.3F,
                false
            );
        }

        if (random.nextInt(6) == 0) {
            level.playLocalSound(
                pos,
                net.minecraft.sounds.SoundEvents.CAMPFIRE_CRACKLE,
                net.minecraft.sounds.SoundSource.BLOCKS,
                0.4F,
                1.2F + random.nextFloat() * 0.3F,
                false
            );
        }
    }

    /** A pressed keypad or access panel lets go. */
    @Override
    protected void tick(
        @NotNull BlockState state,
        net.minecraft.server.level.@NotNull ServerLevel level,
        @NotNull BlockPos pos,
        net.minecraft.util.@NotNull RandomSource random
    ) {
        CosmeticFunctions.release(this, state, level, pos);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        if (cell(state) != 0) {
            return RenderShape.INVISIBLE;
        }

        return design.animated() ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
    }

    /** Only the holotable ticks (on the server, to keep its projection up to date); every other piece never does. */
    @Override
    public <T extends BlockEntity> net.minecraft.world.level.block.entity.@Nullable BlockEntityTicker<T> getTicker(
        @NotNull Level level,
        @NotNull BlockState state,
        net.minecraft.world.level.block.entity.@NotNull BlockEntityType<T> type
    ) {
        // Client: a machine piece (fan, saw, lathe, ...) plays its working loop while it runs.
        if (level.isClientSide) {
            var hook = CosmeticBlockEntity.clientTicker;

            if (hook == null || !spins(design)) {
                return null;
            }

            return (tickLevel, tickPos, tickState, entity) -> {
                if (entity instanceof CosmeticBlockEntity decor) {
                    hook.accept(decor);
                }
            };
        }

        // The stove cooks on the server; its tick returns at once while the burners are empty.
        if (design == CosmeticDesign.STOVE) {
            return (tickLevel, tickPos, tickState, entity) -> {
                if (entity instanceof CosmeticBlockEntity stove) {
                    stove.stoveTick();
                }
            };
        }

        if (!isMapDisplay(design)) {
            return null;
        }

        return (tickLevel, tickPos, tickState, entity) -> {
            if (entity instanceof CosmeticBlockEntity holo && tickLevel instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                holo.serverTick(serverLevel);
            }
        };
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        // Animated pieces, storage on any piece (a baked crate keeps a block entity for its contents), and the armor
        // stand, which keeps the armor put on it.
        return (design.animated() || CosmeticStorage.has(design) || design == CosmeticDesign.ARMOR_STAND) && cell(state) == 0
            ? new CosmeticBlockEntity(pos, state)
            : null;
    }
}
