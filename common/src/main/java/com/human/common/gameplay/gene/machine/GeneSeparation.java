package com.human.common.gameplay.gene.machine;

import com.human.common.gameplay.component.SyringeContents;
import com.human.common.gameplay.gene.GeneBonusDataEntry;
import com.human.common.gameplay.gene.Genes;
import com.human.common.gameplay.gene.tube.GeneTubeItem;
import com.human.common.gameplay.item.SyringeItem;
import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * The Gene Separator's work, kept apart from the block so the preview and the run agree. One tube per gene with
 * everything the syringe had of it; mutations and defects get their own tubes. With fewer empty tubes or slots
 * than genes it separates the first ones and leaves the rest in the syringe. 8 seconds plus 1 per gene; costs no
 * integrity.
 */
public final class GeneSeparation {

    public static final int BASE_TICKS = 8 * 20;

    public static final int TICKS_PER_GENE = 20;

    private GeneSeparation() {}

    /** The tubes a syringe would make, one per gene (Genetic Integrity is skipped). */
    public static List<ItemStack> tubesFor(ItemStack syringe) {
        var contents = syringe.get(HumanDataComponents.SYRINGE_CONTENTS.get());
        if (contents == null) {
            return List.of();
        }
        var donor = SyringeItem.donorOf(syringe);
        var tubes = new ArrayList<ItemStack>();
        for (var entry : merged(contents)) {
            tubes.add(GeneTubeItem.create(entry.id(), entry.operation(), entry.value(), donor, 1));
        }
        return tubes;
    }

    /** One entry per gene (an old sample could carry the same gene twice; they add together). */
    private static List<GeneBonusDataEntry> merged(SyringeContents contents) {
        var byGene = new LinkedHashMap<String, GeneBonusDataEntry>();
        for (var entry : contents.geneBonusDataEntries()) {
            if (entry.id().equals(Genes.GENETIC_INTEGRITY.id()) || entry.value() == 0.0) {
                continue;
            }
            var key = entry.id() + "|" + entry.operation();
            var previous = byGene.get(key);
            byGene.put(
                key,
                previous == null ? entry : new GeneBonusDataEntry(entry.id(), entry.operation(), previous.value() + entry.value())
            );
        }
        return new ArrayList<>(byGene.values());
    }

    public static int tubesNeeded(ItemStack syringe) {
        return tubesFor(syringe).size();
    }

    /** {@return the first {@code limit} tubes a syringe would make} The rest stay in the syringe. */
    public static List<ItemStack> tubesFor(ItemStack syringe, int limit) {
        var tubes = tubesFor(syringe);
        return tubes.size() <= limit ? tubes : new ArrayList<>(tubes.subList(0, Math.max(0, limit)));
    }

    /** {@return how many genes one run separates} As many as there are tubes and output slots for. */
    public static int batch(int genes, int emptyTubes, int freeSlots) {
        return Math.max(0, Math.min(genes, Math.min(emptyTubes, freeSlots)));
    }

    /**
     * After a run: removes the first {@code separated} genes from the syringe (every entry of each) and keeps the
     * rest with the donor. Empties the syringe when no gene is left.
     */
    public static void removeSeparated(ItemStack syringe, int separated) {
        var contents = syringe.get(HumanDataComponents.SYRINGE_CONTENTS.get());

        if (contents == null) {
            return;
        }

        var gone = new java.util.HashSet<String>();
        var merged = merged(contents);

        for (var i = 0; i < Math.min(separated, merged.size()); i++) {
            gone.add(merged.get(i).id() + "|" + merged.get(i).operation());
        }

        if (gone.size() >= merged.size()) {
            emptySyringe(syringe);
            return;
        }

        var kept = new ArrayList<GeneBonusDataEntry>();

        for (var entry : contents.geneBonusDataEntries()) {
            if (!gone.contains(entry.id() + "|" + entry.operation())) {
                kept.add(entry);
            }
        }

        syringe.set(HumanDataComponents.SYRINGE_CONTENTS.get(), new SyringeContents(List.copyOf(kept)));
    }

    public static int runTicks(int genes) {
        return BASE_TICKS + TICKS_PER_GENE * Math.max(0, genes);
    }

    /** Empties the syringe after a run (same as the reader's CLEAR SAMPLE). */
    public static void emptySyringe(ItemStack syringe) {
        SyringeItem.emptySyringe(syringe);
    }
}
