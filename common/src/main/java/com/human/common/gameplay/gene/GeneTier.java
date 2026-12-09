package com.human.common.gameplay.gene;

/**
 * Donor quality for one gene: how many syringe draws (doses) reach the gene's cap - Prime 8, Strong 12, Average
 * 16, Weak 32. A species value is {@code cap / doses}. WEAKNESS carries the gene as a penalty at the Average size.
 */
public enum GeneTier {

    PRIME(8),
    STRONG(12),
    AVERAGE(16),
    WEAK(32),
    WEAKNESS(-16);

    private final int dosesToCap;

    GeneTier(int dosesToCap) {
        this.dosesToCap = dosesToCap;
    }

    public int dosesToCap() {
        return dosesToCap;
    }

    /** The species value of {@code gene} for a donor of this tier. */
    public double speciesValue(Gene gene) {
        return Genes.cap(gene) / dosesToCap;
    }
}
