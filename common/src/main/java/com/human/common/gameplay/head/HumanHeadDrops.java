package com.human.common.gameplay.head;

import com.blib.api.common.dismemberment.v1.Dismemberable;
import com.blib.api.common.dismemberment.v1.LimbCategories;
import com.blib.api.common.dismemberment.v1.LimbDefinitionRegistry;
import com.human.common.gameplay.entity.living.human.AbstractHuman;
import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.init.HumanHeads;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Nov 29 - a human's head on death. [stated] "any human from the modules drops its head with its skin" by the "same
 * chance" as other heads, and "cooked it makes a skull" (the vanilla Skeleton Skull).
 * <p>
 * The rules are avp_predator's head rules, repeated here so avp_human needs no avp_predator code (see its
 * {@code TrophyHeads}): a player kill only (vanilla's own "killed by a player" flag); 2.5%, the wither skull rate, or
 * 30% on a melee kill with a Trophy Hunter sword or axe; none for an arena mob or a human already beheaded. Trophy
 * Hunter is avp_predator's enchantment, looked up by name: without avp_predator it simply never applies.
 * </p>
 */
public final class HumanHeadDrops {

    private static final ResourceKey<Enchantment> TROPHY_HUNTER = ResourceKey.create(
        Registries.ENCHANTMENT,
        ResourceLocation.fromNamespaceAndPath("avp_predator", "trophy_hunter")
    );

    private static final float BASE_CHANCE = 0.025F;

    private static final float TROPHY_HUNTER_CHANCE = 0.30F;

    /** avp_predator's tag on arena mobs (ArenaFights.MOB_TAG): they drop no heads. */
    private static final String ARENA_MOB_TAG = "avp_arena";

    private HumanHeadDrops() {}

    public static void dropHead(ServerLevel level, AbstractHuman human, DamageSource source, boolean killedByPlayer) {
        if (!killedByPlayer || human.getTags().contains(ARENA_MOB_TAG) || isBeheaded(human)) {
            return;
        }

        var chance = isTrophyHunterKill(level, source) ? TROPHY_HUNTER_CHANCE : BASE_CHANCE;

        if (human.getRandom().nextFloat() >= chance) {
            return;
        }

        var head = new ItemStack(HumanHeads.HUMAN_HEAD_ITEM.get());
        head.set(HumanDataComponents.HUMAN_HEAD_LOOK.get(), HumanHeadLook.of(human));
        human.spawnAtLocation(head);
    }

    /** Melee only: the player struck the blow itself, holding a Trophy Hunter weapon. */
    private static boolean isTrophyHunterKill(ServerLevel level, DamageSource source) {
        if (!(source.getEntity() instanceof Player player) || source.getDirectEntity() != player) {
            return false;
        }

        var holder = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(TROPHY_HUNTER);
        return holder.isPresent() && EnchantmentHelper.getItemEnchantmentLevel(holder.get(), player.getMainHandItem()) > 0;
    }

    /** A head already cut off (BLib dismemberment) is not dropped a second time. */
    private static boolean isBeheaded(AbstractHuman human) {
        if (!(human instanceof Dismemberable dismemberable)) {
            return false;
        }

        var manager = dismemberable.getDismembermentManager();

        if (manager == null || !manager.hasAnyDetached()) {
            return false;
        }

        for (var limbId : manager.getDetachedLimbIds()) {
            if (limbId.getPath().endsWith("_head")) {
                return true;
            }
        }

        for (var definition : LimbDefinitionRegistry.getDefinitions(human.getType())) {
            if (definition.category().equals(LimbCategories.HEAD) && manager.isDetached(definition)) {
                return true;
            }
        }

        return false;
    }
}
