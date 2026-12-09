package com.human.mixin.client;

import com.human.client.effect.NukedFoliageTint;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.color.block.BlockTintCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ColorResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Registers a tint cache for {@link NukedFoliageTint#FALLOUT_WEIGHT_RESOLVER}: {@code ClientLevel.getBlockTint} doesn't
 * null-check the cache lookup, so an unregistered resolver throws. Done here rather than NeoForge's
 * {@code ColorResolverManager} so it covers both loaders; vanilla's cache also gets invalidated on chunk reload and
 * biome resend, which a nuke relies on.
 */
@Mixin(ClientLevel.class)
public abstract class MixinClientLevel_NukedFoliageTint {

    @Shadow
    @Final
    private Object2ObjectArrayMap<ColorResolver, BlockTintCache> tintCaches;

    @Shadow
    public abstract int calculateBlockTint(net.minecraft.core.BlockPos blockPos, ColorResolver colorResolver);

    @Inject(method = "<init>", at = @At("RETURN"))
    private void avp_human$registerFalloutTintCache(CallbackInfo callbackInfo) {
        tintCaches.put(
            NukedFoliageTint.FALLOUT_WEIGHT_RESOLVER,
            new BlockTintCache(pos -> calculateBlockTint(pos, NukedFoliageTint.FALLOUT_WEIGHT_RESOLVER))
        );
    }
}
