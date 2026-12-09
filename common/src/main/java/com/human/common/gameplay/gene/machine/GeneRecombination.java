package com.human.common.gameplay.gene.machine;

import com.human.common.gameplay.gene.GeneRegistry;
import com.human.common.gameplay.gene.Genes;
import com.human.common.gameplay.gene.tube.GeneTubeItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The Gene Recombinator's work: the sample gains one dose of the stronger vial's strength, never past the gene's cap,
 * and the vials come back as empty tubes. Only base and loot/harvest genes recombine, the vials must match the sample's
 * gene, and a run takes 10 seconds.
 */
public final class GeneRecombination {

    public static final int RUN_TICKS = 10 * 20;

    public static final int EMPTIES_BACK = 2;

    public enum Refusal {

        MISSING("LOAD A SAMPLE AND TWO VIALS"),
        WRONG_GENE("VIALS MUST MATCH THE SAMPLE'S GENE"),
        DOES_NOT_STACK("MUTATIONS AND DEFECTS DON'T STACK"),
        AT_CAP("SAMPLE IS AT CAP · NOTHING TO ADD");

        public final String message;

        Refusal(String message) {
            this.message = message;
        }
    }

    /** Either a result tube or the reason there is none. */
    public record Outcome(
        ItemStack result,
        @Nullable Refusal refusal
    ) {

        public boolean ok() {
            return refusal == null;
        }
    }

    private GeneRecombination() {}

    /**
     * True for a tube whose gene is already at its cap: the machine can add nothing, so its network storage list leaves
     * it out. A tube put in by hand is still refused with AT_CAP.
     */
    public static boolean atCap(GeneTubeItem.Contents contents) {
        var gene = GeneRegistry.getValueOrNull(contents.gene());
        return gene != null && Math.abs(contents.value()) >= Genes.cap(gene) - 1.0E-6;
    }

    public static Outcome combine(ItemStack sample, ItemStack vialA, ItemStack vialB) {
        var s = GeneTubeItem.read(sample);
        var a = GeneTubeItem.read(vialA);
        var b = GeneTubeItem.read(vialB);

        if (s == null || a == null || b == null) {
            return new Outcome(ItemStack.EMPTY, Refusal.MISSING);
        }
        if (!s.gene().equals(a.gene()) || !s.gene().equals(b.gene())) {
            return new Outcome(ItemStack.EMPTY, Refusal.WRONG_GENE);
        }

        var gene = GeneRegistry.getValueOrNull(s.gene());
        if (gene == null) {
            return new Outcome(ItemStack.EMPTY, Refusal.MISSING);
        }
        var category = Genes.category(gene);
        if (category == Genes.Category.ADVANCED || category == Genes.Category.DEFECT) {
            return new Outcome(ItemStack.EMPTY, Refusal.DOES_NOT_STACK);
        }

        var cap = Genes.cap(gene);
        // The stronger vial's dose, by magnitude (a weakness tube's doses are negative and grow more negative).
        var dose = Math.abs(a.perDose()) >= Math.abs(b.perDose()) ? a.perDose() : b.perDose();
        if (Math.abs(s.value()) >= cap - 1.0E-6) {
            return new Outcome(ItemStack.EMPTY, Refusal.AT_CAP);
        }

        var value = s.value() + dose;
        value = Math.copySign(Math.min(Math.abs(value), cap), value);

        return new Outcome(GeneTubeItem.create(s.gene(), s.operation(), value, s.donor(), s.doses() + 1), null);
    }
}
