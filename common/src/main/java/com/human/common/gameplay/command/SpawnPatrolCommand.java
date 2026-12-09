package com.human.common.gameplay.command;

import com.human.common.gameplay.level.patrol.PatrolSpawner;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class SpawnPatrolCommand {

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        // The permission check lives here so both places this is attached (/patrol and /avp_human patrol) are
        // covered. Level 2 = operators, or singleplayer with cheats on, as vanilla /summon.
        return Commands.literal("patrol")
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(
                Commands.literal("spawn")
                    .then(
                        Commands.literal("ape")
                            .executes(context -> spawnPatrol(context, "ape", patrol("wy_ape")))
                    )
                    .then(
                        Commands.literal("marine")
                            .executes(context -> spawnPatrol(context, "marine", patrol("marine")))
                    )
                    .then(
                        Commands.literal("tactical")
                            .executes(context -> spawnPatrol(context, "tactical", patrol("tactical_marine")))
                    )
                    .then(
                        Commands.literal("wyc")
                            .executes(context -> spawnPatrol(context, "wyc", patrol("wy_commando")))
                    )
                    .then(
                        Commands.literal("wye")
                            .executes(context -> spawnPatrol(context, "wye", patrol("wy_elite")))
                    )
                    .then(
                        Commands.literal("wysoc")
                            .executes(context -> spawnPatrol(context, "wysoc", patrol("wy_spec_ops_commando")))
                    )
                    .then(
                        Commands.literal("wysoe")
                            .executes(context -> spawnPatrol(context, "wysoe", patrol("wy_spec_ops_elite")))
                    )
            );
    }

    /** The patrol's spawner from the one patrol list (SoldierPatrols). */
    private static PatrolSpawner patrol(String id) {
        return java.util.Objects.requireNonNull(com.human.common.gameplay.level.patrol.SoldierPatrols.byId(id), id).spawner();
    }

    private static int spawnPatrol(
        CommandContext<CommandSourceStack> context,
        String patrolName,
        PatrolSpawner patrolSpawner
    ) throws CommandSyntaxException {
        var player = context.getSource().getPlayerOrException();
        patrolSpawner.forceSpawnFor(player);
        context.getSource().sendSuccess(() -> Component.literal("Spawned " + patrolName + " patrol."), true);
        return 1;
    }
}
