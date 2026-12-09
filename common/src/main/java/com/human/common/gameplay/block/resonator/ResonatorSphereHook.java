package com.human.common.gameplay.block.resonator;

import net.minecraft.core.BlockPos;

import java.util.function.BiConsumer;

/**
 * Lets the shared wiring tool show a resonator's sphere without naming the client-only renderer, which would crash
 * dedicated servers. Does nothing until the client sets it (HumanClient.initialize); never set on a server.
 */
public final class ResonatorSphereHook {

    private ResonatorSphereHook() {}

    public static volatile BiConsumer<BlockPos, Integer> show = (pos, radius) -> {};
}
