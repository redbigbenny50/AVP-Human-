package com.human.client.render.block;

import com.human.common.gameplay.head.HumanHeadBlock;
import com.human.common.gameplay.head.HumanHeadBlockEntity;
import com.human.common.gameplay.head.HumanWallHeadBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.SkullModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 29 - draws a placed human head with vanilla's player head model and vanilla's own skull placement
 * ({@link SkullBlockRenderer#renderSkull}), so it sits on the floor and the wall exactly where a player head does.
 */
public class HumanHeadRenderer implements BlockEntityRenderer<HumanHeadBlockEntity> {

    private final SkullModel model;

    public HumanHeadRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new SkullModel(context.bakeLayer(ModelLayers.PLAYER_HEAD));
    }

    @Override
    public void render(
        @NotNull HumanHeadBlockEntity head,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffer,
        int packedLight,
        int packedOverlay
    ) {
        var state = head.getBlockState();
        // As vanilla's SkullBlockRenderer: a wall head faces away from its wall; a floor head turns by its 16 steps.
        var facing = state.getBlock() instanceof HumanWallHeadBlock ? state.getValue(HumanWallHeadBlock.FACING) : null;
        var segment = facing != null
            ? RotationSegment.convertToSegment(facing.getOpposite())
            : state.hasProperty(HumanHeadBlock.ROTATION) ? state.getValue(HumanHeadBlock.ROTATION) : 0;
        SkullBlockRenderer.renderSkull(
            facing,
            RotationSegment.convertToDegrees(segment),
            0.0F,
            poseStack,
            buffer,
            packedLight,
            model,
            HumanHeadTextures.renderType(head.look())
        );
    }
}
