package com.human.common.gameplay.entity.living.human.marine;

import com.human.common.gameplay.entity.living.dog.MarineDog;
import net.minecraft.world.entity.Entity;

public class MarineAllyUtil {

    /**
     * Whether one marine should hold its fire around another. The hitscan handler, rocket and flamethrower also use
     * this to let rounds pass through allies, so it must stop saying ally once two sides fall out
     * ({@link MarineHostility}).
     */
    public static boolean isMarineAlly(Entity source, Entity target) {
        if (!(source instanceof Marine) || !(target instanceof Marine || target instanceof MarineDog)) {
            return false;
        }

        // The shared faction check: same side unless their factions are at war or the two have fought.
        return com.human.common.gameplay.entity.living.human.soldier.SoldierFactions.areAllies(source, target);
    }

    private MarineAllyUtil() {
        throw new UnsupportedOperationException();
    }
}
