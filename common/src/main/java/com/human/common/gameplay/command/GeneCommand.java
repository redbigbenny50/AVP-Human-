package com.human.common.gameplay.command;

import com.human.common.gameplay.gene.Gene;
import com.human.common.gameplay.gene.GeneModifierKey;
import com.human.common.gameplay.gene.GeneRegistry;
import com.human.common.gameplay.gene.Genes;
import com.human.common.model.GeneCarrier;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * {@code /avp_human gene} (op level 2): applies genes to mobs by hand, for structures, testing and debugging.
 * {@code add <targets> <gene> [value]} sets an active gene (default: the gene's cap) and marks the target modified;
 * {@code remove}, {@code clear} and {@code list} do what they say. Only living things carry genes; others are skipped
 * and counted in the reply.
 */
public final class GeneCommand {

    private static final DynamicCommandExceptionType UNKNOWN_GENE = new DynamicCommandExceptionType(
        id -> Component.literal("Unknown gene: " + id)
    );

    private GeneCommand() {}

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal("gene")
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(
                Commands.literal("add")
                    .then(
                        Commands.argument("targets", EntityArgument.entities())
                            .then(
                                Commands.argument("gene", ResourceLocationArgument.id())
                                    .suggests(
                                        (context, builder) -> SharedSuggestionProvider.suggestResource(
                                            GeneRegistry.registeredIds(),
                                            builder
                                        )
                                    )
                                    .executes(context -> add(context, null))
                                    .then(
                                        Commands.argument("value", DoubleArgumentType.doubleArg())
                                            .executes(context -> add(context, DoubleArgumentType.getDouble(context, "value")))
                                    )
                            )
                    )
            )
            .then(
                Commands.literal("remove")
                    .then(
                        Commands.argument("targets", EntityArgument.entities())
                            .then(
                                Commands.argument("gene", ResourceLocationArgument.id())
                                    .suggests(
                                        (context, builder) -> SharedSuggestionProvider.suggestResource(
                                            GeneRegistry.registeredIds(),
                                            builder
                                        )
                                    )
                                    .executes(GeneCommand::remove)
                            )
                    )
            )
            .then(
                Commands.literal("clear")
                    .then(Commands.argument("targets", EntityArgument.entities()).executes(GeneCommand::clear))
            )
            .then(
                Commands.literal("list")
                    .then(Commands.argument("target", EntityArgument.entity()).executes(GeneCommand::list))
            );
    }

    private static Gene gene(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var id = ResourceLocationArgument.getId(context, "gene");
        var gene = GeneRegistry.getValueOrNull(id);

        if (gene == null) {
            throw UNKNOWN_GENE.create(id);
        }

        return gene;
    }

    /** The living, gene-carrying entities among the targets. */
    private static List<LivingEntity> carriers(Collection<? extends Entity> targets) {
        var carriers = new ArrayList<LivingEntity>();

        for (var target : targets) {
            if (target instanceof LivingEntity living && living instanceof GeneCarrier) {
                carriers.add(living);
            }
        }

        return carriers;
    }

    private static int add(CommandContext<CommandSourceStack> context, Double value) throws CommandSyntaxException {
        var gene = gene(context);
        var targets = EntityArgument.getEntities(context, "targets");
        var carriers = carriers(targets);
        var operation = Genes.operation(gene);
        var amount = value != null ? value : Genes.cap(gene);
        var key = new GeneModifierKey(gene.id(), operation);

        for (var carrier : carriers) {
            var container = ((GeneCarrier) carrier).getOrCreateGeneManager().getGeneContainer();
            // Set, not stack: clear this gene, then add the asked-for amount (clamped to the gene's range).
            container.getActiveGeneMap().remove(key);
            container.getActiveGeneMap().add(key, amount);
            container.setModified(true);
        }

        report(context, "Gave " + gene.id() + " (" + amount + ") to", carriers.size(), targets.size());
        return carriers.size();
    }

    private static int remove(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var gene = gene(context);
        var targets = EntityArgument.getEntities(context, "targets");
        var carriers = carriers(targets);

        for (var carrier : carriers) {
            var container = ((GeneCarrier) carrier).getOrCreateGeneManager().getGeneContainer();

            for (var operation : com.human.common.gameplay.gene.GeneOperationType.values()) {
                container.getActiveGeneMap().remove(new GeneModifierKey(gene.id(), operation));
            }
        }

        report(context, "Removed " + gene.id() + " from", carriers.size(), targets.size());
        return carriers.size();
    }

    private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var targets = EntityArgument.getEntities(context, "targets");
        var carriers = carriers(targets);

        for (var carrier : carriers) {
            var container = ((GeneCarrier) carrier).getOrCreateGeneManager().getGeneContainer();
            container.getActiveGeneMap().clear();
            container.getDormantGeneMap().clear();
        }

        report(context, "Cleared every gene from", carriers.size(), targets.size());
        return carriers.size();
    }

    private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var target = EntityArgument.getEntity(context, "target");

        if (!(target instanceof LivingEntity living) || !(living instanceof GeneCarrier carrier)) {
            context.getSource().sendFailure(Component.literal(target.getName().getString() + " carries no genes."));
            return 0;
        }

        var genes = carrier.getOrCreateGeneManager().getGeneContainer().getActiveGeneMap().getBackingMap();

        if (genes.isEmpty()) {
            context.getSource().sendSuccess(() -> Component.literal(living.getName().getString() + " has no active genes."), false);
            return 0;
        }

        context.getSource().sendSuccess(() -> Component.literal(living.getName().getString() + " - active genes:"), false);

        for (var entry : genes.entrySet()) {
            var line = "  " + entry.getKey().resourceLocation() + " = " + entry.getValue() + " (" + entry.getKey().operation() + ")";
            context.getSource().sendSuccess(() -> Component.literal(line), false);
        }

        return genes.size();
    }

    private static void report(CommandContext<CommandSourceStack> context, String what, int done, int targeted) {
        var skipped = targeted - done;
        var message = what + " " + done + (done == 1 ? " entity" : " entities") + (skipped > 0
            ? " (" + skipped + " carry no genes, skipped)"
            : "") + ".";

        if (done == 0) {
            context.getSource().sendFailure(Component.literal(message));
        } else {
            context.getSource().sendSuccess(() -> Component.literal(message), true);
        }
    }
}
