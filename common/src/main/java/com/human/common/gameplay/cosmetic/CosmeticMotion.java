package com.human.common.gameplay.cosmetic;

/**
 * One moving part of a cosmetic design, from the generated {@link CosmeticModelTables#MOTIONS}: a door or lid turns
 * {@code amount} degrees at its hinge while the block is OPEN; a spinner turns {@code amount} degrees per tick while it
 * is SPINNING. The pivot is the bone's own, and the sign of {@code amount} is already the right way.
 *
 * @param bone   the model group that moves
 * @param axis   'x', 'y' or 'z'
 * @param amount degrees open (doors, lids) or degrees per tick (spinners)
 * @param spin   true for a spinner
 */
public record CosmeticMotion(
    String bone,
    char axis,
    float amount,
    boolean spin
) {}
