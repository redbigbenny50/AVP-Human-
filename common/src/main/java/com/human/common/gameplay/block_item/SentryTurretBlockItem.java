package com.human.common.gameplay.block_item;

import com.blib.api.common.tooltip.v1.TooltipCategoryType;
import com.blib.api.common.tooltip.v1.TooltipHintBuilder;
import com.human.common.data.HumanTooltipTranslationKeys;
import com.human.common.registry.init.HumanBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class SentryTurretBlockItem extends BlockItem {

    /**
     * The two control lines matter: pick-up moved from plain right-click to sneak + right-click (plain right-click now
     * reports what the turret is waiting on), and the tooltip is the only way to discover that.
     */
    private static final List<Component> TOOLTIP_COMPONENTS = new TooltipHintBuilder()
        .addCategory(TooltipCategoryType.REQUIREMENTS)
        // Power, not redstone: a battery in its slot or a fuse panel.
        .addNegativeEffect("tooltip.avp_human.requires_sentry_power")
        .addNegativeEffect(HumanTooltipTranslationKeys.REQUIRES_NEARBY_AMMO_CHEST_WITH_AMMO)
        .addCategory(TooltipCategoryType.WHEN_PLACED_IN_WORLD)
        .addPositiveEffect("tooltip.avp_human.use.open_turret")
        .addPositiveEffect(HumanTooltipTranslationKeys.USE_PICK_UP_TURRET)
        .build();

    public SentryTurretBlockItem() {
        super(HumanBlocks.SENTRY_TURRET.get(), new Item.Properties());
    }

    /** Old turret stacks carry a random animation id that stops them stacking - see StackableModelBlockItem. */
    @Override
    public void inventoryTick(
        @NotNull ItemStack stack,
        @NotNull net.minecraft.world.level.Level level,
        @NotNull net.minecraft.world.entity.Entity entity,
        int slot,
        boolean selected
    ) {
        super.inventoryTick(stack, level, entity, slot, selected);
        StackableModelBlockItem.stripAnimationId(stack, level);
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        @NotNull TooltipContext context,
        @NotNull List<Component> tooltipComponents,
        @NotNull TooltipFlag tooltipFlag
    ) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.addAll(TOOLTIP_COMPONENTS);
    }
}
