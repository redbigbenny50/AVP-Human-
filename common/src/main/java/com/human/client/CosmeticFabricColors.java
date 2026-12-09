package com.human.client;

import com.human.common.gameplay.cosmetic.CosmeticBlock;
import com.human.common.gameplay.cosmetic.CosmeticDesign;
import com.human.common.registry.init.HumanCosmetics;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;

/**
 * The dyed cosmetic fabric colour (only cushions and fabrics take dye). Fabric faces carry tint index 0 over a
 * greyscale texture, so this is the colour the player sees: the dye's, or the faction's fabric colour while undyed.
 * <p>
 * Registered in vanilla's colour table because Sodium and Embeddium read providers from it directly. Tried from
 * {@code BlockColors.createDefault} and again on {@code ClientLevel} creation; nothing is resolved until every cosmetic
 * holder is bound, since NeoForge may not have registered them yet at the first call.
 */
public final class CosmeticFabricColors {

    private static boolean registered;

    /** Vanilla's water colour where no biome applies (Biome default water colour 4159204). */
    private static final int WATER_DEFAULT = 0x3F76E4;

    private CosmeticFabricColors() {}

    /**
     * Registers the fabric colour provider if it isn't yet and every cosmetic block is registered; otherwise nothing.
     */
    public static void register(@Nullable BlockColors colors) {
        if (registered || colors == null) {
            return;
        }
        var dyeable = new ArrayList<Block>();
        var water = new ArrayList<Block>();
        for (var holder : HumanCosmetics.DECOR_BLOCKS.values()) {
            if (!holder.isBound()) {
                // Not registered yet - resolving it would crash. Retried when a world is joined.
                return;
            }
            if (holder.get() instanceof CosmeticBlock block && CosmeticBlock.dyeable(block.design())) {
                dyeable.add(block);
            }
            if (holder.get() instanceof CosmeticBlock block && block.design() == CosmeticDesign.SINK_UNIT) {
                water.add(block);
            }
        }
        registered = true;
        // The sink's basin water uses vanilla's still water texture on tint index 1, coloured by the biome like real
        // water.
        if (!water.isEmpty()) {
            colors.register(
                (state, level, pos, tintIndex) -> tintIndex != 1
                    ? -1
                    : level != null && pos != null ? BiomeColors.getAverageWaterColor(level, pos) : WATER_DEFAULT,
                water.toArray(Block[]::new)
            );
        }
        if (dyeable.isEmpty()) {
            return;
        }
        colors.register(
            (state, level, pos, tintIndex) -> tintIndex == 0 && state.getBlock() instanceof CosmeticBlock block
                ? block.fabricTint(state)
                : -1,
            dyeable.toArray(Block[]::new)
        );
    }
}
