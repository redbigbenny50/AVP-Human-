package com.human.common.gameplay.vapor;

import com.blib.api.common.block.v1.BlockBreakProgressManager;
import com.human.common.gameplay.acid.AcidKind;
import com.human.common.gameplay.acid.AcidLiquidBlock;
import com.human.common.gameplay.distributor.DistributorRoom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a vapor does to blocks; only the chem thrower's blast and cloud call this, never the distributor's fog. Each
 * vapor acts like its liquid: CRYO freezes water and lava and puts out fires, INFERNIUM sets fires (obeys doFireTick),
 * the acids eat blocks at their own bite (NETHER ACIDIUM also burns), and IRRADIUM freezes like cryo and otherwise
 * eats, leaving blue ice. Each sampled open point touches one random neighbour with a chance equal to the vapor's
 * strength there, so it costs a handful of block reads a tick and never loads a chunk.
 */
public final class VaporBlockEffects {

    /** Points sampled per tick of the blast. Raising it melts and burns faster. */
    public static final int BLAST_SAMPLES_PER_TICK = 4;

    /** Points sampled each time the lingering cloud acts (every 5 ticks). */
    public static final int CLOUD_SAMPLES = 2;

    /** Chance a touch of infernium sets the spot alight, at full strength. */
    private static final float INFERNIUM_IGNITE_CHANCE = 0.5F;

    private static final Direction[] DIRECTIONS = Direction.values();

    private static final TagKey<Block> ACID_RESISTANT_3X = TagKey.create(
        Registries.BLOCK,
        ResourceLocation.fromNamespaceAndPath("avp_human", "acid_resistant_3x")
    );

    private static final float ACID_RESISTANT_3X_FACTOR = 3.0F;

    private static final ResourceLocation BURN_SOUND = ResourceLocation.fromNamespaceAndPath("avp_alien", "block.acid.burn");

    private VaporBlockEffects() {}

    /**
     * One touch: the vapor at {@code cell} (an open block inside it) touching a random neighbour.
     *
     * @param strength 0-1 - the vapor's strength at that point; the touch lands with that chance
     */
    public static void touch(ServerLevel level, VaporKind kind, BlockPos cell, float strength, RandomSource random) {
        touch(level, kind, cell, strength, random, 1.0F);
    }

    /**
     * As above, with the chem thrower's POWER potency (25% a level): the acids eat that much faster and infernium
     * catches that much more readily.
     */
    public static void touch(ServerLevel level, VaporKind kind, BlockPos cell, float strength, RandomSource random, float potency) {
        if (strength <= 0.0F || random.nextFloat() >= strength || !level.isLoaded(cell)) {
            return;
        }

        var cellState = level.getBlockState(cell);

        // The vapor only sits in open space.
        if (!DistributorRoom.isOpen(level, cell, cellState)) {
            return;
        }

        var touched = cell.relative(DIRECTIONS[random.nextInt(DIRECTIONS.length)]);

        if (!level.isLoaded(touched)) {
            return;
        }

        var touchedState = level.getBlockState(touched);

        switch (kind) {
            case CRYO -> {
                if (!freezeFluid(level, cell, cellState) && !freezeFluid(level, touched, touchedState)) {
                    extinguish(level, cell, cellState, touched, touchedState);
                }
            }
            case INFERNIUM -> {
                // Infernium is a burning source: resin it reaches burns to basalt, in its own shape.
                if (!com.human.compatibility.avp_alien.HumanResinConversion.burn(level, touched, touchedState)) {
                    ignite(level, cell, cellState, touchedState, random, potency);
                }
            }
            case ACIDIUM -> bite(level, AcidKind.XENO, cell, touched, touchedState, random, potency);
            case NETHER_ACIDIUM -> bite(level, AcidKind.NETHER, cell, touched, touchedState, random, potency);
            case IRRADIUM -> {
                // Whatever freezing cryo does irradium does too, and it still eats like the acid it is.
                if (!freezeFluid(level, cell, cellState) && !freezeFluid(level, touched, touchedState)) {
                    bite(level, AcidKind.IRRADIATED, cell, touched, touchedState, random, potency);
                }
            }
        }
    }

    /**
     * The freeze: still lava to obsidian, flowing lava to cobblestone, still water to ice (moving water is left, as
     * Frost Walker leaves it). Shared with the irradiated acid liquid. Server side; never loads a chunk.
     *
     * @return whether it froze something
     */
    public static boolean freezeFluid(ServerLevel level, BlockPos pos, BlockState state) {
        // avp_human's cold freezes nether resin to netherrack, in its own shape, like powder snow.
        if (com.human.compatibility.avp_alien.HumanResinConversion.freeze(level, pos, state)) {
            return true;
        }

        Block result = null;

        if (state.is(Blocks.WATER) && state.getFluidState().isSource()) {
            result = Blocks.ICE;
        } else if (state.is(Blocks.LAVA)) {
            result = state.getFluidState().isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE;
        }

        if (result == null) {
            return false;
        }

        level.setBlockAndUpdate(pos, result.defaultBlockState());
        // Vanilla's fizz: the sound and smoke of lava meeting water.
        level.levelEvent(1501, pos, 0);
        return true;
    }

    /** Cryofluid puts fires out - the fire in the vapor, or the one it touches. */
    private static void extinguish(ServerLevel level, BlockPos cell, BlockState cellState, BlockPos touched, BlockState touchedState) {
        // Any fire, Burnt's included (HumanFire).
        if (com.human.common.util.HumanFire.isFire(cellState)) {
            level.removeBlock(cell, false);
        } else if (com.human.common.util.HumanFire.isFire(touchedState)) {
            level.removeBlock(touched, false);
        }
    }

    /**
     * Sets fire wherever fire could stand in the vapor, like a fire charge: on solid ground or beside anything
     * flammable, burning through grass and plants. On ground that can't burn the fire goes out by itself.
     */
    private static void ignite(
        ServerLevel level,
        BlockPos cell,
        BlockState cellState,
        BlockState touchedState,
        RandomSource random,
        float potency
    ) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) {
            return;
        }

        // Open air, or a plant the fire would burn straight through (grass, flowers, ferns, dead bushes).
        var burnable = cellState.isAir() || cellState.canBeReplaced() && cellState.getFluidState().isEmpty();

        if (!burnable || com.human.common.util.HumanFire.isFire(cellState)) {
            return;
        }

        if (random.nextFloat() >= Math.min(1.0F, INFERNIUM_IGNITE_CHANCE * potency)) {
            return;
        }

        var fire = BaseFireBlock.getState(level, cell);

        if (fire.canSurvive(level, cell)) {
            level.setBlockAndUpdate(cell, fire);
        }
    }

    /** The acid's bite (AcidLiquidBlock.bite), on the block the vapor touches. */
    private static void bite(
        ServerLevel level,
        AcidKind kind,
        BlockPos cell,
        BlockPos touched,
        BlockState target,
        RandomSource random,
        float potency
    ) {
        // Something solid, never a fluid, and something this strain can eat.
        if (target.isAir() || !target.getFluidState().isEmpty() || target.getCollisionShape(level, touched).isEmpty()) {
            return;
        }

        if (!kind.canEat(target)) {
            return;
        }

        var amount = AcidLiquidBlock.BITE_DAMAGE * potency;

        if (target.is(ACID_RESISTANT_3X)) {
            amount /= ACID_RESISTANT_3X_FACTOR;
        }

        var result = BlockBreakProgressManager.damage(level, touched, amount);

        if (result == BlockBreakProgressManager.Result.NOT_DAMAGED) {
            return;
        }

        if (result == BlockBreakProgressManager.Result.DAMAGED && kind == AcidKind.NETHER && level.getBlockState(cell).isAir()) {
            var fire = BaseFireBlock.getState(level, cell);

            if (fire.canSurvive(level, cell)) {
                level.setBlockAndUpdate(cell, fire);
            }
        }

        if (result == BlockBreakProgressManager.Result.DESTROYED && kind == AcidKind.IRRADIATED) {
            var remains = AcidKind.frozenRemains(target);

            if (remains != null && level.getBlockState(touched).isAir()) {
                level.setBlockAndUpdate(touched, remains);
            }
        }

        if (random.nextInt(10) == 0) {
            BuiltInRegistries.SOUND_EVENT.getOptional(BURN_SOUND)
                .ifPresent(sound -> level.playSound(null, cell, sound, SoundSource.BLOCKS, 1.0F, 1.0F));
        }
    }
}
