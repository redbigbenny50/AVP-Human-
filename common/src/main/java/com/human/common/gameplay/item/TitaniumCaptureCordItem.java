package com.human.common.gameplay.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * The titanium capture cord: like a lead but stronger, and it works on all mobs, including hostiles and villagers.
 * It is how specimens are walked to a cryotank. Held with its own {@link CaptureCordTether}, not vanilla's leash, so a
 * snapped cord drops the cord, never a lead.
 */
public class TitaniumCaptureCordItem extends Item {

    /** Saved on a held mob. */
    public static final String CORD_TAG = "avp_human.capture_cord";

    /** How far the cord stretches before it snaps. */
    public static final double SNAP_DISTANCE = 16.0;

    public TitaniumCaptureCordItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(
        @NotNull ItemStack stack,
        @NotNull Player player,
        @NotNull LivingEntity target,
        @NotNull InteractionHand hand
    ) {
        return target instanceof Mob mob ? capture(stack, player, mob) : InteractionResult.PASS;
    }

    /**
     * Puts a mob on the cord. Called from {@code MixinMob_CaptureCordInteract} before the mob's own right-click (which
     * colonists, dogs and villagers consume), and from {@link #interactLivingEntity} as a fallback. Mobs in
     * {@code avp_human:capture_cord_blacklist} are refused.
     */
    public static InteractionResult capture(ItemStack stack, Player player, Mob mob) {
        // Already on a cord or a lead: leave it be. (Right-clicking the one you hold lets it go - see the Mob mixin.)
        if (!mob.isAlive() || mob.isLeashed() || CaptureCordTether.isHeld(mob)) {
            return InteractionResult.PASS;
        }

        if (mob.getType().is(com.human.common.registry.tag.HumanEntityTypeTags.CAPTURE_CORD_BLACKLIST)) {
            return InteractionResult.PASS;
        }

        // BLib's shared capture rules: only shackles catch a yautja unless it is shackled or frozen solid. The reason
        // shows above the hotbar; consumed so the mob's own right-click doesn't run instead.
        if (
            !com.blib.api.common.capture.v1.CaptureRules.allow(
                player,
                mob,
                com.blib.api.common.capture.v1.CaptureRules.TOOL_CAPTURE_CORD
            )
        ) {
            return InteractionResult.CONSUME;
        }

        if (!player.level().isClientSide) {
            // Any mob: canBeLeashed() refuses every Enemy and villagers, which the cord exists to get past.
            CaptureCordTether.attach(mob, player);
            stack.consume(1, player);
        }

        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}
