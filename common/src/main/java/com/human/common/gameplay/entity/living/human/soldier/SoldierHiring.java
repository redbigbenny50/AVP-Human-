package com.human.common.gameplay.entity.living.human.soldier;

import com.human.common.gameplay.entity.living.human.marine.Marine;
import com.human.common.gameplay.fabrication.Faction;
import net.minecraft.world.entity.player.Player;

/**
 * Who a player may hire: USCM soldiers as always; Weyland-Yutani soldiers refuse until W-Y contracts exist. The single
 * place hiring is decided, so those contracts plug in here.
 */
public final class SoldierHiring {

    public static final String CONTRACT_ONLY = "message.avp_human.soldier.contract_only";

    private SoldierHiring() {}

    public static boolean canHire(Marine soldier, Player player) {
        return soldier.faction() == Faction.USCM;
    }
}
