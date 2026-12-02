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
 * The Gene Separator's work, kept apart from the block so it is the same everywhere (screen preview, the run itself, a
 * future automation path). [stated] Oct 28 rulings:
 * <ul>
 * <li>one tube per gene, holding everything the syringe had of that gene (a syringe is one draw, so one dose);</li>
 * <li>a draw's mutations and defects come out as tubes of their own (that is how defects get filtered out);</li>
 * <li>it needs one empty tube per gene - Dec 2: with fewer tubes (or output slots) than genes it separates the first
 * genes it has room for and leaves the rest in the syringe for the next run ([stated] "it would take the first 8 and
 * leave whatevers left in the syring");</li>
 * <li>8 seconds plus 1 second per gene;</li>
 * <li>separating costs no integrity, and the syringe comes back empty.</li>
 * </ul>
 */
public final class GeneSeparation {

    public static final int BASE_TICKS = 8 * 20;

    public static final int TICKS_PER_GENE = 20;

    private GeneSeparation() {}

    /**
     * The tubes a syringe would make, one per gene (Genetic Integrity is never in a sample, and is skipped if it is).
     */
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

    /** Dec 2 - {@return the first {@code limit} tubes a syringe would make} The rest stay in the syringe. */
    public static List<ItemStack> tubesFor(ItemStack syringe, int limit) {
        var tubes = tubesFor(syringe);
        return tubes.size() <= limit ? tubes : new ArrayList<>(tubes.subList(0, Math.max(0, limit)));
    }

    /** Dec 2 - {@return how many genes one run separates} As many as there are tubes and output slots for. */
    public static int batch(int genes, int emptyTubes, int freeSlots) {
        return Math.max(0, Math.min(genes, Math.min(emptyTubes, freeSlots)));
    }

    /**
     * Dec 2 - after a run: takes the first {@code separated} genes out of the syringe (every entry of each, if an old
     * sample listed one twice) and keeps the rest, with the donor. When no gene is left the syringe is emptied as
     * before.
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
