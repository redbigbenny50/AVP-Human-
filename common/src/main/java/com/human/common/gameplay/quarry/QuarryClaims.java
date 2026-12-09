package com.human.common.gameplay.quarry;

import com.human.Human;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Whether a quarry may work a chunk: never in someone else's claim, never in xenomorph hive territory. Reads BLib's
 * territory API: the owner may mine their own player claim or a faction claim they belong to; hive claims
 * ({@code avp_alien:location}) are refused for all. Other protection mods (FTB Chunks etc.) are asked through
 * {@link QuarryProtection}. isClaimed goes first: getClaimants without an index would create claim data.
 */
public final class QuarryClaims {

    public enum Verdict {
        FREE,
        CLAIMED,
        XENO
    }

    private static final ResourceLocation HIVE_LOCATION_TYPE = ResourceLocation.fromNamespaceAndPath("avp_alien", "location");

    private QuarryClaims() {}

    /** @param y the height to ask the protection mods about (the quarry's level); region plugins can be 3D */
    public static Verdict check(ServerLevel level, ChunkPos chunk, @Nullable UUID owner, int y) {
        var verdict = blibVerdict(level, chunk, owner);

        // Every other claim system too (FTB Chunks, WorldGuard on hybrid servers...): ask the game whether the owner
        // may
        // break a block here. Loaded chunks only; QuarryProtection never loads one.
        if (verdict == Verdict.FREE && !QuarryProtection.check(level, chunk.getMiddleBlockPosition(y), owner)) {
            return Verdict.CLAIMED;
        }

        return verdict;
    }

    private static Verdict blibVerdict(ServerLevel level, ChunkPos chunk, @Nullable UUID owner) {
        var territory = Human.MOD.territory();

        if (!territory.isClaimed(level, chunk)) {
            return Verdict.FREE;
        }

        var factions = Human.MOD.factions();
        var verdict = Verdict.FREE;

        for (var id : territory.getClaimants(level, chunk)) {
            var faction = factions.get(id);

            if (faction != null && HIVE_LOCATION_TYPE.equals(faction.typeId())) {
                return Verdict.XENO;
            }

            if (id.getNamespace().equals("blib") && id.getPath().startsWith("player_claim/")) {
                if (owner == null || !id.getPath().equals("player_claim/" + owner)) {
                    verdict = Verdict.CLAIMED;
                }

                continue;
            }

            if (faction == null || owner == null || !faction.membership().hasEntity(owner)) {
                verdict = Verdict.CLAIMED;
            }
        }

        return verdict;
    }
}
