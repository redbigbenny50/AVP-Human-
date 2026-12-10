package com.human.common.gameplay.acid;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The three xeno acids as fluids, each acting like its avp_alien blood: same block-eating rate and immunities, same
 * effect on anything in it. Xeno burns and smokes, nether also sets fire, irradiated freezes (blocks to blue ice) and
 * irradiates. avp_alien tags are named by id, so the fluids load without it; then they cannot be made and are hidden
 * (see {@link AcidAvailability}).
 */
public enum AcidKind {

    XENO("xeno_acid", 0xA09E09, "acid_immune"),
    NETHER("nether_xeno_acid", 0x4E65E5, "nether_acid_immune"),
    IRRADIATED("irradiated_xeno_acid", 0x36C1BE, "irradiated_acid_immune");

    /** avp_alien's resin veins and webs: irradiated acid destroys them outright rather than freezing them. */
    private static final TagKey<Block> RESIN_VEINS = alienBlockTag("resin_veins");

    private static final TagKey<Block> RESIN_WEBS = alienBlockTag("resin_webs");

    /** avp_alien's nether resin: irradiated acid turns it to netherrack, and eats it even though it is acid-immune. */
    private static final TagKey<Block> NETHER_RESIN = alienBlockTag("nether_resin");

    private final String id;

    private final int color;

    private final TagKey<Block> immune;

    AcidKind(String id, int color, String immuneTag) {
        this.id = id;
        this.color = color;
        this.immune = alienBlockTag(immuneTag);
    }

    /**
     * The fluid's id, and its liquid block's: {@code xeno_acid}, {@code nether_xeno_acid},
     * {@code irradiated_xeno_acid}.
     */
    public String id() {
        return id;
    }

    /** The blood's colour - avp_alien's own acid particle colour (irradiated: its chitin's teal). */
    public int color() {
        return color;
    }

    /**
     * Whether this acid eats {@code state}, by avp_alien's own rule (AcidBlockDamageUtil.canAcidDestroyBlock).
     * Irradiated acid always takes nether resin, turning it to netherrack.
     */
    public boolean canEat(BlockState state) {
        // Nothing that holds things and nothing protected, as avp_alien's acid: poured acid ate shulker boxes and every
        // machine, with no drops.
        if (
            state.isAir()
                || state.hasBlockEntity()
                || state.is(com.blib.api.common.tag.v1.BLibBlockTags.SHOULD_NOT_BE_DESTROYED)
                || state.getBlock().defaultDestroyTime() < 0
        ) {
            return false;
        }

        if (this == IRRADIATED && state.is(NETHER_RESIN)) {
            return true;
        }

        return !state.is(immune);
    }

    /** Irradiated acid: what a block it has eaten through becomes - null when it simply goes (veins and webs). */
    public static BlockState frozenRemains(BlockState eaten) {
        if (eaten.is(RESIN_VEINS) || eaten.is(RESIN_WEBS)) {
            return null;
        }

        return eaten.is(NETHER_RESIN)
            ? net.minecraft.world.level.block.Blocks.NETHERRACK.defaultBlockState()
            : net.minecraft.world.level.block.Blocks.BLUE_ICE.defaultBlockState();
    }

    private static TagKey<Block> alienBlockTag(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("avp_alien", path));
    }
}
