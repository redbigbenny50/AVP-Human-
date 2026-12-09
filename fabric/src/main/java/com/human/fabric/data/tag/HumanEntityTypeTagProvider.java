package com.human.fabric.data.tag;

import com.blib.api.common.tag.v1.BLibEntityTypeTags;
import com.human.common.registry.init.HumanEntityTypes;
import com.human.common.registry.tag.HumanEntityTypeTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

import java.util.concurrent.CompletableFuture;

public class HumanEntityTypeTagProvider extends FabricTagProvider.EntityTypeTagProvider {

    public HumanEntityTypeTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, completableFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        addHatedByMarines();
        addIgnoredByMarines();
        addSmartTargetable();
        addHumanoids();
        addRadiationResistant();

        // Compatibility
        addHatedByXenomorphs();
        addHosts();
        addGigeresqueHosts();
        addPredatorHeatTiers();
        addPredatorNetEscapeTier();
        addSoldiers();
        addFactionUnits();
        addCaptureCordBlacklist();
    }

    /**
     * One tag per soldier faction, filled from each unit's profile (SoldierProfiles), so a new unit joins its faction's
     * tag with no edit here. The marine dog goes with the USCM, whose tactical marines bring it.
     */
    private void addFactionUnits() {
        var uscm = getOrCreateTagBuilder(HumanEntityTypeTags.USCM);
        var weylandYutani = getOrCreateTagBuilder(HumanEntityTypeTags.WEYLAND_YUTANI);

        for (var type : com.human.common.gameplay.entity.living.human.soldier.SoldierProfiles.types()) {
            switch (com.human.common.gameplay.entity.living.human.soldier.SoldierProfiles.of(type).faction()) {
                case USCM -> uscm.add(type);
                case WY -> weylandYutani.add(type);
            }
        }

        uscm.add(HumanEntityTypes.MARINE_DOG.get());
    }

    /**
     * Where this mod's mobs sit in avp_predator's thermal vision, declared from this side by ResourceLocation so no
     * dependency is needed. Anything absent reads at ambient (the sentry turret and thrown grenade, on purpose).
     */
    private void addPredatorHeatTiers() {
        // Marines and colonists are people: they read exactly as warm as a player does, which is the point of hunting
        // them.
        getOrCreateTagBuilder(predatorHeatTag("warm_blooded_large"))
            .add(HumanEntityTypes.MARINE.get())
            .add(splitSoldiers())
            .add(HumanEntityTypes.COLONIST.get());

        getOrCreateTagBuilder(predatorHeatTag("warm_blooded"))
            .add(HumanEntityTypes.MARINE_DOG.get());

        // Ordnance and open flame. A rocket in flight and a flamethrower's jet are both fire by any reading, and a
        // detonation is the hottest thing on the field.
        getOrCreateTagBuilder(predatorHeatTag("burning"))
            .add(
                HumanEntityTypes.FLAMETHROW.get(),
                HumanEntityTypes.ROCKET.get(),
                HumanEntityTypes.NUKE.get(),
                HumanEntityTypes.MUSHROOM_CLOUD.get()
            );
    }

    /**
     * Pins marines to the medium tier of avp_predator's net escape ladder, the tier the ladder's fallback already gives
     * them, so a future hitbox change doesn't move it. Raw ResourceLocation: avp_predator is compile-only here.
     */
    private void addPredatorNetEscapeTier() {
        getOrCreateTagBuilder(
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("avp_predator", "net_escape_medium"))
        ).add(HumanEntityTypes.MARINE.get()).add(splitSoldiers());
    }

    private static TagKey<EntityType<?>> predatorHeatTag(String tier) {
        return TagKey.create(
            Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("avp_predator", "heat/" + tier)
        );
    }

    /**
     * Monsters marines leave alone on sight (MarineHuntRules); yautja are fought only when one targets a marine
     * uncloaked or strikes first. Named by string, since avp_predator is absent from the datagen runtime.
     */
    private void addIgnoredByMarines() {
        getOrCreateTagBuilder(HumanEntityTypeTags.IGNORED_BY_MARINES)
            .addOptionalTag(
                TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("avp_predator", "predators"))
            );
    }

    private void addHatedByMarines() {
        getOrCreateTagBuilder(HumanEntityTypeTags.HATED_BY_MARINES)
            .addOptionalTag(EntityTypeTags.ILLAGER)
            .addOptionalTag(EntityTypeTags.ILLAGER_FRIENDS)
            .addOptionalTag(EntityTypeTags.UNDEAD)
            .addOptionalTag(EntityTypeTags.WITHER_FRIENDS)
            .add(EntityType.CAVE_SPIDER)
            .add(EntityType.CREEPER)
            .add(EntityType.BLAZE)
            .add(EntityType.BREEZE)
            .add(EntityType.ELDER_GUARDIAN)
            .add(EntityType.GHAST)
            .add(EntityType.GUARDIAN)
            .add(EntityType.HOGLIN)
            .add(EntityType.MAGMA_CUBE)
            .add(EntityType.PIGLIN)
            .add(EntityType.PIGLIN_BRUTE)
            .add(EntityType.SHULKER)
            .add(EntityType.SILVERFISH)
            .add(EntityType.SLIME)
            .add(EntityType.SPIDER)
            .add(EntityType.VEX)
            .add(EntityType.WARDEN)
            // Ad Astra.
            .addOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", "star_crawler"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", "zombified_mogler"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", "zombified_pygro"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", "sulfur_creeper"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", "corrupted_lunarian"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", "pygro"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", "pygro_brute"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", "martian_raptor"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", "mogler"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("ad_astra", "glacian_ram"))
            // Villagers Reborn (slimpatch) illagers, which are not in #minecraft:illager.
            .addOptional(ResourceLocation.fromNamespaceAndPath("slimpatch", "pillager"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("slimpatch", "vindicator"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("slimpatch", "evoker"))
            // Every xenomorph form, eggs and huggers included, through avp_alien's umbrella tag, so marines hunt xenos
            // on sight. Built from a string: avp_alien is absent from the datagen runtime. Yautja are not here; the
            // threat check handles them (only when they target a marine uncloaked or strike first).
            .addOptionalTag(
                TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("avp_alien", "aliens"))
            );
    }

    /** Reuses the marine hate list: everything a marine shoots at, a smart weapon should box. */
    private void addSmartTargetable() {
        getOrCreateTagBuilder(HumanEntityTypeTags.SMART_TARGETABLE)
            .addOptionalTag(HumanEntityTypeTags.HATED_BY_MARINES);

        // Tags can't subtract, so exclusions from the marine hate list are a separate tag. Endermen teleport when
        // looked at, so a tracker would lock, lose them and re-acquire whatever was behind.
        getOrCreateTagBuilder(HumanEntityTypeTags.SMART_TARGETING_IGNORED)
            .add(EntityType.ENDERMAN);
    }

    private void addHumanoids() {
        getOrCreateTagBuilder(BLibEntityTypeTags.HUMANOIDS)
            .add(
                HumanEntityTypes.MARINE.get()
            )
            .add(splitSoldiers());
    }

    private void addRadiationResistant() {
        getOrCreateTagBuilder(HumanEntityTypeTags.RADIATION_RESISTANT)
            .addOptionalTag(EntityTypeTags.UNDEAD)
            .add(EntityType.CREEPER);

        // Anything vanilla already treats as unfreezable - strays, polar bears, snow golems and the like.
        getOrCreateTagBuilder(HumanEntityTypeTags.CRYOFLUID_IMMUNE)
            .addOptionalTag(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES);

        // Mobs a Frost Coated weapon hits 1.5x as hard: vanilla's heat-lovers, avp_alien's nether strain and the
        // yautja. Sibling tags are optional references, so this loads without either installed.
        getOrCreateTagBuilder(HumanEntityTypeTags.WEAK_TO_COLD)
            .add(EntityType.BLAZE, EntityType.MAGMA_CUBE, EntityType.STRIDER)
            .addOptionalTag(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_aliens"))
            .addOptionalTag(ResourceLocation.fromNamespaceAndPath("avp_predator", "predators"));

        // The dragon and the wither can't be frozen solid; the warden and elder guardian can.
        getOrCreateTagBuilder(HumanEntityTypeTags.FREEZE_SOLID_IMMUNE)
            .add(EntityType.ENDER_DRAGON, EntityType.WITHER);

        // avp_alien's eggs and nether strain. Optional ids, so the tags load without avp_alien. Irradiated eggs and
        // xenos are not here: they are immune to cold (avp_alien's own cryo-fuel rule).
        getOrCreateTagBuilder(HumanEntityTypeTags.FREEZES_INSTANTLY)
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "ovomorph"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "aberrant_ovomorph"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "royal_ovomorph"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "royal_aberrant_ovomorph"));

        getOrCreateTagBuilder(HumanEntityTypeTags.SHATTERS_FROM_COLD)
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_ovomorph"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "royal_nether_ovomorph"));

        getOrCreateTagBuilder(HumanEntityTypeTags.FREEZE_OR_EXPLODE)
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_drone"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_warrior"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_runner"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_prowler"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_spitter"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_boiler"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_burster"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_carrier"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_chrysalis"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_crusher"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_praetorian"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_ravager"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_razor_claw"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_harbinger"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_predalien"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_queen"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("avp_alien", "nether_empress"));

        // Bosses do not go in a jar. Packs extend this.
        getOrCreateTagBuilder(HumanEntityTypeTags.CRYOTANK_BLACKLIST)
            .add(EntityType.WITHER, EntityType.ENDER_DRAGON, EntityType.ELDER_GUARDIAN, EntityType.WARDEN);
    }

    private void addHatedByXenomorphs() {
        getOrCreateTagBuilder(foreignEntityTypeTag("avp_alien", "hated_by_xenomorphs"))
            .add(HumanEntityTypes.MARINE.get())
            .add(splitSoldiers());
    }

    private void addHosts() {
        // The colonist must be in this tag or no facehugger, egg or parasite rule treats it as a host.
        getOrCreateTagBuilder(foreignEntityTypeTag("avp_alien", "hosts"))
            .add(HumanEntityTypes.MARINE.get())
            .add(HumanEntityTypes.COLONIST.get())
            .add(splitSoldiers());
    }

    /**
     * Gigeresque compatibility: marines and colonists are neomorph and classic facehugger hosts; the marine dog is a
     * large mutant (Stalker) and runner host. Merged with Gigeresque's own lists and inert without it.
     */
    private void addGigeresqueHosts() {
        getOrCreateTagBuilder(foreignEntityTypeTag("gigeresque", "neohost"))
            .add(HumanEntityTypes.MARINE.get(), HumanEntityTypes.COLONIST.get())
            .add(splitSoldiers());

        // Classic facehugger hosts: a hugged marine or colonist bursts a classic chestburster.
        getOrCreateTagBuilder(foreignEntityTypeTag("gigeresque", "classicalienhost"))
            .add(HumanEntityTypes.MARINE.get(), HumanEntityTypes.COLONIST.get())
            .add(splitSoldiers());

        // Runner hosts (Gigeresque's dog-born runner line; wolves are already in it).
        getOrCreateTagBuilder(foreignEntityTypeTag("gigeresque", "runnerhost"))
            .add(HumanEntityTypes.MARINE_DOG.get());

        // The marine dog bursts a Stalker: in Gigeresque the Stalker comes from a large mutant host; wolves are
        // already in that tag.
        getOrCreateTagBuilder(foreignEntityTypeTag("gigeresque", "largemutanthost"))
            .add(HumanEntityTypes.MARINE_DOG.get());
    }

    /**
     * The soldier types split out of the marine go everywhere the marine goes, plus {@code avp_human:soldiers} (every
     * soldier type, marine included) and the sibling tags that name {@code avp_human:marine} directly (avp_alien's
     * {@code xenomorph_threat_3_high_danger}, avp_predator's {@code skinnable}). Inert without those mods.
     */
    private void addSoldiers() {
        getOrCreateTagBuilder(HumanEntityTypeTags.SOLDIERS)
            .add(HumanEntityTypes.MARINE.get())
            .add(splitSoldiers());

        getOrCreateTagBuilder(foreignEntityTypeTag("avp_alien", "xenomorph_threat_3_high_danger"))
            .add(splitSoldiers());

        getOrCreateTagBuilder(foreignEntityTypeTag("avp_predator", "skinnable"))
            .add(splitSoldiers());
    }

    /**
     * What the capture cord refuses: avp_alien's capture-chain blacklist (the boss mobs) plus the sentry turret, a
     * machine rather than a specimen. Datapackable.
     */
    private void addCaptureCordBlacklist() {
        getOrCreateTagBuilder(HumanEntityTypeTags.CAPTURE_CORD_BLACKLIST)
            .add(EntityType.ENDER_DRAGON)
            .add(EntityType.WARDEN)
            .add(EntityType.WITHER)
            .add(HumanEntityTypes.SENTRY_TURRET.get());
    }

    /** The soldier types split out of the marine, for every tag the marine is in. */
    private static EntityType<?>[] splitSoldiers() {
        return new EntityType<?>[] {
            HumanEntityTypes.TACTICAL_MARINE.get(),
            HumanEntityTypes.WY_COMMANDO.get(),
            HumanEntityTypes.WY_ELITE.get(),
            HumanEntityTypes.WY_SPEC_OPS_COMMANDO.get(),
            HumanEntityTypes.WY_SPEC_OPS_ELITE.get(),
            HumanEntityTypes.WY_APE_TROOPER.get()
        };
    }

    /**
     * A TagKey owned by another mod, built from its raw id. Importing the sibling's tag class would fail datagen with
     * NoClassDefFoundError when that mod is absent (it is compile-only here); an unused tag file is inert.
     */
    private static TagKey<EntityType<?>> foreignEntityTypeTag(String namespace, String path) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }
}
