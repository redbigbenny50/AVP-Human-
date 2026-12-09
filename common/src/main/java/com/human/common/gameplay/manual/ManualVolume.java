package com.human.common.gameplay.manual;

import com.human.Human;
import net.minecraft.resources.ResourceLocation;

/**
 * The Weyland-Yutani technical manuals. A volume is just an id: pages live in {@code assets/avp_human/manual/<id>.json}
 * and names in the lang file, so a new volume is a constant plus a JSON file.
 */
public enum ManualVolume {

    /** Volume 1 - Basic Materials and Processing. Handed to every player on join. */
    BUILDING_BETTER_WORLDS_1("building_better_worlds_1", true),

    /**
     * Volume 2 - Electronics, Power, and You. Sold by the electrician; found in mining camp foreman chests and
     * electronics supply crates.
     */
    BUILDING_BETTER_WORLDS_2("building_better_worlds_2", false),

    /**
     * Volume 3 - Machines of Industry. Sold by the Machinist; found in junkyard machinist and machine supply chests.
     * Crafts from a book and an iron ingot.
     */
    BUILDING_BETTER_WORLDS_3("building_better_worlds_3", false),

    /**
     * Furnishing Better Worlds, Volume 1 - Home and Habitat: the cosmetic furniture catalogue covering the crafter's
     * first seven sets. Found in junkyard shipping containers.
     */
    FURNISHING_BETTER_WORLDS_1("furnishing_better_worlds_1", false),

    /**
     * Furnishing Better Worlds, Volume 2 - Science and Industry: the crafter's lab expansion, armory, ops and
     * engineering sets.
     */
    FURNISHING_BETTER_WORLDS_2("furnishing_better_worlds_2", false),

    /**
     * Building Better Life, Volume 1 - the genetics manual. Sold by the Geneticist; rarely in genetics supply chests.
     * Its xenomorph and yautja chapters show only with avp_alien and avp_predator.
     */
    BUILDING_BETTER_LIFE_1("building_better_life_1", false),

    /**
     * The Cold Shoulder - Cryogenics and You: the Cryotech's book. Sold by the Cryotech, rarely in fuel supply chests,
     * and crafted from a book and a cryogel. Its xenomorph appendix shows only with avp_alien.
     */
    THE_COLD_SHOULDER("the_cold_shoulder", false);

    public final String id;

    /** Whether every player is given one copy when they join (once, tracked by a player tag). */
    public final boolean grantedOnJoin;

    ManualVolume(String id, boolean grantedOnJoin) {
        this.id = id;
        this.grantedOnJoin = grantedOnJoin;
    }

    /** The page file, read through the client resource manager when the book is opened. */
    public ResourceLocation manualJson() {
        return ResourceLocation.fromNamespaceAndPath(Human.MOD_ID, "manual/" + this.id + ".json");
    }

    /** The screen's title key, e.g. {@code screen.avp_human.building_better_worlds_1}. */
    public String screenTitleKey() {
        return "screen." + Human.MOD_ID + "." + this.id;
    }

    /** The grey subtitle line under the item name. */
    public String subtitleKey() {
        return "item." + Human.MOD_ID + "." + this.id + ".subtitle";
    }

    /**
     * The player tag marking this volume as handed out. It persists with the player, so relogs never give a second
     * copy, and players who joined before the volume existed get theirs on next login.
     */
    public String grantTag() {
        return Human.MOD_ID + "." + this.id + "_received";
    }
}
