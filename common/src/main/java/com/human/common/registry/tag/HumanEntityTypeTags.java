package com.human.common.registry.tag;

import com.human.Human;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public class HumanEntityTypeTags {

    public static final TagKey<EntityType<?>> HATED_BY_MARINES = create("hated_by_marines");

    /** [stated] Oct 13 - every soldier type (the marine and the types split out of it). Datapackable. */
    public static final TagKey<EntityType<?>> SOLDIERS = create("soldiers");

    /** [stated] Oct 14 - mobs the capture cord refuses, like avp_alien's capture_chain_blacklist. Datapackable. */
    public static final TagKey<EntityType<?>> CAPTURE_CORD_BLACKLIST = create("capture_cord_blacklist");

    /**
     * Oct 5 - creatures marines never hunt on sight even though the generic hostile rule would catch them (see
     * MarineHuntRules). Ships with the yautja; a datapack adds any third-party mob a pack wants left alone. It does not
     * stop a marine defending itself or its squad.
     */
    public static final TagKey<EntityType<?>> IGNORED_BY_MARINES = create("ignored_by_marines");

    public static final TagKey<EntityType<?>> RADIATION_RESISTANT = create("radiation_resistant");

    /** Mobs cryofluid never freezes. Includes vanilla's freeze-immune mobs. */
    public static final TagKey<EntityType<?>> CRYOFLUID_IMMUNE = create("cryofluid_immune");

    /**
     * Never frozen SOLID (FrozenSolid), though still chilled by freezing. [stated] "dragon and wither no warden and
     * elder guardian yes". Datapackable.
     */
    public static final TagKey<EntityType<?>> FREEZE_SOLID_IMMUNE = create("freeze_solid_immune");

    /**
     * [stated] Oct 19 - freeze solid the moment ANY cryo touches them, whatever their health, and take no cryo damage.
     * avp_alien's normal, aberrant and royal ovomorphs ("ovomorphs are instantly frozen they dont open and no hugger
     * comes out"). Datapackable.
     */
    public static final TagKey<EntityType<?>> FREEZES_INSTANTLY = create("freezes_instantly");

    /** [stated] Oct 19 - die outright the moment cryo touches them: avp_alien's nether ovomorphs. Datapackable. */
    public static final TagKey<EntityType<?>> SHATTERS_FROM_COLD = create("shatters_from_cold");

    /**
     * [stated] Oct 19 - at the freeze-solid point (10 % health) these either freeze or EXPLODE, 50/50: avp_alien's
     * nether adults. The blast breaks no blocks, grows with the mob's size from a creeper's at drone size, and blows
     * its limbs off. Datapackable.
     */
    public static final TagKey<EntityType<?>> FREEZE_OR_EXPLODE = create("freeze_or_explode");

    /**
     * Mobs a cryotank refuses. Datapackable: add any boss or special mob a pack does not want kept on ice. Ships with
     * vanilla's bosses.
     */
    public static final TagKey<EntityType<?>> CRYOTANK_BLACKLIST = create("cryotank_blacklist");

    /**
     * What a smart weapon's tracker will acquire.
     * <p>
     * ⚠ A TAG, NOT AN INSTANCEOF LIST. It lets a xenomorph or a predator be targetable without avp_human taking a hard
     * dependency on either mod - the same reason the music-disc fragments go through a tag. The targeting code falls
     * back to {@code Enemy} so vanilla hostiles work even with no data loaded at all, which means this tag only ever
     * has to name the things that are NOT already hostile mobs.
     * </p>
     */
    public static final TagKey<EntityType<?>> SMART_TARGETABLE = create("smart_targetable");

    /**
     * Things a smart weapon will NOT acquire, whatever else says otherwise. Checked after everything, so it wins over
     * both the targetable tag and the hostile-mob fallback.
     * <p>
     * ⚠ A SECOND TAG, BECAUSE TAGS CANNOT SUBTRACT. SMART_TARGETABLE is seeded from the marine hate list, and there is
     * no way to say "all of that except one entry" inside a tag file - the only way to carve something out is a
     * separate list that the code consults afterwards.
     * </p>
     * <p>
     * ⭐ ENDERMEN ARE THE FIRST ENTRY. They teleport the instant they are looked at, so a tracker locks, loses them,
     * re-acquires whatever is behind them and generally flickers - and they are not what a marine is hunting anyway.
     * </p>
     */
    public static final TagKey<EntityType<?>> SMART_TARGETING_IGNORED = create("smart_targeting_ignored");

    /**
     * [stated] Dec 2 - mobs a Frost Coated weapon hits 1.5x as hard: the blaze, magma cube and strider, avp_alien's
     * nether strain, and the yautja ([stated] "Most yautja are weak to cold as well"). Datapackable. A mob carrying the
     * {@code avp_cold_resistant} entity tag is left out (FrostCoating.COLD_RESISTANT).
     */
    public static final TagKey<EntityType<?>> WEAK_TO_COLD = create("weak_to_cold");

    private static TagKey<EntityType<?>> create(String name) {
        return Human.MOD.resources().createTagKey(Registries.ENTITY_TYPE, name);
    }
}
