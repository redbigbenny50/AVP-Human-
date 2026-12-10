package com.human.common.gameplay.block.entity.power.impl;

import com.human.common.gameplay.block.entity.power.PowerNodeBlockEntity;
import com.human.common.gameplay.block.power.HydroelectricGeneratorBlock;
import com.human.common.gameplay.block.power.PowerMode;
import com.human.common.gameplay.power.PowerNode;
import com.human.common.registry.init.HumanBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;

/**
 * A hydroelectric wheel: each block is a section, and sections along the axle turn together as one wheel (at most
 * {@value #MAX_SECTIONS}; the next starts a new wheel). A section's water is worth {@value #STRENGTH_FALLING} falling
 * onto it, {@value #STRENGTH_NEAR} near its source, {@value #STRENGTH_FAR} further out, 0 for the thinnest flow. The
 * wheel's level is the best strength scaled by its wet fraction (at least LOW if any is wet), and MAX only when every
 * section is falling-fed. Water pushing from both sides jams the whole wheel. Only the wheel's first section scans,
 * every {@value #SENSE_INTERVAL_TICKS} ticks, and writes the answer to the rest.
 */
public class HydroelectricGeneratorBlockEntity extends PowerNodeBlockEntity implements PowerNode.PowerProducer {

    /**
     * Per section, and sections add up: a ten-wide wheel at max is 2,560 FE/t. Deliberate, since a wheel that wide is a
     * dam that needs falling water along its whole length, and dry sections drag it down.
     */
    public static final long LOW_OUTPUT_PER_SECTION = 64;

    public static final long MED_OUTPUT_PER_SECTION = 128;

    public static final long MAX_OUTPUT_PER_SECTION = 256;

    public static final int STRENGTH_FALLING = 3;

    public static final int STRENGTH_NEAR = 2;

    public static final int STRENGTH_FAR = 1;

    /** Vanilla water: getAmount() 8 is a source, 7 is one block out, down to 1 for the thinnest edge. */
    private static final int AMOUNT_TWO_BLOCKS_OUT = 6;

    private static final int AMOUNT_WEAKEST = 1;

    private static final int SENSE_INTERVAL_TICKS = 40;

    /** Sanity bound on one wheel so a griefed line of thousands cannot make one scan expensive. */
    /**
     * Every 10th section starts a new wheel (see the index test in {@code serverTick}); capping alone would leave
     * sections past the cap that never scan or turn.
     */
    private static final int MAX_SECTIONS = 10;

    /** Bounds the backward walk so a malformed or enormous run cannot spin the scan out. */
    private static final int MAX_SCAN_BACK = 256;

    private long cachedOutput;

    private PowerMode cachedMode = PowerMode.OFF;

    /** -1 back, 0 stopped, +1 forward - the renderer reads this through the block state and its own neighbour walk. */
    private static final String NBT_SPIN = "spin";

    private int cachedSpin;

    public HydroelectricGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(HumanBlockEntityTypes.HYDROELECTRIC_GENERATOR.get(), pos, state);
    }

    @Override
    public void serverTick(Level level, BlockPos blockPos, BlockState blockState) {
        super.serverTick(level, blockPos, blockState);

        if (level.getGameTime() % SENSE_INTERVAL_TICKS != 0) {
            return;
        }

        var axle = axleAxis(blockState);

        if (axle == null) {
            return;
        }

        // Only a wheel start scans, then writes the result to its sections. A start is index 0, 10, 20... along the
        // run, not
        // just "nothing behind me", so an 11th block begins a second wheel instead of being stranded past the cap.
        if (!isWheelStart(level, blockPos, blockState, axle)) {
            return;
        }

        var sections = collectWheel(level, blockPos, blockState, axle);
        applyToWheel(level, sections, blockState);
    }

    /** The axle runs left-to-right across the face, so the wheel grows sideways from the block the player placed. */
    private static Direction axleAxis(BlockState blockState) {
        if (!blockState.hasProperty(HydroelectricGeneratorBlock.FACING)) {
            return null;
        }

        return blockState.getValue(HydroelectricGeneratorBlock.FACING).getClockWise();
    }

    /** Client only, for the renderer: when the end plates were last worked out, and the answers. Not saved. */
    public long platesCheckedAt = Long.MIN_VALUE;

    public boolean leftPlateJoined;

    public boolean rightPlateJoined;

    /** True when the neighbour is another section of the SAME wheel: same block, same facing. */
    public static boolean isSection(BlockGetter level, BlockPos pos, BlockState reference) {
        var state = level.getBlockState(pos);

        return state.getBlock() == reference.getBlock()
            && state.hasProperty(HydroelectricGeneratorBlock.FACING)
            && state.getValue(HydroelectricGeneratorBlock.FACING) == reference.getValue(HydroelectricGeneratorBlock.FACING);
    }

    /**
     * True when this section begins a wheel: index 0, 10, 20... along the run. The renderer uses this too, so the side
     * plates close a wheel at the same seams the tick treats as boundaries.
     */
    public static boolean isWheelStart(Level level, BlockPos pos, BlockState blockState, Direction axle) {
        return sectionsBehind(level, pos, blockState, axle.getOpposite()) % MAX_SECTIONS == 0;
    }

    /** How many sections sit behind this one along the axle, bounded by {@link #MAX_SCAN_BACK}. */
    private static int sectionsBehind(Level level, BlockPos pos, BlockState blockState, Direction back) {
        var count = 0;
        var cursor = pos.relative(back);

        while (count < MAX_SCAN_BACK && isSection(level, cursor, blockState)) {
            count++;
            cursor = cursor.relative(back);
        }

        return count;
    }

    private static List<BlockPos> collectWheel(Level level, BlockPos first, BlockState blockState, Direction axle) {
        var sections = new ArrayList<BlockPos>();
        var cursor = first;

        while (sections.size() < MAX_SECTIONS && isSection(level, cursor, blockState)) {
            sections.add(cursor);
            cursor = cursor.relative(axle);
        }

        return sections;
    }

    private void applyToWheel(Level level, List<BlockPos> sections, BlockState blockState) {
        var facing = blockState.getValue(HydroelectricGeneratorBlock.FACING);
        var best = 0;
        var dry = 0;
        var allFalling = true;
        var jammed = false;
        var forward = 0;
        var backward = 0;

        for (var section : sections) {
            // Sample both rows the blades reach into (the wheel spans y -0.50..+1.50 about its hub), and the stronger
            // wins: with
            // the hub above the waterline every neighbour at hub level is air, and this keeps detection independent of
            // the model.
            var bladeBelow = section.below();
            var bladeAbove = section.above();

            // Water pouring down a face is a feed that flowStrength cannot see (it scores only the horizontal
            // component), so a
            // sheet falling against a face counts as the strongest feed, pushing the wheel away from that face.
            var frontFlow = Math.max(
                Math.max(
                    flowStrength(level, section.relative(facing), facing.getOpposite()),
                    Math.max(
                        flowStrength(level, bladeBelow.relative(facing), facing.getOpposite()),
                        flowStrength(level, bladeAbove.relative(facing), facing.getOpposite())
                    )
                ),
                Math.max(
                    fallingOnFace(level, section.relative(facing), bladeBelow.relative(facing)),
                    fallingOnFace(level, bladeAbove.relative(facing), bladeAbove.relative(facing))
                )
            );
            var backFlow = Math.max(
                Math.max(
                    flowStrength(level, section.relative(facing.getOpposite()), facing),
                    Math.max(
                        flowStrength(level, bladeBelow.relative(facing.getOpposite()), facing),
                        flowStrength(level, bladeAbove.relative(facing.getOpposite()), facing)
                    )
                ),
                Math.max(
                    fallingOnFace(level, section.relative(facing.getOpposite()), bladeBelow.relative(facing.getOpposite())),
                    fallingOnFace(level, bladeAbove.relative(facing.getOpposite()), bladeAbove.relative(facing.getOpposite()))
                )
            );
            // Falling water lands on the hub row from above, or runs down the blade row behind it.
            var falling = Math.max(fallingStrength(level, section), fallingStrength(level, bladeAbove));

            // Both sides pushing locks the axle: one jammed section stops every section.
            if (frontFlow > 0 && backFlow > 0) {
                jammed = true;
                break;
            }

            var strength = Math.max(falling, Math.max(frontFlow, backFlow));

            if (strength <= 0) {
                dry++;
                allFalling = false;
            } else if (strength < STRENGTH_FALLING) {
                allFalling = false;
            }

            best = Math.max(best, strength);

            if (frontFlow > 0) {
                forward++;
            } else if (backFlow > 0) {
                backward++;
            }
        }

        // Dry sections cost a proportion, not a count: the wet fraction scales the level, so a long partly-fed wheel (a
        // dam)
        // turns weakly rather than not at all. A fully fed wheel is unchanged.
        var wet = sections.size() - dry;
        var level3 = 0;

        if (!jammed && wet > 0) {
            var scaled = (best * wet) / (float) sections.size();

            // Any wet section at all is worth at least LOW - a wheel visibly taking water should never read OFF.
            level3 = Math.max(STRENGTH_FAR, Math.min(STRENGTH_FALLING, Math.round(scaled)));
        }

        // Only a wheel whose every section is falling-fed spins at max; anything short of that caps at med.
        if (level3 >= STRENGTH_FALLING && !allFalling) {
            level3 = STRENGTH_NEAR;
        }

        var mode = switch (level3) {
            case 3 -> PowerMode.MAX;
            case 2 -> PowerMode.MED;
            case 1 -> PowerMode.LOW;
            default -> PowerMode.OFF;
        };

        // Falling water turns the wheel the way the nearest flow does; with none, the majority side wins.
        var spin = mode == PowerMode.OFF ? 0 : (backward > forward ? -1 : 1);

        for (var section : sections) {
            if (!(level.getBlockEntity(section) instanceof HydroelectricGeneratorBlockEntity blockEntity)) {
                continue;
            }

            // Saved so it rides the update tag PowerNodeBlockEntity publishes: the renderer on the client needs the
            // direction, and
            // unlike the power mode it is not part of the block state.
            var spinChanged = blockEntity.cachedSpin != spin;

            blockEntity.cachedMode = mode;
            blockEntity.cachedSpin = spin;

            if (spinChanged) {
                blockEntity.setChanged();
                level.sendBlockUpdated(section, level.getBlockState(section), level.getBlockState(section), 3);
            }
            blockEntity.cachedOutput = switch (mode) {
                case OFF -> 0;
                case LOW -> LOW_OUTPUT_PER_SECTION;
                case MED -> MED_OUTPUT_PER_SECTION;
                case MAX -> MAX_OUTPUT_PER_SECTION;
            };

            var state = level.getBlockState(section);

            if (state.hasProperty(PowerMode.PROPERTY) && state.getValue(PowerMode.PROPERTY) != mode) {
                level.setBlock(section, state.setValue(PowerMode.PROPERTY, mode), 3);
            }
        }
    }

    /**
     * Water falling onto the wheel from above. Only water actually moving down ({@link #isFalling}) counts; a still
     * source on the hub or a sheet running across the tops turns nothing.
     */
    private static int fallingStrength(Level level, BlockPos section) {
        return isFalling(level, section.above()) ? STRENGTH_FALLING : 0;
    }

    /**
     * Flow arriving at one side of the wheel. Only water actually MOVING toward the blades counts - a still pool or a
     * flow running parallel to the face turns nothing.
     */
    /**
     * Water falling down one of the wheel's faces, at the hub row or the blade row. Tested on the Y component, which
     * {@link #flowStrength} ignores; a still source against the face is not a feed.
     */
    private static int fallingOnFace(Level level, BlockPos hubRow, BlockPos bladeRow) {
        return isFalling(level, hubRow) || isFalling(level, bladeRow) ? STRENGTH_FALLING : 0;
    }

    private static boolean isFalling(Level level, BlockPos pos) {
        var fluid = level.getFluidState(pos);

        if (!fluid.is(Fluids.WATER) && !fluid.is(Fluids.FLOWING_WATER)) {
            return false;
        }

        // Vanilla's FALLING flag first: FlowingFluid.getFlow only adds the downward component beside a solid face, so a
        // waterfall through open air would show none. FALLING is set on every block of a descending column.
        if (
            fluid.hasProperty(net.minecraft.world.level.material.FlowingFluid.FALLING)
                && fluid.getValue(net.minecraft.world.level.material.FlowingFluid.FALLING)
        ) {
            return true;
        }

        // Negative Y is downward. A still source returns ~0 here and scores nothing.
        return fluid.getFlow(level, pos).y < -1.0e-4;
    }

    private static int flowStrength(Level level, BlockPos pos, Direction towardWheel) {
        FluidState fluid = level.getFluidState(pos);

        if (!fluid.is(Fluids.WATER) && !fluid.is(Fluids.FLOWING_WATER)) {
            return 0;
        }

        var flow = fluid.getFlow(level, pos);

        if (flow.lengthSqr() < 1.0e-4) {
            return 0; // a still source block pressed against the wheel does nothing
        }

        var towards = flow.x * towardWheel.getStepX() + flow.z * towardWheel.getStepZ();

        if (towards <= 0) {
            return 0; // running past or away from the blades
        }

        var amount = fluid.getAmount();

        if (amount <= AMOUNT_WEAKEST) {
            return 0; // the last, thinnest flow block counts as nothing
        }

        return amount >= AMOUNT_TWO_BLOCKS_OUT ? STRENGTH_NEAR : STRENGTH_FAR;
    }

    /** -1 back, 0 stopped, +1 forward. */
    public int getSpin() {
        return cachedSpin;
    }

    /** Rides the update tag PowerNodeBlockEntity publishes, which is how the client learns the direction. */
    @Override
    protected void saveAdditional(
        net.minecraft.nbt.@org.jetbrains.annotations.NotNull CompoundTag tag,
        net.minecraft.core.HolderLookup.@org.jetbrains.annotations.NotNull Provider registries
    ) {
        super.saveAdditional(tag, registries);
        tag.putInt(NBT_SPIN, cachedSpin);
    }

    @Override
    protected void loadAdditional(
        net.minecraft.nbt.@org.jetbrains.annotations.NotNull CompoundTag tag,
        net.minecraft.core.HolderLookup.@org.jetbrains.annotations.NotNull Provider registries
    ) {
        super.loadAdditional(tag, registries);
        // Clamped: only -1, 0 and +1 are meaningful, and a pasted tag can hold anything.
        cachedSpin = Math.max(-1, Math.min(1, tag.getInt(NBT_SPIN)));
    }

    @Override
    public long getAvailablePower() {
        return level == null || level.isClientSide ? 0 : cachedOutput;
    }

    @Override
    public long extractPower(long maxAmount) {
        return maxAmount;
    }

    /** Cables connect left or right of its front. Cables, the grid walk and the wiring tool all read this one rule. */
    @Override
    public boolean canConnectOn(Direction direction) {
        var state = getBlockState();

        var facingProperty = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;

        if (!state.hasProperty(facingProperty)) {
            return direction.getAxis().isHorizontal();
        }

        var facing = state.getValue(facingProperty);
        return direction == facing.getClockWise() || direction == facing.getCounterClockWise();
    }
}
