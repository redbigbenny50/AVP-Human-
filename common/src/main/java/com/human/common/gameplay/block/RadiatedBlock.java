package com.human.common.gameplay.block;

import com.human.common.gameplay.radiation.PlayerPlacedRadioactiveData;
import com.human.common.model.RadiationExposure;
import com.human.common.registry.init.HumanGameRules;
import com.human.common.registry.init.block.CoreBlocks;
import com.human.util.HumanPredicates;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A block that irradiates whatever stands on it: autunite ore, autunite blocks, trinitite and uranium blocks. (All four
 * also irradiate players standing NEAR them, through the block scan in MixinLivingEntity_RadiationDamage.)
 * <p>
 * Nov 4 - [stated] with the radioactiveItems game rule off, PLAYER-PLACED radioactive blocks give no radiation, while
 * natural ore and nuke trinitite still do. {@link #isSilenced} is that one rule, used by both routes.
 * </p>
 */
public class RadiatedBlock extends Block {

    public RadiatedBlock(Properties properties) {
        super(properties);
    }

    /**
     * Nov 4 - true when this radioactive block gives no radiation: the radioactiveItems rule is off AND a player placed
     * it. Uranium and autunite BLOCKS never generate and no nuke makes them, so every one is player-placed (including
     * ones placed before this existed). Autunite ore and trinitite also occur naturally, so for those only positions a
     * player placed them at count ({@link PlayerPlacedRadioactiveData}).
     */
    public static boolean isSilenced(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getGameRules().getBoolean(HumanGameRules.RADIOACTIVE_ITEMS)) {
            return false;
        }

        if (state.is(CoreBlocks.URANIUM_BLOCK.get()) || state.is(CoreBlocks.AUTUNITE_BLOCK.get())) {
            return true;
        }

        return PlayerPlacedRadioactiveData.getOrCreate(level).contains(pos);
    }

    @Override
    public void stepOn(@NotNull Level level, @NotNull BlockPos blockPos, @NotNull BlockState blockState, @NotNull Entity entity) {
        if (
            HumanPredicates.canBeIrradiated(entity)
                && entity instanceof LivingEntity livingEntity
                && !(level instanceof ServerLevel serverLevel && isSilenced(serverLevel, blockPos, blockState))
        ) {
            // Standing on the hot stuff marks exposure while contact lasts, at the same strength as irradiated
            // ground - step off and the level starts falling again.
            ((RadiationExposure) livingEntity).avp_human$markRadiationSource(2);
        }

        super.stepOn(level, blockPos, blockState, entity);
    }

    /**
     * Nov 4 - remembers where a player put autunite ore or trinitite down (the storage blocks need no record).
     * Vanilla's BlockItem.place calls this with the placing player (verified in the 1.21.1 bytecode).
     */
    @Override
    public void setPlacedBy(
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState state,
        @Nullable LivingEntity placer,
        @NotNull ItemStack stack
    ) {
        super.setPlacedBy(level, pos, state, placer, stack);

        if (
            level instanceof ServerLevel serverLevel
                && placer instanceof Player
                && !state.is(CoreBlocks.URANIUM_BLOCK.get())
                && !state.is(CoreBlocks.AUTUNITE_BLOCK.get())
        ) {
            PlayerPlacedRadioactiveData.getOrCreate(serverLevel).record(pos);
        }
    }

    /** Nov 4 - forgets a placed position the moment its block is gone, so nothing natural can later inherit it. */
    @Override
    protected void onRemove(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState newState,
        boolean movedByPiston
    ) {
        if (level instanceof ServerLevel serverLevel && !state.is(newState.getBlock())) {
            PlayerPlacedRadioactiveData.getOrCreate(serverLevel).forget(pos);
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
