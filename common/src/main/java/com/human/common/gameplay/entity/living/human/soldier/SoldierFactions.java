package com.human.common.gameplay.entity.living.human.soldier;

import com.human.common.gameplay.entity.living.dog.MarineDog;
import com.human.common.gameplay.entity.living.human.marine.Marine;
import com.human.common.gameplay.entity.living.human.marine.MarineHostility;
import com.human.common.gameplay.fabrication.Faction;
import com.human.common.registry.tag.HumanEntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * What each soldier faction does, and who stands with whom. The one place these rules live: hiring, the alien truce and
 * every friend-or-foe check read from here, so a new faction (UPP) is one entry and its relations are set in
 * {@link HumanFactionRelations}.
 */
public final class SoldierFactions {

    /**
     * @param hireable        a player may hire its soldiers
     * @param joinsAlienTruce its soldiers take part in the marines' truce with yautja against xenomorphs
     * @param units           the entity type tag listing its units
     */
    public record Rules(
        boolean hireable,
        boolean joinsAlienTruce,
        TagKey<EntityType<?>> units
    ) {}

    private static final Map<Faction, Rules> RULES = new EnumMap<>(Faction.class);

    static {
        // Weyland-Yutani soldiers refuse hiring until W-Y contracts exist, and stay out of the truce.
        RULES.put(Faction.USCM, new Rules(true, true, HumanEntityTypeTags.USCM));
        RULES.put(Faction.WY, new Rules(false, false, HumanEntityTypeTags.WEYLAND_YUTANI));

        for (var faction : Faction.values()) {
            if (!RULES.containsKey(faction)) {
                throw new IllegalStateException("SoldierFactions has no rules for faction " + faction);
            }
        }
    }

    private SoldierFactions() {}

    public static Rules of(Faction faction) {
        return RULES.get(faction);
    }

    /** {@return the faction a soldier or a soldier's dog serves, or null for anything else} */
    public static @Nullable Faction factionOf(Entity entity) {
        if (entity instanceof Marine marine) {
            return marine.faction();
        }

        if (entity instanceof MarineDog dog && dog.getOwner() instanceof Marine handler) {
            return handler.faction();
        }

        // A stray or player's marine dog, with no handler to ask, counts with the marines.
        return entity instanceof MarineDog ? Faction.USCM : null;
    }

    /**
     * Whether {@code target} fights on {@code source}'s side: both soldiers (or marine dogs), their factions not at
     * war, and no grudge between the two from a fight (MarineHostility). While every faction pair is NEUTRAL this is
     * the old rule exactly: any two marines are allies until they fall out.
     */
    public static boolean areAllies(Entity source, Entity target) {
        var sourceFaction = factionOf(source);
        var targetFaction = factionOf(target);

        if (sourceFaction == null || targetFaction == null) {
            return false;
        }

        if (HumanFactionRelations.between(sourceFaction, targetFaction) == HumanFactionRelations.Relation.HOSTILE) {
            return false;
        }

        return !MarineHostility.hasBrokenAlliance(source, target);
    }

    /** Whether two soldiers' factions are at war (set through HumanFactionRelations; none are yet). */
    public static boolean atWar(Entity a, Entity b) {
        var first = factionOf(a);
        var second = factionOf(b);

        return first != null && second != null
            && HumanFactionRelations.between(first, second) == HumanFactionRelations.Relation.HOSTILE;
    }
}
