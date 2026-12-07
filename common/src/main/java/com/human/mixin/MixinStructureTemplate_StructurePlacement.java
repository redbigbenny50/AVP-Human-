package com.human.mixin;

import com.human.common.gameplay.worldgen.structure.StructurePlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Dec 7 - opens a {@link StructurePlacement} for the length of one template placement, so our block entities can
 * re-point links to other blocks of the same structure (see BLib's {@code StructurePlacedBlockEntity}). Placement is
 * unchanged; this only records where it is going.
 */
@Mixin(StructureTemplate.class)
public abstract class MixinStructureTemplate_StructurePlacement {

    @Shadow
    @Final
    private List<StructureTemplate.Palette> palettes;

    @Inject(method = "placeInWorld", at = @At("HEAD"))
    private void avp_human$beginPlacement(
        ServerLevelAccessor level,
        BlockPos offset,
        BlockPos pos,
        StructurePlaceSettings settings,
        RandomSource random,
        int flags,
        CallbackInfoReturnable<Boolean> cir
    ) {
        StructurePlacement.begin((StructureTemplate) (Object) this, palettes, offset, settings);
    }

    @Inject(method = "placeInWorld", at = @At("RETURN"))
    private void avp_human$endPlacement(
        ServerLevelAccessor level,
        BlockPos offset,
        BlockPos pos,
        StructurePlaceSettings settings,
        RandomSource random,
        int flags,
        CallbackInfoReturnable<Boolean> cir
    ) {
        StructurePlacement.end();
    }
}
