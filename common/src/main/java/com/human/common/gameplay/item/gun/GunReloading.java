package com.human.common.gameplay.item.gun;

import com.blib.api.common.enchantment.v1.EnchantmentUtil;
import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.blib.api.common.server.v1.ServerScheduler;
import com.human.common.gameplay.item.GunItem;
import com.human.common.gameplay.item.gun.animation.GunAnimationEvents;
import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.init.item.HumanBlockItems;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;

import java.time.Duration;
import java.util.Objects;

public class GunReloading {

    private static final String RELOAD_TOO_EARLY_KEY = "message.avp.reload_too_early";

    /** A magazine may be swapped once it is below this fraction of its capacity. */
    private static final float RELOAD_THRESHOLD = 0.10F;

    public static void reload(Player player) {
        if (player == null) {
            return;
        }

        var level = player.level();
        var itemStack = getHeldGunStack(player);
        var item = itemStack.getItem();

        if (!(item instanceof GunItem gunItem)) {
            return;
        }

        // The chem thrower takes five different tanks and remembers its vapor: its own reload.
        if (com.human.common.gameplay.item.gun.chem.ChemThrowerReloading.isChemThrower(gunItem)) {
            com.human.common.gameplay.item.gun.chem.ChemThrowerReloading.reload(player, itemStack);
            return;
        }

        var gunConfig = gunItem.getGunConfig();
        var maximumAmmunition = gunConfig.maximumAmmunition();

        int currentAmmunition = itemStack.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0);

        if (currentAmmunition >= maximumAmmunition) {
            return;
        }

        if (!canReloadYet(gunConfig, currentAmmunition, maximumAmmunition)) {
            player.displayClientMessage(Component.translatable(RELOAD_TOO_EARLY_KEY), true);

            return;
        }

        var ammunitionItemSupplier = gunConfig.ammunitionItemSupplier();

        if (ammunitionItemSupplier == null) {
            return;
        }

        var ammunitionItem = ammunitionItemSupplier.get();
        var reloadAmount = gunConfig.reloadAmount();
        var neededAmmunition = (int) Math.ceil((maximumAmmunition - currentAmmunition) / ((float) reloadAmount));

        var isPlayerImmortal = BLibEntityPredicates.isInvulnerable(player);
        // Infinity, as on a bow: carrying at least one of the gun's ammo is enough for a full reload, and nothing is
        // used up. Only while the gunEnchantmentControl rule allows it.
        var infinite = !isPlayerImmortal && GunEnchantmentControl.hasWorkingInfinity(level, itemStack)
            && consumeItemAmountFromInventory(player, ammunitionItem, 1, false) != ItemConsumptionResult.None.INSTANCE;
        // The result is how much was NOT consumed.
        var result = isPlayerImmortal || infinite
            ? ItemConsumptionResult.Full.INSTANCE
            : consumeItemAmountFromInventory(player, ammunitionItem, neededAmmunition, true);

        var ammunitionToRestore = switch (result) {
            case ItemConsumptionResult.Full full -> neededAmmunition;
            case ItemConsumptionResult.None none -> 0;
            // Partial: restore what was consumed (needed minus remaining).
            case ItemConsumptionResult.Partial partial -> neededAmmunition - partial.remainingAmount;
        };

        if (ammunitionToRestore == 0) {
            return;
        }

        GunAnimationEvents.trigger(itemStack, GunAnimationEvents.RELOAD);

        var fireModeConfig = gunConfig.getDefaultFireMode();
        var reloadStartSoundEvent = fireModeConfig.reloadStartSoundEvent();

        if (reloadStartSoundEvent != null) {
            level.playSound(null, player.blockPosition(), reloadStartSoundEvent.get(), SoundSource.PLAYERS);
        }

        // Not capped at maximumAmmunition: a whole-unit reload consumes the drum outright, so the rounds still in the
        // magazine carry over instead of being binned. Round-fed guns land exactly on the maximum anyway.
        itemStack.set(
            HumanDataComponents.AMMUNITION.get(),
            currentAmmunition + (ammunitionToRestore * reloadAmount)
        );

        if (!isPlayerImmortal) {
            var reloadTimeModifier = EnchantmentUtil.getLevel(level, itemStack, Enchantments.QUICK_CHARGE) * 0.2;
            var reloadTimeInTicks = (int) (gunConfig.reloadTimeInTicks() * (1 - reloadTimeModifier));

            player.getCooldowns().addCooldown(itemStack.getItem(), reloadTimeInTicks);

            ServerScheduler.schedule(() -> {
                var reloadFinishSoundEvent = fireModeConfig.reloadFinishSoundEvent();

                if (reloadFinishSoundEvent != null) {
                    var itemInHand = getHeldGunStack(player);

                    if (Objects.equals(itemStack, itemInHand)) {
                        level.playSound(null, player.blockPosition(), reloadFinishSoundEvent.get(), SoundSource.PLAYERS);
                    }
                }
            }, Duration.ofMillis(reloadTimeInTicks * 50L));
        }
    }

    private static ItemStack getHeldGunStack(Player player) {
        var usedItemHand = player.getUsedItemHand();
        var itemStack = player.getItemInHand(usedItemHand);

        if (itemStack.getItem() instanceof GunItem) {
            return itemStack;
        }

        return player.getItemInHand(InteractionHand.MAIN_HAND);
    }

    public static ItemConsumptionResult consumeItemAmountFromInventory(
        Player player,
        ItemLike ammunitionItem,
        int amountToConsume,
        boolean consume
    ) {
        var result = consumeItemAmountFromInventoryNoSync(player, ammunitionItem, amountToConsume, consume);

        if (result == ItemConsumptionResult.None.INSTANCE) {
            return result;
        }

        // Partial or full: the inventory changed and must sync.
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        return result;
    }

    private static ItemConsumptionResult consumeItemAmountFromInventoryNoSync(
        Player player,
        ItemLike ammunitionItem,
        int amountToConsume,
        boolean consume
    ) {
        var playerInventory = player.getInventory();
        var remainingAmountToConsume = amountToConsume;

        // Ammo chests first, before the player's loose ammunition.
        for (var playerItemStack : playerInventory.items) {
            if (!playerItemStack.is(HumanBlockItems.AMMO_CHEST.get())) {
                continue;
            }

            var result = consumeFromAmmoChestItem(playerItemStack, remainingAmountToConsume, ammunitionItem, consume);

            switch (result) {
                case ItemConsumptionResult.Full full -> {
                    return full;
                }
                case ItemConsumptionResult.Partial partial -> {
                    remainingAmountToConsume = partial.remainingAmount;
                }
                case ItemConsumptionResult.None none -> {}
            }
        }

        for (var playerItemStack : playerInventory.items) {
            if (!playerItemStack.is(ammunitionItem.asItem())) {
                continue;
            }

            var consumeCount = Math.min(playerItemStack.getCount(), remainingAmountToConsume);

            if (consume) {
                playerItemStack.shrink(consumeCount);
            }

            remainingAmountToConsume -= consumeCount;

            if (remainingAmountToConsume == 0) {
                return ItemConsumptionResult.Full.INSTANCE;
            }
        }

        if (remainingAmountToConsume == amountToConsume) {
            return ItemConsumptionResult.None.INSTANCE;
        }

        return new ItemConsumptionResult.Partial(remainingAmountToConsume);
    }

    private static ItemConsumptionResult consumeFromAmmoChestItem(
        ItemStack ammoChestStack,
        int amountToConsume,
        ItemLike ammunitionItem,
        boolean consume
    ) {
        var container = ammoChestStack.get(net.minecraft.core.component.DataComponents.CONTAINER);

        if (container == null || amountToConsume <= 0) {
            // Can't consume or nothing to consume.
            return ItemConsumptionResult.None.INSTANCE;
        }

        var remainingAmountToConsume = amountToConsume;

        // Edit a copy and set it back: the contents component is immutable, and shrinking its stacks in place left the
        // client's ammo-chest tooltip showing the old counts (the slot never re-synced).
        var items = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
        container.copyInto(items);

        for (var itemStack : items) {
            if (itemStack.isEmpty() || !itemStack.is(ammunitionItem.asItem())) {
                continue;
            }

            var consumeCount = Math.min(itemStack.getCount(), remainingAmountToConsume);

            if (consume) {
                itemStack.shrink(consumeCount);
            }

            remainingAmountToConsume -= consumeCount;

            if (remainingAmountToConsume == 0) {
                break;
            }
        }

        if (consume && remainingAmountToConsume != amountToConsume) {
            ammoChestStack.set(
                net.minecraft.core.component.DataComponents.CONTAINER,
                net.minecraft.world.item.component.ItemContainerContents.fromItems(items)
            );
        }

        return remainingAmountToConsume == 0
            ? ItemConsumptionResult.Full.INSTANCE
            : new ItemConsumptionResult.Partial(remainingAmountToConsume);
    }

    public sealed interface ItemConsumptionResult {

        enum None implements ItemConsumptionResult {
            INSTANCE
        }

        enum Full implements ItemConsumptionResult {
            INSTANCE
        }

        record Partial(int remainingAmount) implements ItemConsumptionResult {}
    }

    /**
     * Whether the magazine is empty enough to swap. Only for guns reloaded a whole unit at a time (a drum, a fuel
     * tank), so a tap after a short burst does not waste a whole drum. Round-fed guns always may.
     */
    private static boolean canReloadYet(GunConfig gunConfig, int currentAmmunition, int maximumAmmunition) {
        if (gunConfig.reloadAmount() < maximumAmmunition) {
            return true;
        }

        return currentAmmunition < maximumAmmunition * RELOAD_THRESHOLD;
    }
}
