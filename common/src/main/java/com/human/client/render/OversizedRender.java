package com.human.client.render;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * A block-entity renderer whose model reaches past its own block.
 * <p>
 * NeoForge frustum-checks global block entities again with {@code getRenderBoundingBox}, which defaults to one block,
 * so large models blinked out when that block left the screen. That method can't be overridden from :common, so
 * renderers report their size here and a NeoForge-only mixin on {@code ClientHooks} uses it.
 */
public interface OversizedRender<T extends BlockEntity> {

    /** Everything this renderer can draw for {@code blockEntity}, in world coordinates. */
    AABB renderBox(T blockEntity);
}
