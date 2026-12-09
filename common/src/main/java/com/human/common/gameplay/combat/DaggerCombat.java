package com.human.common.gameplay.combat;

import com.human.common.registry.tag.HumanItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * The rules for fighting with a dagger, shared by the client's input handling and the server's resolution so the two
 * can never disagree about which hand is allowed to swing.
 */
public class DaggerCombat {

    /** Ceiling on a hand's recovery time, so a nonsensical attack-speed modifier cannot freeze a hand forever. */
    public static final float MAXIMUM_ATTACK_STRENGTH_DELAY_IN_TICKS = 40.0F;

    public static boolean isDagger(ItemStack itemStack) {
        return !itemStack.isEmpty() && itemStack.is(HumanItemTags.DAGGERS);
    }

    /** Whether the player holds a dagger in both hands, the only state that unlocks alternating attacks. */
    public static boolean isDualWielding(Player player) {
        return isDagger(player.getMainHandItem()) && isDagger(player.getOffhandItem());
    }

    /**
     * Whether a right-click with the off-hand dagger should stab. False while dual wielding: then both blades are
     * driven from the attack button. Right-click stabbing is for a player whose main hand holds a pickaxe or torch.
     */
    public static boolean canStabWithOffHand(Player player) {
        return isDagger(player.getOffhandItem()) && !isDualWielding(player);
    }

    /**
     * The attack damage the off-hand stack is worth, computed from the stack. Swapping hands and calling vanilla's
     * attack would use the main hand's damage, since held-item modifiers only apply once per tick. So the base
     * attribute is taken without held-item modifiers and the off-hand stack's own modifiers are applied by hand.
     */
    public static float computeOffHandAttackDamage(Player player) {
        var itemStack = player.getOffhandItem();
        var damage = player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        var modifiers = itemStack.getOrDefault(
            net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
            ItemAttributeModifiers.EMPTY
        );

        var addValue = 0.0;
        var multiplyBase = 0.0;
        var multiplyTotal = 1.0;

        for (var entry : modifiers.modifiers()) {
            if (!entry.attribute().equals(Attributes.ATTACK_DAMAGE) || !entry.slot().test(EquipmentSlot.MAINHAND)) {
                continue;
            }

            switch (entry.modifier().operation()) {
                case ADD_VALUE -> addValue += entry.modifier().amount();
                case ADD_MULTIPLIED_BASE -> multiplyBase += entry.modifier().amount();
                case ADD_MULTIPLIED_TOTAL -> multiplyTotal *= 1.0 + entry.modifier().amount();
            }
        }

        // Stacks declare their modifiers against MAINHAND (where a sword's live), so the slot test above asks for
        // MAINHAND even
        // for an off-hand swing; OFFHAND would match nothing.
        var total = (damage + addValue) * (1.0 + multiplyBase) * multiplyTotal;

        return (float) Math.max(0.0, total);
    }

    /** Whether the target is close enough for an off-hand stab, using the player's own attack reach. */
    public static boolean isWithinReach(Player player, LivingEntity target) {
        var reach = player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        // A little slack for the round trip: the client decided this a tick or two ago and the target has moved since.
        var allowedReach = reach + 1.0;

        return player.distanceToSqr(target) <= allowedReach * allowedReach;
    }

    private DaggerCombat() {
        throw new UnsupportedOperationException();
    }
}
