package com.human.common.gameplay.block.cryo;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block a cryoconduit may attach to, other than another conduit: the cryotube controller (left, right and bottom
 * ports) and the cryotanks (top and bottom). Flow is one way, controller to tanks, so ports have no in/out setting and
 * flanges no colour.
 */
public interface CryoConduitEndpoint {

    /**
     * @param state this block's state
     * @param face  the face of THIS block the conduit is touching
     * @return whether a conduit seats a flange on that face
     */
    boolean acceptsCryoConduit(BlockState state, Direction face);
}
