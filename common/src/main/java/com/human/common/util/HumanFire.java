package com.human.common.util;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What avp_human counts as a fire block: vanilla's fire tag, any vanilla fire block, or {@code avp_human:fires}
 * (Burnt's flames, optionally, plus anything a data pack adds). Vapors, marines and other fire checks ask this, so
 * modded flames that are not vanilla fire still count.
 */
public final class HumanFire {

    public static final TagKey<Block> FIRES = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("avp_human", "fires"));

    private HumanFire() {}

    public static boolean isFire(BlockState state) {
        return state.is(BlockTags.FIRE) || state.getBlock() instanceof BaseFireBlock || state.is(FIRES);
    }
}
