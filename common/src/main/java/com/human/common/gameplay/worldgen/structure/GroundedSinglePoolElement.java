package com.human.common.gameplay.worldgen.structure;

import com.human.common.registry.init.HumanStructureTypes;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * A single-piece pool element that reports its own {@code ground_level_delta} from the pool file. Vanilla's
 * always reports one block above the file bottom, but the mining camps have nine layers under their grass (at
 * y 9), so terrain blending carved a pit eight blocks deep round them. With 10 (y 9 plus vanilla's one) the grass
 * is treated as ground.
 */
public class GroundedSinglePoolElement extends SinglePoolElement {

    public static final String NAME = "grounded_single_pool_element";

    public static final MapCodec<GroundedSinglePoolElement> CODEC = RecordCodecBuilder.mapCodec(
        instance -> instance.group(
            templateCodec(),
            processorsCodec(),
            projectionCodec(),
            overrideLiquidSettingsCodec(),
            Codec.intRange(0, 256).fieldOf("ground_level_delta").forGetter(element -> element.groundLevelDelta)
        )
            .apply(instance, GroundedSinglePoolElement::new)
    );

    private final int groundLevelDelta;

    protected GroundedSinglePoolElement(
        Either<ResourceLocation, StructureTemplate> template,
        Holder<StructureProcessorList> processors,
        StructureTemplatePool.Projection projection,
        Optional<LiquidSettings> overrideLiquidSettings,
        int groundLevelDelta
    ) {
        super(template, processors, projection, overrideLiquidSettings);
        this.groundLevelDelta = groundLevelDelta;
    }

    @Override
    public int getGroundLevelDelta() {
        return groundLevelDelta;
    }

    @Override
    public @NotNull StructurePoolElementType<?> getType() {
        return HumanStructureTypes.GROUNDED_SINGLE_POOL_ELEMENT.get();
    }

    @Override
    public String toString() {
        return "GroundedSingle[" + template + ", ground " + groundLevelDelta + "]";
    }
}
