package com.human.common.gameplay.power;

import com.human.common.gameplay.power.grid.PowerGridManager;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.Map;

public class PowerSystem {

    private static final Map<ServerLevel, PowerGridManager> MANAGERS = new HashMap<>();

    public static PowerGridManager get(ServerLevel level) {
        return MANAGERS.computeIfAbsent(level, l -> new PowerGridManager());
    }

    /**
     * Call when a level unloads. The map is static: without this every level stays pinned in memory with its grid
     * graph, and rejoining a world builds grids on the old manager's stale nodes.
     */
    public static void unload(ServerLevel level) {
        MANAGERS.remove(level);
    }

    /** Server shutdown: drop everything. */
    public static void clear() {
        MANAGERS.clear();
    }
}
