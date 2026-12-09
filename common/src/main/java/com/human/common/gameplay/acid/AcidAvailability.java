package com.human.common.gameplay.acid;

import com.human.common.registry.init.HumanChemicals;
import com.human.compatibility.avp_alien.AVPAlien;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.Set;

/**
 * Everything made from xeno blood needs avp_alien. Without it these are hidden from the creative tabs and every recipe
 * viewer and their recipes do not load (they still work if given by command): the acid tanks, the three acid buckets
 * and fluids, and the resonator, whose whole purpose is avp_alien's xenos. The press recipes that make the acids carry
 * a mod-loaded condition in their JSON.
 */
public final class AcidAvailability {

    private AcidAvailability() {}

    public static boolean available() {
        return AVPAlien.MOD.isLoaded();
    }

    /** Every item and fluid id that is hidden when avp_alien is missing. */
    public static Set<ResourceLocation> lockedIds() {
        var ids = new HashSet<ResourceLocation>();

        ids.add(BuiltInRegistries.ITEM.getKey(HumanChemicals.ACIDIUM_TANK.get()));
        ids.add(BuiltInRegistries.ITEM.getKey(HumanChemicals.NETHER_ACIDIUM_TANK.get()));
        ids.add(BuiltInRegistries.ITEM.getKey(HumanChemicals.IRRADIUM_TANK.get()));
        ids.add(BuiltInRegistries.ITEM.getKey(com.human.common.registry.init.HumanBlocks.RESONATOR_BLOCK.get().asItem()));

        for (var kind : AcidKind.values()) {
            ids.add(BuiltInRegistries.ITEM.getKey(HumanChemicals.acidBucket(kind)));
            ids.add(BuiltInRegistries.FLUID.getKey(HumanChemicals.acid(kind)));
            ids.add(BuiltInRegistries.FLUID.getKey(HumanChemicals.flowingAcid(kind)));
        }

        return ids;
    }
}
