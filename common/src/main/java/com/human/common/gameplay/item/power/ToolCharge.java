package com.human.common.gameplay.item.power;

import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

/**
 * Charge for the powered hand tools - the wiring tool and the gene reader. [stated] Nov 13: "every 500 fe is a use and
 * they can charge up to 100k so thats 1/5 a charging station to fully charge and 200 uses."
 * <ul>
 * <li>{@value #CAPACITY} FE, {@value #USE_COST} FE a use: 200 uses from full.</li>
 * <li>Kept in {@link HumanDataComponents#STORED_POWER}, the component the batteries use. NO component means FULL
 * ([stated] "start full"): a freshly crafted or looted tool, and every tool already in a saved world, works at once.
 * Only a tool that has been used carries a number.</li>
 * <li>Recharged like a battery pack - the charging hub's plate or any mod's charger, through each loader's energy item
 * registration. It only ever TAKES power: no machine can drain a tool to run itself.</li>
 * <li>Free in creative ([stated] "free in creative"), like vanilla durability.</li>
 * <li>Out of charge, the tool says so above the hotbar and does nothing. It never breaks.</li>
 * </ul>
 * <p>
 * ⚠ Spend on the SERVER. The component syncs to the client, so a client-only effect (the resonator sphere) asks
 * {@link #canUse} with the same answer the server reached.
 * </p>
 */
public final class ToolCharge {

    public static final long CAPACITY = 100_000L;

    public static final long USE_COST = 500L;

    /** Same intake per tick as a battery pack. */
    public static final long MAX_TRANSFER = 5_000L;

    private ToolCharge() {}

    public static long getStored(ItemStack stack) {
        var stored = stack.get(HumanDataComponents.STORED_POWER.get());
        return stored == null ? CAPACITY : Mth.clamp(stored, 0L, CAPACITY);
    }

    public static void setStored(ItemStack stack, long amount) {
        stack.set(HumanDataComponents.STORED_POWER.get(), Mth.clamp(amount, 0L, CAPACITY));
    }

    public static long usesLeft(ItemStack stack) {
        return getStored(stack) / USE_COST;
    }

    /** Whether one use can be made now: creative, or enough charge for a use. */
    public static boolean canUse(Player player, ItemStack stack) {
        return player.getAbilities().instabuild || getStored(stack) >= USE_COST;
    }

    /**
     * Spends one use. Says so and returns false when there is not enough charge; creative spends nothing. Call it on
     * the server, once per action, only when the action goes ahead.
     */
    public static boolean tryUse(Player player, ItemStack stack) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        var stored = getStored(stack);
        if (stored < USE_COST) {
            sayEmpty(player);
            return false;
        }
        setStored(stack, stored - USE_COST);
        return true;
    }

    /** Checks without spending, saying so when the tool is flat. For a two-step action that pays on its second step. */
    public static boolean checkOrSay(Player player, ItemStack stack) {
        if (canUse(player, stack)) {
            return true;
        }
        sayEmpty(player);
        return false;
    }

    public static void sayEmpty(Player player) {
        player.displayClientMessage(Component.translatable("message.avp_human.tool.no_charge").withStyle(ChatFormatting.RED), true);
    }

    /** @return how much the tool took (or would take) - never more than offered or than it has room for */
    public static long receive(ItemStack stack, long amount, boolean simulate) {
        if (amount <= 0L || stack.isEmpty()) {
            return 0L;
        }
        var stored = getStored(stack);
        var moved = Math.min(Math.min(amount, MAX_TRANSFER), CAPACITY - stored);
        if (moved > 0L && !simulate) {
            setStored(stack, stored + moved);
        }
        return Math.max(0L, moved);
    }

    // ------------------------------------------------------------------------------------------------------------
    // The charge bar and tooltip, shared by both tools
    // ------------------------------------------------------------------------------------------------------------

    public static int barWidth(ItemStack stack) {
        return Math.round(13.0F * getStored(stack) / CAPACITY);
    }

    /** Green when full through yellow to red when empty, as the battery's bar. */
    public static int barColor(ItemStack stack) {
        return Mth.hsvToRgb((float) getStored(stack) / CAPACITY / 3.0F, 1.0F, 1.0F);
    }

    public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        tooltip.add(
            Component.translatable(
                "tooltip.avp_human.tool.charge",
                usesLeft(stack),
                String.format(Locale.ROOT, "%,d", getStored(stack)),
                String.format(Locale.ROOT, "%,d", CAPACITY)
            ).withStyle(ChatFormatting.GRAY)
        );
    }
}
