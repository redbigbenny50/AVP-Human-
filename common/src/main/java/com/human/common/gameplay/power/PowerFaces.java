package com.human.common.gameplay.power;

import net.minecraft.core.Direction;

/**
 * Which faces of a power block can carry power right now. Separate from {@code PowerNodeBlockEntity} so blocks that
 * cannot extend it (the Create converters must extend Create's classes) can still say which faces take a cable;
 * otherwise any other {@link PowerNode} counts as connectable on every face. Asked by
 * {@code PowerGridExploreUtil.portsOpen} and {@code CableBlock.canConnectTo}.
 */
public interface PowerFaces {

    /** True when power can cross this face now: the face carries power at all and nothing has shut it. */
    boolean isFaceConnectable(Direction direction);
}
