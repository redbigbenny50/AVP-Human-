package com.human.common.gameplay.manual;

import com.human.Human;
import net.minecraft.resources.ResourceLocation;

/**
 * The "Building Better Worlds" series ([stated] Nov 11): one Weyland-Yutani technical manual per volume, each with its
 * topic as the subtitle. A volume is just an id - its pages live in {@code assets/avp_human/manual/<id>.json}, its name
 * and subtitle in the lang file - so later volumes are a new constant plus a JSON file, with no screen code.
 */
public enum ManualVolume {

    /** Volume 1 - Basic Materials and Processing. Handed to every player on join. */
    BUILDING_BETTER_WORLDS_1("building_better_worlds_1", true),

    /**
     * Volume 2 - Electronics, Power, and You. Not handed out on join ([stated] Nov 13): the electrician sells it, and
     * it turns up in mining camp foreman chests and, rarely, electronics supply crates.
     */
    BUILDING_BETTER_WORLDS_2("building_better_worlds_2", false),

    /**
     * Volume 3 - Machines of Industry. Not handed out on join ([stated] Nov 17): the Machinist sells it, it turns up in
     * the machinists' chests at junkyards and, rarely, in machine supply chests. Crafts from a book and an iron ingot.
     */
    BUILDING_BETTER_WORLDS_3("building_better_worlds_3", false),

    /**
     * Furnishing Better Worlds, Volume 1 - Home and Habitat ([stated] Nov 20): the cosmetic furniture catalogue,
     * written by a Company furniture salesman, with all three editions of each piece together. Covers the crafter's
     * first seven sets. Not handed out on join: it turns up in junkyard shipping containers.
     */
    FURNISHING_BETTER_WORLDS_1("furnishing_better_worlds_1", false),

    /**
     * Furnishing Better Worlds, Volume 2 - Science and Industry: the crafter's lab expansion, armory, ops and
     * engineering sets.
     */
    FURNISHING_BETTER_WORLDS_2("furnishing_better_worlds_2", false),

    /**
     * Building Better Life, Volume 1 - A Field Manual of Applied Genesis ([stated] Nov 20): the genetics manual,
     * written by Dr. Octavian Wilde. Its own series, so no volume number in the series sense. Not handed out on join:
     * the Geneticist sells it, and genetics supply chests rarely hold one. Its xenomorph and yautja chapters show only
     * with avp_alien and avp_predator.
     */
    BUILDING_BETTER_LIFE_1("building_better_life_1", false),

    /**
     * The Cold Shoulder - Cryogenics and You ([stated] Dec 2/3): the Cryotech's book on cryofluid, cryotanks, the
     * controller, freezing times, catching and storing specimens, and frost coating, by Victor Frey. Its own title, no
     * series number. Not handed out on join: the Cryotech sells it, fuel supply chests rarely hold one, and a lost copy
     * crafts from a book and a cryogel. Its xenomorph appendix shows only with avp_alien.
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
     * The player tag that marks this volume as handed out. Being a player tag, it persists with the player, so a relog
     * never produces a second copy - and players who were already in the world before the update have no tag, so they
     * get theirs on their next login.
     */
    public String grantTag() {
        return Human.MOD_ID + "." + this.id + "_received";
    }
}
