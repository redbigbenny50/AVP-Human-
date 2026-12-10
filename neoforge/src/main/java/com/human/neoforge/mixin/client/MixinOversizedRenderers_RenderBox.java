package com.human.neoforge.mixin.client;

import com.human.client.render.OversizedRender;
import com.human.client.render.block.CrateRenderer;
import com.human.client.render.block.CryotankRenderer;
import com.human.client.render.block.FabricatorRenderer;
import com.human.client.render.block.FluidTankRenderer;
import com.human.client.render.block.HydroelectricGeneratorRenderer;
import com.human.client.render.block.QuarryTerminalRenderer;
import com.human.client.render.block.VaporizerRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Gives every oversized renderer {@code getRenderBoundingBox} with its real size ({@link OversizedRender}). Embeddium
 * frustum-tests that method itself instead of asking {@link MixinClientHooks_OversizedRenders}, and the default box is
 * one block, so quarries, crates and fabricators blinked out. The parameter is the erased {@code BlockEntity} so it
 * overrides NeoForge's {@code IBlockEntityRendererExtension} default; that interface is NeoForge-only, hence a mixin.
 */
@Mixin(
    {
        QuarryTerminalRenderer.class,
        CrateRenderer.class,
        FabricatorRenderer.class,
        FluidTankRenderer.class,
        CryotankRenderer.class,
        HydroelectricGeneratorRenderer.class,
        VaporizerRenderer.class,
        // Cosmetic Crafter (3x2x2) and the big cosmetic pieces: without these Embeddium culls them by their core block.
        com.human.client.render.block.CosmeticCrafterRenderer.class,
        com.human.client.render.block.CosmeticDecorRenderer.class,
        // A joined aquarium spans up to 25 x 23 x 25 blocks; without this its water and fish vanished with its core
        // block.
        com.human.client.render.block.AquariumTankRenderer.class
    }
)
public abstract class MixinOversizedRenderers_RenderBox {

    @SuppressWarnings("unchecked")
    public AABB getRenderBoundingBox(BlockEntity blockEntity) {
        return ((OversizedRender<BlockEntity>) (Object) this).renderBox(blockEntity);
    }
}
