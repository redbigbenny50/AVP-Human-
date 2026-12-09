package com.human.common.gameplay.quarry;

/**
 * The three quarry editions: BARE (worn steel, the crafted one), W-Y and USCM. An edition only changes the skin, shared
 * by the terminal, drill head, shaft and gantry of one quarry.
 */
public enum QuarryEdition {

    BARE("bare"),
    WY("wy"),
    USCM("uscm");

    private final String textureKey;

    QuarryEdition(String textureKey) {
        this.textureKey = textureKey;
    }

    /** The part of every quarry texture name that names the edition, e.g. {@code quarry_terminal_wy_off}. */
    public String textureKey() {
        return textureKey;
    }
}
