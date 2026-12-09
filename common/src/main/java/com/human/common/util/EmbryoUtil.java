package com.human.common.util;

import com.human.common.gameplay.entity.manager.GeneContainer;
import com.human.common.gameplay.gene.Genes;
import com.human.common.model.GeneCarrier;
import com.human.common.registry.GeneBonusDataRegistry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class EmbryoUtil {

    public static List<Entity> birthEmbryos(
        LivingEntity parentEntity,
        GeneContainer parentGeneContainer,
        Function<LivingEntity, @Nullable Entity> embryoFactory,
        int baseBirthCount
    ) {
        var embryoList = new ArrayList<Entity>();

        // baseBirthCount is the guaranteed minimum; the gene adds to it.
        var birthBonus = baseBirthCount + parentGeneContainer.getActiveGeneMap()
            .getValue(Genes.BONUS_EMBRYO_COUNT);
        var baseOffspring = (int) birthBonus;
        var fractionalChance = birthBonus - baseOffspring;

        for (int i = 0; i < baseOffspring; i++) {
            var embryo = embryoFactory.apply(parentEntity);

            if (embryo != null) {
                embryoList.add(embryo);
            }
        }

        // The fractional part is a chance of one more.
        if (parentEntity.getRandom().nextDouble() < fractionalChance) {
            var embryo = embryoFactory.apply(parentEntity);

            if (embryo != null) {
                embryoList.add(embryo);
            }
        }

        return embryoList;
    }

    /** Normal facehugger: the burster takes half of its host's stats. */
    public static final double HOST_SHARE_NORMAL = 0.5;

    /** Royal facehugger: the burster takes three quarters of its host's stats. */
    public static final double HOST_SHARE_ROYAL = 0.75;

    /**
     * How much of a host's inbreeding strain carries over as integrity loss: a normal burster takes half, a royal one a
     * quarter. Host strain 1.0 costs a normal burster -0.5 integrity.
     */
    public static final double HOST_STRAIN_SHARE_NORMAL = 0.5;

    public static final double HOST_STRAIN_SHARE_ROYAL = 0.25;

    public static void applyGenesToEmbryo(
        EntityType<?> parentType,
        GeneContainer parentGeneContainer,
        GeneCarrier offspring,
        boolean addBonusGenes
    ) {
        applyGenesToEmbryo(parentType, parentGeneContainer, offspring, addBonusGenes ? 1.0 : 0.0, null);
    }

    /**
     * Gives a host-born embryo its genes. The parasite line passes in full (dormant genes waking); the host passes
     * {@code hostShare} of its stats, species values plus any genes it carries. The host's integrity carries over
     * unscaled, but facehugging itself adds no integrity cost the way an injection does.
     */
    public static void applyGenesToEmbryo(
        EntityType<?> hostType,
        GeneContainer parentGeneContainer,
        GeneCarrier offspring,
        double hostShare,
        @Nullable GeneContainer hostGeneContainer
    ) {
        var offspringGeneContainer = offspring.getOrCreateGeneManager().getGeneContainer();

        parentGeneContainer.transfer(offspringGeneContainer, true);

        if (hostShare > 0.0) {
            addHostShare(hostType, offspringGeneContainer, hostShare, hostGeneContainer);
        }

        // Born Unstable or worse: a chance of a defect.
        var random = offspring instanceof Entity entity ? entity.getRandom() : net.minecraft.util.RandomSource.create();
        com.human.common.gameplay.gene.GeneDefects.rollAtBirth(offspringGeneContainer, random);
    }

    private static void addHostShare(
        EntityType<?> hostType,
        GeneContainer offspringGeneContainer,
        double hostShare,
        @Nullable GeneContainer hostGeneContainer
    ) {
        var integrityId = Genes.GENETIC_INTEGRITY.id();

        GeneBonusDataRegistry.getOrDefault(hostType)
            .forEach((key, value) -> {
                if (!key.resourceLocation().equals(integrityId)) {
                    offspringGeneContainer.getActiveGeneMap().add(key, value * hostShare);
                }
            });

        if (hostGeneContainer != null) {
            hostGeneContainer.getActiveGeneMap()
                .getBackingMap()
                .forEach((key, value) -> {
                    var isIntegrity = key.resourceLocation().equals(integrityId);
                    offspringGeneContainer.getActiveGeneMap().add(key, isIntegrity ? value : value * hostShare);
                });

            var strain = hostGeneContainer.getStrain();
            if (strain > 0) {
                var strainShare = hostShare >= HOST_SHARE_ROYAL ? HOST_STRAIN_SHARE_ROYAL : HOST_STRAIN_SHARE_NORMAL;
                offspringGeneContainer.getActiveGeneMap()
                    .add(integrityId, com.human.common.gameplay.gene.GeneOperationType.ADDITIVE, -strain * strainShare);
            }

            if (hostGeneContainer.isModified()) {
                offspringGeneContainer.setModified(true);
                offspringGeneContainer.setGeneration(
                    Math.max(offspringGeneContainer.getGeneration(), hostGeneContainer.getGeneration() + 1)
                );
            }
        }
    }
}
