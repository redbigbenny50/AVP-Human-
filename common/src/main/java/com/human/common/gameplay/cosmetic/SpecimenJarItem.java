package com.human.common.gameplay.cosmetic;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

/**
 * The specimen jar as an item (see {@link JarSpecimens}). Right-click a small mob with an empty jar to catch it; a full
 * jar is placed with the mob inside by a right-click, and sneak + right-click on a block releases the mob there.
 */
public class SpecimenJarItem extends BlockItem {

    public SpecimenJarItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(
        @NotNull ItemStack stack,
        @NotNull Player player,
        @NotNull LivingEntity target,
        @NotNull InteractionHand hand
    ) {
        if (JarSpecimens.fromItem(stack) != null || target instanceof Player || !target.isAlive()) {
            return InteractionResult.PASS;
        }

        if (!JarSpecimens.fits(target, player)) {
            if (!player.level().isClientSide) {
                player.displayClientMessage(Component.translatable("message.avp_human.cosmetic.jar_mob_refused"), true);
            }

            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }

        if (player.level() instanceof ServerLevel level) {
            var pos = target.blockPosition();
            var mob = JarSpecimens.capture(target);
            var filled = stack.copyWithCount(1);
            JarSpecimens.toItem(filled, mob);
            CosmeticBlock.giveInPlace(player, hand, stack, filled);
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
        }

        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        var stack = context.getItemInHand();
        var mob = JarSpecimens.fromItem(stack);
        var player = context.getPlayer();

        if (mob == null || player == null || !player.isSecondaryUseActive()) {
            return super.useOn(context);
        }

        if (context.getLevel() instanceof ServerLevel level) {
            var pos = context.getClickedPos().relative(context.getClickedFace());

            if (!JarSpecimens.release(level, mob, pos, context.getRotation() + 180.0F)) {
                // its mod is missing: it stays in the jar
                player.displayClientMessage(Component.translatable("message.avp_human.cosmetic.jar_mob_missing"), true);
                return InteractionResult.FAIL;
            }

            if (player.getAbilities().instabuild) {
                // creative keeps the full jar; nothing to change
            } else if (stack.getCount() <= 1) {
                JarSpecimens.toItem(stack, null);
            } else {
                var empty = stack.copyWithCount(1);
                JarSpecimens.toItem(empty, null);
                stack.shrink(1);

                if (!player.getInventory().add(empty)) {
                    player.drop(empty, false);
                }
            }

            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1.0F, 1.0F);
        }

        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }
}
