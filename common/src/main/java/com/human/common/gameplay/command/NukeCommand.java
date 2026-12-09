package com.human.common.gameplay.command;

import com.blib.api.common.server.v1.ServerScheduler;
import com.human.util.NuclearExplosionUtil;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import java.time.Duration;

/**
 * {@code /nuke}: detonates a warhead at the caller's feet. Delegates to
 * {@link NuclearExplosionUtil#createNuclearExplosion} so the command and a placed warhead are the same detonation; a
 * separate copy here had drifted and skipped fallout, conversions and the mushroom cloud.
 */
public class NukeCommand {

    private static final String COMMAND_NAME = "nuke";

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal(COMMAND_NAME)
            .executes(context -> {
                var level = context.getSource().getLevel();
                var center = context.getSource().getPosition();

                // One-second delay gives the caller a moment to get clear, matching the primed warhead's fuse hand-off.
                ServerScheduler.schedule(
                    () -> NuclearExplosionUtil.createNuclearExplosion(
                        level,
                        center,
                        NuclearExplosionUtil.RADIUS,
                        NuclearExplosionUtil.MAX_KNOCKBACK
                    ).explode(),
                    Duration.ofSeconds(1)
                );

                return 1;
            });
    }
}
