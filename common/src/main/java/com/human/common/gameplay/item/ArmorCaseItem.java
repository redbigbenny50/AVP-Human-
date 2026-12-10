package com.human.common.gameplay.item;

import com.blib.api.common.tooltip.v1.TooltipCategoryType;
import com.blib.api.common.tooltip.v1.TooltipHintBuilder;
import com.human.common.data.HumanAdvancements;
import com.human.common.data.HumanTooltipTranslationKeys;
import com.human.common.gameplay.component.ArmorCaseContainerContents;
import com.human.common.gameplay.menu.armor_case.ArmorCaseMenu;
import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.stream.Stream;

public class ArmorCaseItem extends Item {

    private static final List<Component> TOOLTIP_COMPONENTS = new TooltipHintBuilder()
        .addCategory(TooltipCategoryType.WHEN_USED)
        .addPositiveEffect(HumanTooltipTranslationKeys.EFFECT_AUTO_EQUIP_ARMOR_SET)
        .addCategory(TooltipCategoryType.WHEN_USED_ON_ARMOR_STAND)
        .addPositiveEffect(HumanTooltipTranslationKeys.EFFECT_AUTO_EQUIP_ARMOR_STAND_ARMOR_SET)
        .build();

    private static final MenuProvider PROVIDER = new MenuProvider() {

        @Override
        public @NotNull Component getDisplayName() {
            return Component.empty();
        }

        @Override
        public @NotNull AbstractContainerMenu createMenu(int i, @NotNull Inventory inventory, @NotNull Player player) {
            return new ArmorCaseMenu(i, inventory);
        }
    };

    public ArmorCaseItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(Level level, @NotNull Player player, @NotNull InteractionHand interactionHand) {
        if (!level.isClientSide) {
            // TODO: Fix armor case menu.
            // if (player.isCrouching()) {
            // player.openMenu(PROVIDER);
            // } else {
            swapArmorSlots(player, player.getItemInHand(interactionHand));
            // }
        }

        return super.use(level, player, interactionHand);
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack itemStack,
        @NotNull TooltipContext tooltipContext,
        @NotNull List<Component> list,
        @NotNull TooltipFlag tooltipFlag
    ) {
        super.appendHoverText(itemStack, tooltipContext, list, tooltipFlag);
        list.addAll(TOOLTIP_COMPONENTS);

        var container = itemStack.getOrDefault(HumanDataComponents.ARMOR_CASE_CONTAINER.get(), ArmorCaseContainerContents.EMPTY);

        if (container.equals(ArmorCaseContainerContents.EMPTY)) {
            return;
        }

        list.add(CommonComponents.EMPTY);

        Stream.of(container.head(), container.chest(), container.legs(), container.feet())
            .filter(stack -> !stack.isEmpty())
            .forEach(stack -> list.add(stack.getHoverName().plainCopy().withStyle(ChatFormatting.GRAY)));
    }

    public static void swapArmorSlots(LivingEntity livingEntity, ItemStack itemStack) {
        swapArmorSlots(livingEntity, itemStack, slot -> false);
    }

    /**
     * Swaps the case's armour with what the entity wears, slot by slot. A slot is left alone (worn piece stays on, the
     * case keeps its piece) when {@code locked} says so (an armour stand's disabled slots), or when a player not in
     * creative wears a piece with Curse of Binding, as vanilla's armour slots refuse.
     */
    public static void swapArmorSlots(
        LivingEntity livingEntity,
        ItemStack itemStack,
        java.util.function.Predicate<EquipmentSlot> locked
    ) {
        var container = itemStack.getComponents()
            .getOrDefault(HumanDataComponents.ARMOR_CASE_CONTAINER.get(), ArmorCaseContainerContents.EMPTY);
        var slots = new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
        var slotNames = new String[] { "head", "chest", "legs", "feet" };
        var fromCase = new ItemStack[] { container.head(), container.chest(), container.legs(), container.feet() };
        var intoCase = new ItemStack[4];

        for (var i = 0; i < slots.length; i++) {
            var worn = livingEntity.getItemBySlot(slots[i]);
            var bound = livingEntity instanceof net.minecraft.world.entity.player.Player player
                && !player.isCreative()
                && net.minecraft.world.item.enchantment.EnchantmentHelper.has(
                    worn,
                    net.minecraft.world.item.enchantment.EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE
                );

            // A slot holding a removed mod's piece stays as it is: swapping would put the worn piece over it.
            if (bound || locked.test(slots[i]) || container.isUnread(slotNames[i])) {
                intoCase[i] = fromCase[i];
                continue;
            }

            livingEntity.setItemSlot(slots[i], fromCase[i]);
            intoCase[i] = worn;
        }

        var newContainer = container.withPieces(intoCase[0], intoCase[1], intoCase[2], intoCase[3]);

        if (
            livingEntity instanceof ServerPlayer serverPlayer
                && container.isFull()
                && newContainer.isFull()
        ) {
            HumanAdvancements.EQUIP_FULL_ARMOR_SET_WITH_ARMOR_CASE.grant(serverPlayer);
        }

        itemStack.set(HumanDataComponents.ARMOR_CASE_CONTAINER.get(), newContainer);
    }
}
