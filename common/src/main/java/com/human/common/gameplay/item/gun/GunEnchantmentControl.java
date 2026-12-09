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
 * Applies the gunEnchantmentControl game rule. ON (default): every enchantment in {@code #avp_human:gun_blocked}
 * (Infinity and Mending, editable by data pack) is refused by guns and removed from any gun that has one. OFF: guns
 * take Infinity and Mending but not both; one that gets both some other way loses Infinity.
 * <p>
 * The rule is copied here as guns tick server-side, because the item's enchantability check gets no world. Until then
 * it is ON. A dedicated-server client never learns it, so its anvil preview can differ; the server decides.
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

        // Runs every tick for every gun in every inventory (GunItem.inventoryTick), so it checks first and only copies
        // when something has to come off.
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
