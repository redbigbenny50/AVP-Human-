package com.human.common.registry.tag;

import com.human.Human;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public class HumanEntityTypeTags {

    public static final TagKey<EntityType<?>> HATED_BY_MARINES = create("hated_by_marines");

    /** Every soldier type (the marine and the types split out of it). Datapackable. */
    public static final TagKey<EntityType<?>> SOLDIERS = create("soldiers");

    /** The USCM's units: marines, tactical marines and their dogs. Other mods (avp_predator's truce) read this. */
    public static final TagKey<EntityType<?>> USCM = create("uscm");

    /** Weyland-Yutani's units. Other mods read this to tell the company's soldiers from the marines. */
    public static final TagKey<EntityType<?>> WEYLAND_YUTANI = create("weyland_yutani");

    /** Mobs the capture cord refuses, like avp_alien's capture_chain_blacklist. Datapackable. */
    public static final TagKey<EntityType<?>> CAPTURE_CORD_BLACKLIST = create("capture_cord_blacklist");

    /**
     * Creatures marines never hunt on sight though the generic hostile rule would catch them (see MarineHuntRules).
     * Ships with the yautja. Does not stop a marine defending itself or its squad.
     */
    public static final TagKey<EntityType<?>> IGNORED_BY_MARINES = create("ignored_by_marines");

    public static final TagKey<EntityType<?>> RADIATION_RESISTANT = create("radiation_resistant");

    /** Mobs cryofluid never freezes. Includes vanilla's freeze-immune mobs. */
    public static final TagKey<EntityType<?>> CRYOFLUID_IMMUNE = create("cryofluid_immune");

    /** Never frozen solid (FrozenSolid), though still chilled. Datapackable. */
    public static final TagKey<EntityType<?>> FREEZE_SOLID_IMMUNE = create("freeze_solid_immune");

    /**
     * Freeze solid the moment any cryo touches them, whatever their health, and take no cryo damage (avp_alien's
     * normal, aberrant and royal ovomorphs). Datapackable.
     */
    public static final TagKey<EntityType<?>> FREEZES_INSTANTLY = create("freezes_instantly");

    /** Die outright the moment cryo touches them: avp_alien's nether ovomorphs. Datapackable. */
    public static final TagKey<EntityType<?>> SHATTERS_FROM_COLD = create("shatters_from_cold");

    /**
     * At the freeze-solid point (10% health) these freeze or explode, 50/50: avp_alien's nether adults. The blast
     * breaks no blocks, scales with the mob's size and blows its limbs off. Datapackable.
     */
    public static final TagKey<EntityType<?>> FREEZE_OR_EXPLODE = create("freeze_or_explode");

    /**
     * Mobs a cryotank refuses. Datapackable: add any boss or special mob a pack does not want kept on ice. Ships with
     * vanilla's bosses.
     */
    public static final TagKey<EntityType<?>> CRYOTANK_BLACKLIST = create("cryotank_blacklist");

    /**
     * What a smart weapon's tracker will acquire. A tag, so xenomorphs and predators work without a hard dependency;
     * the targeting code falls back to {@code Enemy}, so this only names things that are not hostile mobs.
     */
    public static final TagKey<EntityType<?>> SMART_TARGETABLE = create("smart_targetable");

    /**
     * Things a smart weapon never acquires; checked last, so it wins over everything. A separate tag because tags can't
     * subtract from SMART_TARGETABLE. Endermen are listed: they teleport when looked at and make the tracker flicker.
     */
    public static final TagKey<EntityType<?>> SMART_TARGETING_IGNORED = create("smart_targeting_ignored");

    /**
     * Mobs a Frost Coated weapon hits 1.5x as hard: the blaze, magma cube, strider, avp_alien's nether strain and the
     * yautja. Datapackable. A mob tagged {@code avp_cold_resistant} is left out (FrostCoating.COLD_RESISTANT).
     */
    public static final TagKey<EntityType<?>> WEAK_TO_COLD = create("weak_to_cold");

    private static TagKey<EntityType<?>> create(String name) {
        return Human.MOD.resources().createTagKey(Registries.ENTITY_TYPE, name);
    }
}
