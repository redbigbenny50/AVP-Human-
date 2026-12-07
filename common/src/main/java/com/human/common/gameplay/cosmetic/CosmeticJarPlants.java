package com.human.common.gameplay.cosmetic;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.BaseCoralPlantTypeBlock;
import net.minecraft.world.level.block.BigDripleafBlock;
import net.minecraft.world.level.block.BigDripleafStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CaveVinesBlock;
import net.minecraft.world.level.block.CaveVinesPlantBlock;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.HangingRootsBlock;
import net.minecraft.world.level.block.SporeBlossomBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.WeepingVinesBlock;
import net.minecraft.world.level.block.WeepingVinesPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;

/**
 * What a specimen jar can hold. Dec 6 - [stated] "the specimen jar i think should be able to have like plants inside of
 * it. right now its just a jar with a bad pixel image of a face hugger", then "it can have larger plants put inside too
 * like two tall or even spore blossoms they just shrink to fit."
 * <p>
 * His rulings: the jar shows the REAL plant it was clicked with (any sapling, flower, mushroom, fern and so on); the
 * facehugger is gone; a new jar is empty; the item is not used up.
 * </p>
 * <p>
 * A plant is any block item whose block is a plant by how it is built - so other mods' flowers and saplings work with
 * no list to keep up - or is in the game's flower, sapling or crop tags.
 * </p>
 * <p>
 * Dec 6, later - [stated] "organic items can also go in the specimen jar for example royal jelly or bones or rotten
 * flesh etc. we can use the loot gene system to identify these." An organic item is shown as the item itself, standing
 * in the jar. It is organic when any mob can drop it by the loot gene rules ({@code LootGenes.isMobDrop}) or when it is
 * in the {@link #ORGANIC} tag - which holds the organic things the gene rules leave out on purpose (the jellies, plated
 * chitin), the ones no mob drops as loot (eggs, scutes, shells), and the small vanilla skulls.
 * </p>
 * <p>
 * Dec 6, later still - [stated] "specimen jar allows xeno heads? that is incorrect they are way to big to squeeze into
 * those", then "that also applies to the mob heads. a single mob head can go in a jar but a large one like the warden
 * skull for example cant". So an ordinary mob head goes in and a big one does not - see {@link #isBigHead}.
 * </p>
 */
public final class CosmeticJarPlants {

    private CosmeticJarPlants() {}

    /** Organic items the loot gene rules do not name. A data pack can add to it. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> ORGANIC = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.ITEM,
        com.human.HumanResources.location("specimen_jar_organic")
    );

    /** Whether the jar takes this item at all: a plant or an organic item. */
    public static boolean accepts(net.minecraft.world.level.Level level, ItemStack stack) {
        return plantOf(stack) != null || isOrganic(level, stack);
    }

    /**
     * Whether an item is organic. ⚠ Only the server can read loot tables. A client answers with the loot gene rules'
     * own cheap test (could this item be a mob drop at all), which never says no where the server says yes; where it
     * says yes and the server no, the click simply does nothing.
     */
    public static boolean isOrganic(net.minecraft.world.level.Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        if (stack.is(ORGANIC)) {
            return true;
        }

        if (isHead(stack)) {
            return !isBigHead(stack);
        }

        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            return com.human.common.gameplay.gene.LootGenes.isMobDrop(server, stack.getItem());
        }

        return com.human.common.gameplay.gene.LootGenes.isEligible(stack);
    }

    /** Heads too big for a jar that the rule in {@link #isBigHead} does not already know. A data pack can add to it. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> TOO_BIG = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.ITEM,
        com.human.HumanResources.location("specimen_jar_too_big")
    );

    /** Any mob head: a placeable block worn in the head slot, or in the game's skull tag. */
    private static boolean isHead(ItemStack stack) {
        if (stack.is(net.minecraft.tags.ItemTags.SKULLS)) {
            return true;
        }

        var equipable = net.minecraft.world.item.Equipable.get(stack);
        return equipable != null
            && equipable.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.HEAD
            && stack.getItem() instanceof BlockItem;
    }

    /**
     * Whether a head is too big to squeeze into a jar. [stated] "a single mob head can go in a jar but a large one like
     * the warden skull for example cant", and of xenomorph heads "they are way to big to squeeze into those".
     * <p>
     * A head's block shape cannot answer this - every xenomorph head, the queen's included, uses the same small box as
     * a zombie head - so it goes by whose head it is: every avp_alien head and every avp_predator head, skull and
     * trophy is big (xenomorphs, the Warden, the Elder Guardian, the Ravager), so a strain or boss added later is
     * refused with no list to keep up; and anything in the {@link #TOO_BIG} tag, which starts with the dragon head. Any
     * other head - vanilla's, a person's, another mod's ordinary mob head - is one mob's head and goes in.
     * </p>
     */
    private static boolean isBigHead(ItemStack stack) {
        if (stack.is(TOO_BIG)) {
            return true;
        }

        var namespace = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
        return namespace.equals("avp_alien") || namespace.equals("avp_predator");
    }

    /** The plant block an item stands for, or null when it is shown as the item itself. */
    public static @Nullable Block plantOf(net.minecraft.world.item.Item item) {
        return item instanceof BlockItem block && isPlant(block.getBlock()) ? block.getBlock() : null;
    }

    /** The plant block an item stands for, or null when the item is not a plant. */
    public static @Nullable Block plantOf(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem item)) {
            return null;
        }

        var block = item.getBlock();
        return isPlant(block) ? block : null;
    }

    public static boolean isPlant(Block block) {
        if (
            block instanceof BushBlock
                || block instanceof GrowingPlantBlock
                || block instanceof CactusBlock
                || block instanceof SugarCaneBlock
                || block instanceof BambooStalkBlock
                || block instanceof BambooSaplingBlock
                || block instanceof BaseCoralPlantTypeBlock
                || block instanceof SporeBlossomBlock
                || block instanceof HangingRootsBlock
                || block instanceof BigDripleafBlock
                || block instanceof BigDripleafStemBlock
        ) {
            return true;
        }

        var state = block.defaultBlockState();
        return state.is(BlockTags.FLOWERS) || state.is(BlockTags.SAPLINGS) || state.is(BlockTags.CROPS);
    }

    /**
     * True for a plant that hangs from above (a spore blossom, hanging roots, vines): it is hung from the jar's lid.
     */
    public static boolean hangs(Block block) {
        return block instanceof SporeBlossomBlock
            || block instanceof HangingRootsBlock
            || block instanceof CaveVinesBlock
            || block instanceof CaveVinesPlantBlock
            || block instanceof WeepingVinesBlock
            || block instanceof WeepingVinesPlantBlock;
    }

    /** True for a plant two blocks tall (a sunflower, tall grass, a large fern): both halves are shown. */
    public static boolean isTall(Block block) {
        return block.defaultBlockState().hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF);
    }

    /**
     * How the plant is shown: its usual state, fully grown where it has an age (wheat as ripe wheat, not as a seedling)
     * and with its berries on. For a two-tall plant, {@code upper} picks the half.
     */
    public static BlockState shown(Block block, boolean upper) {
        var state = block.defaultBlockState();

        for (var property : state.getProperties()) {
            if (property instanceof IntegerProperty age && property.getName().equals("age")) {
                var max = 0;

                for (var value : age.getPossibleValues()) {
                    max = Math.max(max, value);
                }

                // A cactus, cane or kelp only counts its growing with its age; they look the same at any.
                state = state.setValue(age, max);
            }
        }

        if (state.hasProperty(BlockStateProperties.BERRIES)) {
            state = state.setValue(BlockStateProperties.BERRIES, true);
        }

        if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, false);
        }

        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            state = state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, upper ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
        }

        return state;
    }
}
