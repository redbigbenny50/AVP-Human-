package com.human.common.gameplay.item.gun;

import com.human.common.registry.init.HumanGameRules;
import com.human.common.registry.tag.HumanEnchantmentTags;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

/**
 * [stated] Nov 26 - the gunEnchantmentControl game rule: "Its on by default and uses a json list what it does is block
 * enchantments on that list from applying to guns. Now if its off infinity and mending are not allowed on the same
 * weapon like vanilla bow rules."
 * <ul>
 * <li><b>ON</b> (default): every enchantment in {@code #avp_human:gun_blocked} - Infinity and Mending out of the box,
 * editable by data pack - is refused by guns at the anvil and enchanting table, and taken off any gun that has
 * one.</li>
 * <li><b>OFF</b>: guns take Infinity and Mending, but not both together. Vanilla already keeps them apart (Infinity's
 * exclusive set is {@code #minecraft:exclusive_set/bow}, which holds Mending), so the anvil and enchanting table never
 * combine them; a gun that gets both some other way (a command, another mod) loses Infinity and keeps Mending.</li>
 * </ul>
 * <p>
 * WHY A REMEMBERED VALUE. An item's "can this take that enchantment" check is given no world, so it cannot read a game
 * rule. The server copies the rule here whenever a gun ticks in a player's inventory, which is constantly while anyone
 * carries one. Until the first tick it is ON, the safe default. On a dedicated server the player's own game never
 * learns the rule, so the anvil preview there may hide a combination the server then allows; the server decides the
 * real result, and the tooltip strip runs on the server only so nothing flickers.
 * </p>
 */
public final class GunEnchantmentControl {

    private static volatile boolean on = true;

    private GunEnchantmentControl() {}

    /** Copies the rule from a server level. Called as guns tick server-side. */
    public static void update(Level level) {
        if (!level.isClientSide) {
            on = level.getGameRules().getBoolean(HumanGameRules.GUN_ENCHANTMENT_CONTROL);
        }
    }

    /** Whether the rule is currently on (as last read from the server). */
    public static boolean isOn() {
        return on;
    }

    /** Whether guns refuse this enchantment right now. */
    public static boolean isBlocked(Holder<Enchantment> enchantment) {
        return on && enchantment.is(HumanEnchantmentTags.GUN_BLOCKED);
    }

    /**
     * Takes off what the rule does not allow: ON, everything in the blocked list; OFF, Infinity when Mending is also on
     * the gun. Writes nothing when the gun is already fine.
     */
    public static void sanitize(ItemStack itemStack) {
        var enchantments = itemStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);

        if (enchantments.isEmpty()) {
            return;
        }

        // Dec 1 - this runs every tick for every gun in every inventory (GunItem.inventoryTick), so it looks before
        // it copies: the copy below is only made when something actually has to come off.
        if (!needsSanitizing(enchantments)) {
            return;
        }

        var mutable = new ItemEnchantments.Mutable(enchantments);

        if (on) {
            mutable.removeIf(enchantment -> enchantment.is(HumanEnchantmentTags.GUN_BLOCKED));
        } else {
            var hasMending = false;
            var hasInfinity = false;

            for (var entry : enchantments.entrySet()) {
                hasMending |= entry.getKey().is(Enchantments.MENDING);
                hasInfinity |= entry.getKey().is(Enchantments.INFINITY);
            }

            if (hasMending && hasInfinity) {
                mutable.removeIf(enchantment -> enchantment.is(Enchantments.INFINITY));
            }
        }

        var sanitized = mutable.toImmutable();

        if (!sanitized.equals(enchantments)) {
            itemStack.set(DataComponents.ENCHANTMENTS, sanitized);
        }
    }

    /** Whether this gun's Infinity works now: it has the enchantment and the rule does not block it. */
    /** {@return whether {@link #sanitize} would remove anything} The same rules, read without copying. */
    private static boolean needsSanitizing(ItemEnchantments enchantments) {
        var hasMending = false;
        var hasInfinity = false;

        for (var entry : enchantments.entrySet()) {
            var enchantment = entry.getKey();

            if (on && enchantment.is(HumanEnchantmentTags.GUN_BLOCKED)) {
                return true;
            }

            hasMending |= enchantment.is(Enchantments.MENDING);
            hasInfinity |= enchantment.is(Enchantments.INFINITY);
        }

        return !on && hasMending && hasInfinity;
    }

    public static boolean hasWorkingInfinity(Level level, ItemStack itemStack) {
        update(level);

        var enchantments = itemStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);

        for (var entry : enchantments.entrySet()) {
            if (entry.getKey().is(Enchantments.INFINITY)) {
                return !isBlocked(entry.getKey());
            }
        }

        return false;
    }
}
