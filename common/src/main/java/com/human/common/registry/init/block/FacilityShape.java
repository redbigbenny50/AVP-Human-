package com.human.common.registry.init.block;

import com.blib.api.common.registry.v1.BLibHolder;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * A slab, stairs or wall cut from a W-Y or USCM facility block. Kept in its own list ({@code SHAPES}) because
 * shapes need vanilla tags and a doubled slab drops two. Only made on the stonecutter from the licensed base block,
 * so the fabricator-only faction rule still holds.
 */
public record FacilityShape(
    BLibHolder<Block> block,
    BLibHolder<Item> item,
    BLibHolder<Block> base,
    Kind kind,
    String id,
    String name,
    String baseId
) {

    public enum Kind {
        SLAB,
        STAIRS,
        WALL
    }

    /** "W-Y Wall" makes "W-Y Low Wall", not "W-Y Wall Wall"; anything else just gains " Wall". */
    public static String wallName(String baseName) {
        return baseName.endsWith(" Wall") ? baseName.substring(0, baseName.length() - 5) + " Low Wall" : baseName + " Wall";
    }
}
