package com.human.common.gameplay.item;

import com.blib.api.common.tooltip.v1.TooltipUtil;
import com.human.common.gameplay.item.gun.GunConfig;
import com.human.common.gameplay.item.gun.GunHeat;
import com.human.common.gameplay.item.gun.animation.GunAnimationEvents;
import com.human.common.gameplay.item.gun.pipeline.GunShootContext;
import com.human.common.registry.init.HumanDataComponents;
import com.human.compatibility.HumanCommonItemTags;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class GunItem extends Item {

    protected static final int START_TICK_PROGRESS = Integer.MAX_VALUE;

    private final GunConfig gunConfig;

    public GunItem(GunConfig gunConfig) {
        super(
            new Item.Properties().stacksTo(1)
                .component(HumanDataComponents.IS_FIRING.get(), false)
                .component(HumanDataComponents.MUZZLE_FLASH_DURATION_IN_TICKS.get(), 0)
                .component(HumanDataComponents.GUN_ANIMATION_ID.get(), 0)
                .component(HumanDataComponents.GUN_ANIMATION_TYPE.get(), GunAnimationEvents.NONE)
                .durability(gunConfig.durability())
                .attributes(createAttributes())
        );
        this.gunConfig = gunConfig;
    }

    private static ItemAttributeModifiers createAttributes() {
        return ItemAttributeModifiers.builder()
            .add(
                Attributes.ATTACK_SPEED,
                new AttributeModifier(BASE_ATTACK_SPEED_ID, (float) -0.1, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND
            )
            .build();
    }

    protected void playUseAnimations(Entity shooter, ItemStack itemStack) {
        GunAnimationEvents.trigger(itemStack, GunAnimationEvents.SHOOT);
    }

    @Override
    public boolean isValidRepairItem(@NotNull ItemStack toRepair, ItemStack repairIngredient) {
        return repairIngredient.is(HumanCommonItemTags.INGOTS_STEEL);
    }

    @Override
    public int getEnchantmentValue() {
        return 1;
    }

    @Override
    public void releaseUsing(@NotNull ItemStack itemStack, @NotNull Level level, @NotNull LivingEntity livingEntity, int i) {
        var wasFiring = itemStack.getOrDefault(HumanDataComponents.IS_FIRING.get(), false);
        var fireModeConfig = gunConfig.getDefaultFireMode();
        var shootFinishSoundEvent = fireModeConfig.shootFinishSoundEvent();

        if (wasFiring && shootFinishSoundEvent != null) {
            level.playSound(null, livingEntity.blockPosition(), shootFinishSoundEvent.get(), SoundSource.PLAYERS);
        }

        itemStack.set(HumanDataComponents.IS_FIRING.get(), false);

        super.releaseUsing(itemStack, level, livingEntity, i);
    }

    @Override
    public void onUseTick(@NotNull Level level, @NotNull LivingEntity livingEntity, @NotNull ItemStack itemStack, int tickCountdown) {
        if (livingEntity instanceof Player) {
            return;
        }

        // Lack of server/client side check here is deliberate.

        var tickProgress = Math.abs(START_TICK_PROGRESS - tickCountdown);

        fire(level, livingEntity, itemStack, tickProgress);
    }

    public void fire(@NotNull Level level, @NotNull LivingEntity livingEntity, @NotNull ItemStack itemStack, int tickProgress) {
        GunShootContext.create(livingEntity, itemStack, tickProgress)
            .map(GunShootContext::shoot)
            .ifSome(result -> {
                switch (result) {
                    // No side effects to run for these results at the time of writing.
                    case COOLDOWN, DELAYED, FAILURE, RELOADING -> { /* NO-OP */ }
                    case SHOT -> {
                        playUseAnimations(livingEntity, itemStack);

                        itemStack.set(HumanDataComponents.IS_FIRING.get(), true);
                        itemStack.set(
                            HumanDataComponents.MUZZLE_FLASH_DURATION_IN_TICKS.get(),
                            gunConfig.getDefaultFireMode().muzzleFlashDurationInTicks()
                        );
                    }
                }
            });
    }

    @Override
    public int getUseDuration(@NotNull ItemStack itemStack, @NotNull LivingEntity livingEntity) {
        return START_TICK_PROGRESS;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(
        @NotNull Level level,
        @NotNull Player player,
        @NotNull InteractionHand interactionHand
    ) {
        return ItemUtils.startUsingInstantly(level, player, interactionHand);
    }

    @Override
    public void inventoryTick(
        @NotNull ItemStack itemStack,
        @NotNull Level level,
        @NotNull Entity entity,
        int slotId,
        boolean selected
    ) {
        // Server only: the rule is the server's, and stripping on the client would flicker the tooltip.
        if (!level.isClientSide) {
            com.human.common.gameplay.item.gun.GunEnchantmentControl.update(level);
            com.human.common.gameplay.item.gun.GunEnchantmentControl.sanitize(itemStack);
        }

        tickMuzzleFlash(itemStack, level);

        tickHeat(itemStack, level, entity, selected);

        super.inventoryTick(itemStack, level, entity, slotId, selected);
    }

    /**
     * Burns the muzzle flash down and drops the firing flag when it expires. Server only: both components are synced,
     * and a client counting its own copy down would race the server and miss corrections.
     */
    private void tickMuzzleFlash(ItemStack itemStack, Level level) {
        if (level.isClientSide) {
            return;
        }

        var muzzleFlashDurationInTicks = itemStack.getOrDefault(HumanDataComponents.MUZZLE_FLASH_DURATION_IN_TICKS.get(), 0);

        if (muzzleFlashDurationInTicks <= 0) {
            return;
        }

        var newMuzzleFlashDurationInTicks = muzzleFlashDurationInTicks - 1;

        itemStack.set(HumanDataComponents.MUZZLE_FLASH_DURATION_IN_TICKS.get(), newMuzzleFlashDurationInTicks);

        if (newMuzzleFlashDurationInTicks == 0) {
            itemStack.set(HumanDataComponents.IS_FIRING.get(), false);
        }
    }

    /**
     * Smoke and the overheat warning for a gun with a heat profile, only while selected. Cooling is not ticked here;
     * heat is computed from when it was set (GunHeat.getHeat).
     */
    private void tickHeat(ItemStack itemStack, Level level, Entity entity, boolean selected) {
        var heatProfile = gunConfig.heatProfile();

        if (heatProfile == null || level.isClientSide) {
            // Heat is server-owned; the client only reads the synced components to render with.
            return;
        }

        // No per-tick cooling write: heat is worked out from when it was set (GunHeat.getHeat).

        if (selected) {
            GunHeat.tickSmoke(entity, itemStack, heatProfile);
            GunHeat.tickWarning(entity, itemStack, heatProfile);
        }
    }

    public GunConfig getGunConfig() {
        return gunConfig;
    }

    /**
     * Whether guns refuse this enchantment right now: the gunEnchantmentControl game rule and its
     * {@code #avp_human:gun_blocked} list (see {@link com.human.common.gameplay.item.gun.GunEnchantmentControl}).
     */
    public static boolean isBlockedGunEnchantment(Holder<Enchantment> enchantment) {
        return com.human.common.gameplay.item.gun.GunEnchantmentControl.isBlocked(enchantment);
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack itemStack,
        @NotNull TooltipContext tooltipContext,
        @NotNull List<Component> list,
        @NotNull TooltipFlag tooltipFlag
    ) {
        super.appendHoverText(itemStack, tooltipContext, list, tooltipFlag);

        int currentAmmunition = itemStack.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0);
        var fireMode = gunConfig.getDefaultFireMode();
        var itemSupplier = gunConfig.ammunitionItemSupplier();

        // TODO:
        // TooltipUtils.appendLabel(
        // list,
        // "tooltip.avp.fire_mode",
        // Component.literal(fireMode.identifier() + " (" + fireMode.ammunitionData().consumedAmmunition() + " / Shot)")
        // );

        // The chem thrower has no single ammunition item: show the vapor that is loaded instead.
        if (gunConfig == com.human.common.gameplay.item.gun.GunData.CHEM_THROWER) {
            var vapor = com.human.common.gameplay.item.gun.chem.ChemThrowerReloading.onGun(itemStack);

            TooltipUtil.appendLabel(
                list,
                "tooltip.avp.ammunition_type",
                vapor == null
                    ? Component.translatable("tooltip.avp_human.chem_thrower.unloaded")
                    : Component.translatable(vapor.tank().getDescriptionId())
            );
        }

        if (itemSupplier != null) {
            var item = itemSupplier.get();

            TooltipUtil.appendLabel(
                list,
                "tooltip.avp.ammunition_type",
                Component.translatable(item.asItem().getDescriptionId())
            );
        }

        // Old Painless has a real drum now, so it shows its ammunition like every other gun.
        TooltipUtil.appendLabel(
            list,
            "tooltip.avp.ammunition",
            Component.literal(currentAmmunition + " / " + gunConfig.maximumAmmunition())
        );

        TooltipUtil.appendLabel(
            list,
            "tooltip.avp.damage",
            Component.literal(ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(fireMode.damage()))
        );
        TooltipUtil.appendLabel(
            list,
            "tooltip.avp.knockback",
            Component.literal(ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(fireMode.knockback()))
        );
        TooltipUtil.appendLabel(
            list,
            "tooltip.avp.fire_rate",
            Component.literal(
                ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(fireMode.cooldownInTicks() / 20D) + " / Sec"
            )
        );
    }
}
