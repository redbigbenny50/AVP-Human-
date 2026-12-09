package com.human.common.gameplay.entity.living.human.soldier;

import com.human.common.gameplay.entity.living.human.marine.Marine;
import com.human.common.gameplay.fabrication.Faction;
import net.minecraft.world.entity.Entity;

import java.util.EnumMap;
import java.util.Map;

/**
 * How the human factions stand with each other. NEUTRAL is the normal marine rule: ignore each other until one attacks.
 * HOSTILE means on sight: never allies, and they hunt each other ({@code MarineGOAP.isHunted}). Every pair starts
 * NEUTRAL; the future faction system changes pairs through {@link #set}.
 */
public final class HumanFactionRelations {

    public enum Relation {
        ALLIED,
        NEUTRAL,
        HOSTILE
    }

    private static final Map<Faction, Map<Faction, Relation>> TABLE = new EnumMap<>(Faction.class);

    /** Forgets every set relation when the server stops, so one world's relations never carry into the next. */
    public static synchronized void clear() {
        TABLE.clear();
    }

    private HumanFactionRelations() {}

    public static Relation between(Faction a, Faction b) {
        if (a == b) {
            return Relation.ALLIED;
        }

        var row = TABLE.get(a);

        return row == null ? Relation.NEUTRAL : row.getOrDefault(b, Relation.NEUTRAL);
    }

    /** Sets a pair both ways. Not saved: the faction system that calls this owns persistence. */
    public static synchronized void set(Faction a, Faction b, Relation relation) {
        if (a == b) {
            return;
        }

        TABLE.computeIfAbsent(a, $ -> new EnumMap<>(Faction.class)).put(b, relation);
        TABLE.computeIfAbsent(b, $ -> new EnumMap<>(Faction.class)).put(a, relation);
    }

    /** Whether two soldiers' factions are at war. Anything that is not a soldier is never at war here. */
    public static boolean areHostile(Entity a, Entity b) {
        return a instanceof Marine && b instanceof Marine && SoldierFactions.atWar(a, b);
    }
}
