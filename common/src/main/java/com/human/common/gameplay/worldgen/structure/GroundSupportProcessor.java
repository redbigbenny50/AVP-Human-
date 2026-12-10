package com.human.common.gameplay.worldgen.structure;

import com.human.common.registry.init.HumanStructureTypes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Leaves out a bottom-layer block that has nothing to stand on (a lantern over a dip would otherwise hang in the air).
 * Jigsaw placement never asks a block whether it can stay, so this does. Only the lowest layer is checked, since only
 * it stands on the world; higher blocks stand on the structure's own, not placed yet.
 */
public class GroundSupportProcessor extends StructureProcessor {

    public static final String NAME = "ground_support";

    public static final GroundSupportProcessor INSTANCE = new GroundSupportProcessor();

    public static final MapCodec<GroundSupportProcessor> CODEC = MapCodec.unit(() -> INSTANCE);

    private GroundSupportProcessor() {}

    @Override
    public @Nullable StructureTemplate.StructureBlockInfo processBlock(
        @NotNull LevelReader level,
        @NotNull BlockPos offset,
        @NotNull BlockPos pos,
        @NotNull StructureTemplate.StructureBlockInfo blockInfo,
        @NotNull StructureTemplate.StructureBlockInfo relativeBlockInfo,
        @NotNull StructurePlaceSettings settings
    ) {
        if (blockInfo.pos().getY() != 0 || relativeBlockInfo.state().isAir()) {
            return relativeBlockInfo;
        }

        // Tested as it will be placed: the template mirrors and turns the state only after the processors run, so a
        // wall-mounted block would otherwise be checked against the wrong side.
        var placed = relativeBlockInfo.state().mirror(settings.getMirror()).rotate(settings.getRotation());
        return placed.canSurvive(level, relativeBlockInfo.pos()) ? relativeBlockInfo : null;
    }

    @Override
    protected @NotNull StructureProcessorType<?> getType() {
        return HumanStructureTypes.GROUND_SUPPORT.get();
    }
}
