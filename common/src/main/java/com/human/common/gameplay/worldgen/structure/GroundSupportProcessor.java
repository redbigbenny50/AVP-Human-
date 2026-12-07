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
 * Dec 7 - LEAVES OUT A BOTTOM-LAYER BLOCK THAT HAS NOTHING TO STAND ON.
 * <p>
 * [stated] the cryo mobile lab "should spawn ontop of the land so the metal stairs are its feet and the lanterns rest
 * on whatever block is under it. if there is no block the lantern should pop."
 * </p>
 * <p>
 * A jigsaw piece is placed with its shapes taken as known, so the game never asks a placed block whether it can stay: a
 * lantern over a dip in the ground would hang in the air for ever. This asks for it. Only the file's lowest layer is
 * checked, because that is the only layer whose support is the world itself; anything higher stands on the structure's
 * own blocks, which are not in the world yet when this runs. A block that cannot stay is simply not placed.
 * </p>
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

        return relativeBlockInfo.state().canSurvive(level, relativeBlockInfo.pos()) ? relativeBlockInfo : null;
    }

    @Override
    protected @NotNull StructureProcessorType<?> getType() {
        return HumanStructureTypes.GROUND_SUPPORT.get();
    }
}
