package com.human.common.gameplay.quarry;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.TransparentBlock;
import org.jetbrains.annotations.NotNull;

/**
 * A quarry frame block: a cube with a see-through wire texture (border and corner-to-corner X). Glass-like, so faces
 * between frame blocks are not drawn and a run reads as one lattice. The cutout layer is registered in
 * {@code HumanQuarryClient}.
 */
public class QuarryFrameBlock extends TransparentBlock {

    public static final MapCodec<QuarryFrameBlock> CODEC = simpleCodec(QuarryFrameBlock::new);

    public QuarryFrameBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends TransparentBlock> codec() {
        return CODEC;
    }
}
