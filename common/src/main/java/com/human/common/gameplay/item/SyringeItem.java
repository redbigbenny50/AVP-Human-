package com.human.common.gameplay.item;

import com.human.common.gameplay.component.SyringeContents;
import com.human.common.gameplay.component.SyringeMode;
import com.human.common.gameplay.gene.GeneBonusDataEntry;
import com.human.common.gameplay.gene.GeneOperationType;
import com.human.common.gameplay.gene.Genes;
import com.human.common.model.GeneCarrier;
import com.human.common.registry.GeneBonusDataRegistry;
import com.human.common.registry.init.HumanDataComponents;
import com.human.common.util.GeneDataUtil;
import com.human.common.util.GeneSamplePrick;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SyringeItem extends Item {

    private static final SyringeMode DEFAULT_SYRINGE_MODE = SyringeMode.EXTRACT;

    public SyringeItem() {
        super(
            new Item.Properties().stacksTo(1)
                .component(HumanDataComponents.SYRINGE_MODE.get(), DEFAULT_SYRINGE_MODE)
                .durability(20)
        );
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(
        @NotNull Level level,
        @NotNull Player player,
        @NotNull InteractionHand hand
    ) {
        var stack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                cycleSyringeMode(stack, player);
            }

            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        } else {
            if (!level.isClientSide) {
                var mode = stack.getOrDefault(HumanDataComponents.SYRINGE_MODE.get(), DEFAULT_SYRINGE_MODE);

                // EMPTY mode clears the contents.
                if (mode == SyringeMode.EMPTY) {
                    emptySyringe(stack);
                    // TODO: Use proper translatable here.
                    player.displayClientMessage(Component.literal("Syringe has been emptied."), true);
                }

                // A player injects themselves with a filled syringe in INJECT mode used in the air: a temporary 3-day
                // infusion (see PlayerGeneInfusion), with no integrity cost. An empty cleansed syringe used the same
                // way just
                // ends the infusion.
                if (
                    mode == SyringeMode.INJECT
                        && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                        && com.human.common.gameplay.gene.infusion.PlayerGeneInfusion.injectSelf(serverPlayer, stack)
                ) {
                    emptySyringe(stack);
                    stack.hurtAndBreak(1, player, player.getEquipmentSlotForItem(stack));
                    player.setItemInHand(hand, stack);
                    return InteractionResultHolder.consume(stack);
                }
            }

            return super.use(level, player, hand);
        }
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        var player = context.getPlayer();

        if (player == null) {
            return super.useOn(context);
        }

        if (player.isShiftKeyDown()) {
            if (!context.getLevel().isClientSide()) {
                cycleSyringeMode(context.getItemInHand(), context.getPlayer());
            }

            return InteractionResult.SUCCESS;
        } else {
            if (!context.getLevel().isClientSide()) {
                var stack = context.getItemInHand();
                var mode = stack.getOrDefault(HumanDataComponents.SYRINGE_MODE.get(), DEFAULT_SYRINGE_MODE);

                if (mode == SyringeMode.EMPTY) {
                    emptySyringe(stack);
                    // TODO: Use proper translatable here.
                    player.displayClientMessage(Component.literal("Syringe has been emptied."), true);
                }
            }

            return super.useOn(context);
        }
    }

    /** Empties the syringe and forgets its donor; back to EXTRACT. Also used by the gene reader's CLEAR SAMPLE. */
    public static void emptySyringe(ItemStack stack) {
        forgetSample(stack);
        stack.set(HumanDataComponents.SYRINGE_CONTENTS.get(), SyringeContents.EMPTY);
        stack.set(HumanDataComponents.SYRINGE_MODE.get(), SyringeMode.EXTRACT);
        net.minecraft.world.item.component.CustomData.update(
            net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            stack,
            tag -> {
                tag.remove(DONOR_KEY);
                // A cleanse is used up with the syringe's contents.
                tag.remove(com.human.common.gameplay.gene.geneticist.GeneCleanser.KEY);
            }
        );
    }

    /** Where the syringe remembers which creature it was drawn from (entity type id), for the gene reader. */
    public static final String DONOR_KEY = "avp_human_syringe_donor";

    // Analyzed: only the Gene Analyzer decodes a syringe; until then its genes are hidden everywhere. A spliced
    // syringe counts as analyzed.

    private static final String ANALYZED = "avp_human_analyzed";

    public static boolean isAnalyzed(ItemStack stack) {
        if (com.human.common.gameplay.gene.machine.GeneSplicing.SPLICED.equals(donorOf(stack))) {
            return true;
        }
        var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(ANALYZED);
    }

    public static void markAnalyzed(ItemStack stack) {
        net.minecraft.world.item.component.CustomData.update(
            net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            stack,
            tag -> tag.putBoolean(ANALYZED, true)
        );
    }

    /**
     * The name the gene reader gave this sample (SAMPLE-COW-3), also how the reader's history recognises it. Null until
     * read.
     */
    private static final String SAMPLE_ID = "avp_human_sample_id";

    public static @org.jetbrains.annotations.Nullable String sampleIdOf(ItemStack stack) {
        var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        var tag = data.copyTag();
        return tag.contains(SAMPLE_ID) ? tag.getString(SAMPLE_ID) : null;
    }

    public static void setSampleId(ItemStack stack, String id) {
        net.minecraft.world.item.component.CustomData.update(
            net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            stack,
            tag -> tag.putString(SAMPLE_ID, id)
        );
    }

    /**
     * A new sample (or none): drops the ANALYZED stamp and reader name, and the item name only while it is still the
     * reader's auto-name.
     */
    private static void forgetSample(ItemStack stack) {
        var id = sampleIdOf(stack);
        var name = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
        if (id != null && name != null && name.getString().equals(id)) {
            stack.remove(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
        }
        net.minecraft.world.item.component.CustomData.update(
            net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            stack,
            tag -> {
                tag.remove(ANALYZED);
                tag.remove(SAMPLE_ID);
            }
        );
    }

    /** The entity type id the sample in this syringe came from, or null. */
    public static @org.jetbrains.annotations.Nullable String donorOf(ItemStack stack) {
        var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        var tag = data.copyTag();
        return tag.contains(DONOR_KEY) ? tag.getString(DONOR_KEY) : null;
    }

    public static final double INTEGRITY_COST_PER_INJECTION = -0.10;

    public static final double INTEGRITY_COST_PER_EXTRA_GENE = -0.05;

    /** Integrity change one injection of this syringe causes (negative). */
    public static double injectionIntegrityCost(SyringeContents contents) {
        var genes = (int) contents.geneBonusDataEntries().stream().map(GeneBonusDataEntry::id).distinct().count();
        return INTEGRITY_COST_PER_INJECTION + INTEGRITY_COST_PER_EXTRA_GENE * Math.max(0, genes - 1);
    }

    private static boolean hasSample(SyringeContents contents) {
        return !contents.equals(SyringeContents.EMPTY) && !contents.geneBonusDataEntries().isEmpty();
    }

    private void cycleSyringeMode(ItemStack stack, Player player) {
        var current = stack.getOrDefault(HumanDataComponents.SYRINGE_MODE.get(), DEFAULT_SYRINGE_MODE);
        var next = nextMode(current);
        stack.set(HumanDataComponents.SYRINGE_MODE.get(), next);

        player.displayClientMessage(
            // TODO: Use proper translatable here.
            Component.literal("Switched mode to ")
                .append(
                    Component.literal(next.toString())
                        .withStyle(ChatFormatting.YELLOW)
                ),
            true
        );
    }

    private SyringeMode nextMode(SyringeMode current) {
        var values = SyringeMode.values();
        var nextOrdinal = (current.ordinal() + 1) % values.length;
        return values[nextOrdinal];
    }

    public static void interact(
        @NotNull ItemStack stack,
        @NotNull Player player,
        @NotNull LivingEntity interactionTarget,
        @NotNull InteractionHand usedHand
    ) {
        var syringeContents = stack.getOrDefault(HumanDataComponents.SYRINGE_CONTENTS.get(), SyringeContents.EMPTY);
        var syringeMode = stack.getOrDefault(HumanDataComponents.SYRINGE_MODE.get(), DEFAULT_SYRINGE_MODE);

        switch (syringeMode) {
            case EMPTY -> {
                emptySyringe(stack);
                // Put the stack back in the hand to sync it.
                player.setItemInHand(usedHand, stack);
            }
            case EXTRACT -> extract(stack, player, usedHand, interactionTarget, false);
            case INJECT -> {
                // An empty syringe injects nothing, except a cleansed one, which is a pure cleansing shot.
                var cleanseBonus = com.human.common.gameplay.gene.geneticist.GeneCleanser.bonusOf(stack);
                if (!hasSample(syringeContents) && cleanseBonus <= 0.0) {
                    // TODO: Use proper translatable here.
                    player.displayClientMessage(Component.literal("Syringe is empty, extract a sample first."), true);
                    return;
                }

                // Injection keeps its old rule: only creatures with species gene data take genes.
                if (!GeneBonusDataRegistry.has(interactionTarget.getType())) {
                    // TODO: Use proper translatable here.
                    player.displayClientMessage(Component.literal("This creature cannot take genes."), true);
                    return;
                }

                var geneCarrier = (GeneCarrier) interactionTarget;
                var targetContainer = geneCarrier.getOrCreateGeneManager().getGeneContainer();

                // Injected genes sleep in the mob and wake in its offspring (each still capped). An injected mutation
                // instead
                // locks in as ENGINEERED at once, replacing any engineered gene in that category.
                var sleeping = new java.util.ArrayList<GeneBonusDataEntry>();
                for (var entry : syringeContents.geneBonusDataEntries()) {
                    var gene = com.human.common.gameplay.gene.GeneRegistry.getValueOrNull(entry.id());
                    if (gene != null && com.human.common.gameplay.gene.AdvancedGenes.definition(gene) != null) {
                        targetContainer.lockEngineered(gene);
                    } else if (gene != null && Genes.category(gene) == Genes.Category.HARVEST) {
                        // Harvest genes work on the injected mob straight away instead of sleeping.
                        targetContainer.getActiveGeneMap().add(entry.id(), entry.operation(), entry.value());
                    } else {
                        sleeping.add(entry);
                    }
                }
                targetContainer.getDormantGeneMap().putAll(GeneDataUtil.toMap(sleeping));

                // Integrity costs -0.10 per injection plus -0.05 per extra gene, on the injected mob itself. A cleansed
                // syringe adds its bonus on top, never past full integrity.
                var integrityMap = targetContainer.getActiveGeneMap();
                var currentIntegrity = integrityMap.getValue(Genes.GENETIC_INTEGRITY, GeneOperationType.ADDITIVE);
                var newIntegrity = com.human.common.gameplay.gene.geneticist.GeneCleanser.applyTo(
                    currentIntegrity,
                    injectionIntegrityCost(syringeContents),
                    cleanseBonus
                );
                integrityMap.add(Genes.GENETIC_INTEGRITY.id(), GeneOperationType.ADDITIVE, newIntegrity - currentIntegrity);

                // The first injection makes the line MODIFIED; degradation is tracked from here on.
                targetContainer.setModified(true);

                emptySyringe(stack);
                stack.hurtAndBreak(1, player, player.getEquipmentSlotForItem(stack));
                // Put the stack back in the hand to sync it.
                player.setItemInHand(usedHand, stack);
                // Hurt flash + sound only - no damage, not counted as a hurt (see GeneSamplePrick).
                GeneSamplePrick.prick(interactionTarget);
                // TODO: Use proper translatable here.
                player.displayClientMessage(
                    Component.literal(hasSample(syringeContents) ? "Injected target with genes." : "Injected a cleansing shot."),
                    true
                );
            }
        }
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack itemStack,
        @NotNull TooltipContext tooltipContext,
        @NotNull List<Component> list,
        @NotNull TooltipFlag tooltipFlag
    ) {
        super.appendHoverText(itemStack, tooltipContext, list, tooltipFlag);
        // TODO: Use translatable here.
        list.add(Component.literal("Shift + Right Click to change mode.").withStyle(ChatFormatting.GRAY));
        list.add(CommonComponents.EMPTY);

        var mode = itemStack.getOrDefault(HumanDataComponents.SYRINGE_MODE.get(), DEFAULT_SYRINGE_MODE);

        list.add(
            Component.literal("Current Mode: ")
                .append(
                    Component.literal(mode.toString())
                        .withStyle(ChatFormatting.YELLOW)
                )
        );

        if (com.human.common.gameplay.gene.geneticist.GeneCleanser.isCleansed(itemStack)) {
            list.add(
                Component.translatable(
                    "item.avp_human.syringe.cleansed",
                    Math.round(com.human.common.gameplay.gene.geneticist.GeneCleanser.bonusOf(itemStack) * 100)
                ).withStyle(ChatFormatting.GREEN)
            );
        }

        var syringeContents = itemStack.getOrDefault(HumanDataComponents.SYRINGE_CONTENTS.get(), SyringeContents.EMPTY);

        if (syringeContents.equals(SyringeContents.EMPTY) || syringeContents.geneBonusDataEntries().isEmpty()) {
            return;
        }

        list.add(CommonComponents.EMPTY);
        var donor = donorOf(itemStack);
        // One line per gene. Named (with strength) only once analyzed AND this player knows the gene or has profiled
        // the donor; otherwise ???.
        var analyzed = isAnalyzed(itemStack);
        var profiled = analyzed && com.human.common.gameplay.gene.discovery.ClientGeneDiscoveries.hasProfile(donor);
        list.add(Component.literal(analyzed ? "Genes:" : "Unanalyzed sample:").withStyle(ChatFormatting.YELLOW));
        var hidden = false;
        for (var entry : syringeContents.geneBonusDataEntries()) {
            var named = analyzed && (profiled || com.human.common.gameplay.gene.discovery.ClientGeneDiscoveries.knowsGene(entry.id()));
            hidden |= !named;
            list.add(GeneTooltips.line(entry.id(), entry.operation(), entry.value(), named));
        }
        if (donor != null) {
            list.add(GeneTooltips.donor(donor));
        }
        if (!analyzed) {
            list.add(Component.literal("Analyze it in a Gene Analyzer to decode it").withStyle(ChatFormatting.DARK_GRAY));
        } else if (hidden) {
            list.add(Component.literal("Profile the donor with a gene reader to name them").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /**
     * Draws a sample from {@code interactionTarget} into the syringe in {@code usedHand}: the one EXTRACT rule for live
     * mobs and cryotank specimens (one sample per syringe, the donor's recovery time, genes, loot genes, mutations,
     * defects, discovery count, donor id). A frozen specimen gets no hurt flash or sound.
     *
     * @return true if a sample was drawn (so a frozen specimen's new recovery time must be stored in its tank)
     */
    public static boolean extract(
        ItemStack stack,
        Player player,
        InteractionHand usedHand,
        LivingEntity interactionTarget,
        boolean frozen
    ) {
        var syringeContents = stack.getOrDefault(HumanDataComponents.SYRINGE_CONTENTS.get(), SyringeContents.EMPTY);

        // A syringe holds one sample: extracting into a full one is refused.
        if (hasSample(syringeContents)) {
            // TODO: Use proper translatable here.
            player.displayClientMessage(Component.literal("Syringe already contains a sample, please empty first."), true);
            return false;
        }

        var geneBonusMapData = GeneBonusDataRegistry.getOrDefault(interactionTarget.getType());

        // The donor rests after a draw.
        var donorGeneManager = ((GeneCarrier) interactionTarget).getOrCreateGeneManager();
        var cooldown = donorGeneManager.getSampleCooldownRemaining();

        if (cooldown > 0) {
            // TODO: Use proper translatable here.
            player.displayClientMessage(
                Component.literal("Donor needs time to recover (" + ((cooldown + 19) / 20) + "s)."),
                true
            );
            return false;
        }

        // A draw extracts 100% of the donor's species value per gene: one draw is one dose (8 from a Prime donor reach
        // the cap). Genetic integrity is never drawn.
        var geneBonusDataEntries = new java.util.ArrayList<GeneBonusDataEntry>();
        geneBonusMapData.forEach((key, value) -> {
            if (key.resourceLocation().equals(Genes.GENETIC_INTEGRITY.id()) || value == 0.0) {
                return;
            }
            geneBonusDataEntries.add(new GeneBonusDataEntry(key.resourceLocation(), key.operation(), value));
        });

        // Loot genes: one per item the donor's loot table can drop, one dose (+10%) each per draw.
        if (
            interactionTarget.level() instanceof net.minecraft.server.level.ServerLevel serverLevel
                && com.human.common.gameplay.gene.LootGenes.canDonate(interactionTarget)
        ) {
            for (var item : com.human.common.gameplay.gene.LootGenes.scan(serverLevel, interactionTarget, player)) {
                geneBonusDataEntries.add(
                    new GeneBonusDataEntry(
                        com.human.common.gameplay.gene.LootGenes.geneFor(item).id(),
                        GeneOperationType.ADDITIVE,
                        com.human.common.gameplay.gene.LootGenes.DOSE
                    )
                );
            }
        }

        // Harvest products travel with the gene: a donor that can be brushed, sheared, milked or bowl-fed gives the
        // action gene and a product gene for what comes out, from its gene data or a harvest_products file. Undead,
        // constructs, spirits and bosses donate nothing.
        if (com.human.common.gameplay.gene.LootGenes.canDonate(interactionTarget)) {
            for (var tool : com.human.common.gameplay.harvest.HarvestGenes.Tool.values()) {
                if (com.human.common.gameplay.harvest.HarvestProductGenes.name(tool) == null) {
                    continue;
                }
                var product = com.human.common.gameplay.harvest.HarvestProducts.productFor(interactionTarget.getType(), tool);
                var item = product == null ? null : product.resolve();
                if (item == null) {
                    continue;
                }
                var speciesDose = geneBonusMapData.getOrDefault(
                    new com.human.common.gameplay.gene.GeneModifierKey(tool.gene.id(), GeneOperationType.ADDITIVE),
                    0.0
                );
                var listed = com.human.common.gameplay.harvest.HarvestProducts.listedInFile(interactionTarget.getType(), tool);
                if (speciesDose <= 0.0 && !listed) {
                    continue;
                }
                var dose = speciesDose > 0.0 ? speciesDose : HARVEST_PRODUCT_DOSE;
                if (speciesDose <= 0.0) {
                    geneBonusDataEntries.add(new GeneBonusDataEntry(tool.gene.id(), GeneOperationType.ADDITIVE, dose));
                }
                geneBonusDataEntries.add(
                    new GeneBonusDataEntry(
                        com.human.common.gameplay.harvest.HarvestProductGenes.geneFor(tool, item).id(),
                        GeneOperationType.ADDITIVE,
                        dose
                    )
                );
            }
        }

        // A draw also takes the donor's active mutations (each as its own gene, so the Separator can tube it) and its
        // defects (so the Separator can filter them out).
        var donorState = donorGeneManager.getAdvancedState();
        var donorContainer = donorGeneManager.getGeneContainer();
        for (var definition : com.human.common.gameplay.gene.AdvancedGenes.definitions()) {
            if (donorState.isActive(definition.gene())) {
                geneBonusDataEntries.add(new GeneBonusDataEntry(definition.gene().id(), GeneOperationType.ADDITIVE, 1.0));
            }
        }
        for (var defect : com.human.common.gameplay.gene.GeneDefects.all()) {
            if (com.human.common.gameplay.gene.GeneDefects.carries(donorContainer, defect)) {
                geneBonusDataEntries.add(
                    new GeneBonusDataEntry(
                        defect.id(),
                        GeneOperationType.ADDITIVE,
                        donorContainer.getActiveGeneMap().getValue(defect)
                    )
                );
            }
        }

        if (geneBonusDataEntries.isEmpty()) {
            // TODO: Use proper translatable here.
            player.displayClientMessage(Component.literal("This creature has no genetic data to extract."), true);
            return false;
        }

        donorGeneManager.startSampleCooldown();
        // Drawing only counts the draw; the sample must be analyzed to learn what is in it.
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            com.human.common.gameplay.gene.discovery.GeneDiscoveries.countDraw(serverPlayer, interactionTarget.getType());
        }
        // A fresh draw is a new, unanalyzed, unnamed sample.
        forgetSample(stack);
        net.minecraft.world.item.component.CustomData.update(
            net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            stack,
            tag -> tag.putString(
                DONOR_KEY,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(interactionTarget.getType()).toString()
            )
        );
        stack.set(HumanDataComponents.SYRINGE_CONTENTS.get(), new SyringeContents(geneBonusDataEntries));
        // A filled syringe is ready to inject.
        stack.set(HumanDataComponents.SYRINGE_MODE.get(), SyringeMode.INJECT);
        stack.hurtAndBreak(1, player, player.getEquipmentSlotForItem(stack));
        // Put the stack back in the hand to sync it.
        player.setItemInHand(usedHand, stack);
        // Hurt flash + sound only - no damage, not counted as a hurt (see GeneSamplePrick). A frozen specimen
        // feels nothing and makes no sound.
        if (!frozen) {
            GeneSamplePrick.prick(interactionTarget);
        }
        // TODO: Use proper translatable here.
        player.displayClientMessage(
            Component.literal(frozen ? "Extracted genes from the frozen specimen." : "Extracted genes from target."),
            true
        );
        return true;
    }

    /** One draw's dose of a harvest gene from a donor with no gene data for it - the same dose a cow gives. */
    public static final double HARVEST_PRODUCT_DOSE = 0.125;

    /** Whether a syringe is set to draw (its mode is EXTRACT, which a fresh syringe is). */
    public static boolean isExtracting(ItemStack stack) {
        return stack.getOrDefault(HumanDataComponents.SYRINGE_MODE.get(), DEFAULT_SYRINGE_MODE) == SyringeMode.EXTRACT;
    }
}
