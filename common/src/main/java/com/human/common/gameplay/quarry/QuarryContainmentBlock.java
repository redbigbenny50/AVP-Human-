package com.human.common.gameplay.quarry;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.HalfTransparentBlock;
import org.jetbrains.annotations.NotNull;

/**
 * The quarry's containment field: a see-through energy block the drill leaves in place of a dug block that liquid
 * touches. Solid and not replaceable, so liquids can't flow into it, with no ticking. It drops nothing, breaks easily
 * by hand, and the quarry takes it down a few blocks a tick when the drill moves on (all of it if the terminal breaks).
 */
public class QuarryContainmentBlock extends HalfTransparentBlock {

    public static final MapCodec<QuarryContainmentBlock> CODEC = simpleCodec(QuarryContainmentBlock::new);

    public QuarryContainmentBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends HalfTransparentBlock> codec() {
        return CODEC;
    }
}
