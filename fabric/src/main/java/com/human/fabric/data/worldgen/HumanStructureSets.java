package com.human.fabric.data.worldgen;

import com.human.common.registry.key.HumanStructureKeys;
import com.human.common.registry.key.HumanStructureSetKeys;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

public class HumanStructureSets {

    /**
     * The salts are the structure datapack's values reduced modulo Integer.MAX_VALUE: several exceed an int, and
     * {@code ExtraCodecs.NON_NEGATIVE_INT} would reject the whole set. Spacing and separation match the pack. Changing a
     * salt or spacing re-rolls where these generate in ungenerated chunks.
     */
    public static void bootstrap(BootstrapContext<StructureSet> registry) {
        var structureLookup = registry.lookup(Registries.STRUCTURE);

        registry.register(
            HumanStructureSetKeys.COMMUNICATIONS_OUTPOST,
            new StructureSet(
                structureLookup.getOrThrow(HumanStructureKeys.COMMUNICATIONS_OUTPOST),
                new RandomSpreadStructurePlacement(90, 45, RandomSpreadType.TRIANGULAR, 48668024)
            )
        );

        registry.register(
            HumanStructureSetKeys.MARINE_CAMP_GRASS,
            new StructureSet(
                structureLookup.getOrThrow(HumanStructureKeys.MARINE_CAMP_GRASS),
                new RandomSpreadStructurePlacement(50, 30, RandomSpreadType.TRIANGULAR, 2031715575)
            )
        );

        registry.register(
            HumanStructureSetKeys.MOBILE_LAB,
            new StructureSet(
                structureLookup.getOrThrow(HumanStructureKeys.MOBILE_LAB),
                new RandomSpreadStructurePlacement(60, 25, RandomSpreadType.TRIANGULAR, 290743993)
            )
        );

        registry.register(
            HumanStructureSetKeys.MUNITIONS_OUTPOST,
            new StructureSet(
                structureLookup.getOrThrow(HumanStructureKeys.MUNITIONS_OUTPOST),
                new RandomSpreadStructurePlacement(80, 55, RandomSpreadType.TRIANGULAR, 893135114)
            )
        );

        registry.register(
            HumanStructureSetKeys.SUPPLY_OUTPOST_BADLANDS,
            new StructureSet(
                structureLookup.getOrThrow(HumanStructureKeys.SUPPLY_OUTPOST_BADLANDS),
                new RandomSpreadStructurePlacement(120, 75, RandomSpreadType.TRIANGULAR, 218145562)
            )
        );

        registry.register(
            HumanStructureSetKeys.SUPPLY_OUTPOST_DESERT,
            new StructureSet(
                structureLookup.getOrThrow(HumanStructureKeys.SUPPLY_OUTPOST_DESERT),
                new RandomSpreadStructurePlacement(120, 75, RandomSpreadType.TRIANGULAR, 643640484)
            )
        );
    }
}
