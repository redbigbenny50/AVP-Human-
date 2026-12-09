package com.human.mixin.client;

import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.human.common.gameplay.item.GunItem;
import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.init.item.HumanGunItems;
import com.human.common.util.AmmunitionIndicatorUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class MixinPlayerEntity_LowAmmunitionIndicator extends LivingEntity {

    @Unique
    private long lastUpdateTimeMillis = 0L;

    @Unique
    private AmmunitionIndicatorUtil.DisplayState currentDisplayState = AmmunitionIndicatorUtil.DisplayState.NOTHING;

    protected MixinPlayerEntity_LowAmmunitionIndicator(EntityType<? extends LivingEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = { "tick" }, at = { @At("HEAD") })
    public void tellPlayer(CallbackInfo ci) {
        var self = Player.class.cast(this);
        var mainHandItem = self.getMainHandItem();

        if (
            // Don't try to show ammo indicator server-side.
            !self.level().isClientSide
                // Don't show ammo indicator for creative/spectator players.
                || BLibEntityPredicates.isInvulnerable(self)
                // Don't show ammo indicator if the player is not holding an item.
                || mainHandItem.isEmpty()
                // Don't show ammo indicator if the player is not holding a gun.
                || !(mainHandItem.getItem() instanceof GunItem gunItem)
                // Don't show ammo indicator for weapons that do not store ammunition in their item stack.
                || gunItem == HumanGunItems.OLD_PAINLESS.get()
        ) {
            return;
        }

        displayAmmunitionIndicator(gunItem, mainHandItem, self);
    }

    @Unique
    private void displayAmmunitionIndicator(GunItem gunItem, ItemStack mainHandItem, Player player) {
        int currentAmmunition = mainHandItem.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0);
        var maximumAmmunition = gunItem.getGunConfig().maximumAmmunition();

        // Store the current display state for comparison later on.
        var previousDisplayState = currentDisplayState;

        // Update the current display state based on the user's weapon's ammo state.
        setDisplayStateForAmmunitionState(currentAmmunition, maximumAmmunition);

        var currentTime = System.currentTimeMillis();
        var changed = currentDisplayState != previousDisplayState;
        // Update at once when the state changes. A warning is refreshed every second, since it fades; plenty of ammo
        // shows nothing, and re-sending that empty text would wipe other action-bar messages (overheat warnings).
        var shouldUpdate = changed
            || currentDisplayState != AmmunitionIndicatorUtil.DisplayState.NOTHING && currentTime - lastUpdateTimeMillis >= 1000L;

        if (!shouldUpdate) {
            return;
        }

        this.lastUpdateTimeMillis = currentTime;

        player.displayClientMessage(AmmunitionIndicatorUtil.DISPLAY_STATE_COMPONENT_MAP.get(currentDisplayState), true);
    }

    @Unique
    private void setDisplayStateForAmmunitionState(int currentAmmunition, int maximumAmmunition) {
        if (currentAmmunition == 0) {
            this.currentDisplayState = AmmunitionIndicatorUtil.DisplayState.NO_AMMUNITION;
        } else if (currentAmmunition < maximumAmmunition * 0.2) {
            this.currentDisplayState = AmmunitionIndicatorUtil.DisplayState.LOW_AMMUNITION;
        } else {
            this.currentDisplayState = AmmunitionIndicatorUtil.DisplayState.NOTHING;
        }
    }
}
