package com.human.common.gameplay.entity.living.human.soldier;

import com.human.Human;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * Whether a spot is xenomorph hive territory, so APE units can appear there even outside their usual biome.
 * <p>
 * Read through BLib's territory API, so avp_human needs nothing from avp_alien (without it this is always false). Only
 * a claim whose data type is {@code avp_alien:location} counts, the type avp_alien uses for hive territory. One
 * claim-index lookup per APE patrol attempt, and only for a loaded chunk.
 */
public final class HiveTerritory {

    static final ResourceLocation HIVE_LOCATION_TYPE = ResourceLocation.fromNamespaceAndPath("avp_alien", "location");

    private HiveTerritory() {}

    public static boolean isHiveTerritory(ServerLevel level, BlockPos pos) {
        // Never load a chunk to answer this.
        if (!level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            return false;
        }

        var chunk = new ChunkPos(pos);
        var territory = Human.MOD.territory();

        // isClaimed first: it builds BLib's per-level claim index if needed. getClaimants on a level with no index yet
        // falls back to creating a persistent claim store for the chunk - this check must never write chunk data.
        if (!territory.isClaimed(level, chunk)) {
            return false;
        }

        var claimants = territory.getClaimants(level, chunk);

        var factions = Human.MOD.factions();

        for (var id : claimants) {
            var faction = factions.get(id);

            if (faction != null && HIVE_LOCATION_TYPE.equals(faction.typeId())) {
                return true;
            }
        }

        return false;
    }
}
