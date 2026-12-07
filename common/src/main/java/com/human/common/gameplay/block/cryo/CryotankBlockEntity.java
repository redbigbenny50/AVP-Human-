package com.human.common.gameplay.block.cryo;

import com.human.common.registry.init.HumanBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One block of a cryotank. Every block knows its MASTER - the lowest corner of the tank it belongs to - and only the
 * master holds anything: the tank's size and the frozen specimen.
 * <h2>The specimen is data, not an entity</h2> [stated] Oct 1: the mob's AI is off while frozen, and it must survive
 * unloads, relogs and crashes with all its NBT - genes, effects, names and so on. So it is saved here exactly as the
 * game saves an entity to disk ({@code saveAsPassenger}), and nothing of it exists in the world until it is released. A
 * frozen specimen costs the server nothing per tick. The client gets a copy only to draw it.
 * <h2>The controller drives the thaw - and a tank no controller serves thaws on its own</h2> The controller bills a
 * tank and thaws it when power or cryofluid fail. 🚨 Oct 24 - [stated, relayed] "break the cryocontroller, the mob can
 * stay there forever without consuming energy nor cryo fluids." With the controller gone nothing billed the tank AND
 * nothing thawed it, so a specimen sat frozen for free forever. Now every controller marks the tanks it serves each
 * tick, and a tank holding a specimen that no controller has served for two seconds thaws exactly as if its power had
 * failed: the glass clears over a normal thaw and the specimen breaks out awake. The same catches a tank left past a
 * controller's size caps, or cut off from its controller by a broken conduit. A controller that comes back in time
 * stops it - its next tick resets the thaw, as it does after any power cut.
 */
public class CryotankBlockEntity extends BlockEntity implements com.human.common.gameplay.ship.ShipMoveAware, com.blib.api.common.block.v1.StructurePlacedBlockEntity {

    private static final String NBT_MASTER = "master";

    private static final String NBT_SIZE = "size";

    private static final String NBT_SPECIMEN = "specimen";

    private static final String NBT_SCALE = "scale";

    private static final String NBT_THAW = "thaw";

    private static final String NBT_DIMS = "dims";

    private @Nullable BlockPos master;

    /** Dec 7 - whether {@link #master} was read from its offset (true) or from an older save's world position. */
    private boolean masterFromOffset = true;

    /**
     * Whether this block has checked, once since it was loaded, that its master is really part of its tank. Not saved:
     * every load checks again. See {@link #hasStaleMaster()}.
     */
    private boolean placementChecked;

    private int sizeX = 1;

    private int sizeY = 1;

    private int sizeZ = 1;

    private @Nullable CompoundTag specimen;

    private float scale = 1.0F;

    /** The specimen's width and height at capture, so a re-formed tank can tell whether it still fits. */
    private float specimenWidth;

    private float specimenHeight;

    private int thawTicks;

    /**
     * [stated] Oct 3: how far the glass has frosted over, in ticks, out of {@link #thawTicksRequired()}. It rises while
     * the tank runs, follows the thaw down, and is 0 when empty - so frosting over and thawing clear both take exactly
     * a thaw's length.
     */
    private int frostTicks;

    /**
     * The controller that serves this tank. Two controllers on one conduit run would otherwise BOTH bill it and both
     * thaw it; the first to claim it keeps it until that controller is gone.
     */
    private @Nullable BlockPos owner;

    /** 1 = kept longest, 9 = first to go when power or batteries run short. [stated] Oct 2. */
    public static final int MIN_PRIORITY = 1;

    public static final int MAX_PRIORITY = 9;

    public static final int DEFAULT_PRIORITY = 5;

    private int priority = DEFAULT_PRIORITY;

    /**
     * [stated] Oct 2: an occupied tube is active; DEACTIVATING it from the controller starts the thaw, and when the
     * countdown ends the specimen is let out. Cleared when the tube empties.
     */
    private boolean deactivated;

    /** The last game tick a controller served this tank; never saved, so a loaded tank starts with a fresh grace. */
    private long lastServedTick = Long.MIN_VALUE;

    /** How long a tank with a specimen may go unserved before it starts thawing on its own: two seconds. */
    private static final int UNSERVED_GRACE_TICKS = 40;

    /** Where the controller that last served it stands; never saved, like the tick. */
    private @Nullable BlockPos lastServedBy;

    /** Called by the controller that serves this tank, every tick it does. */
    void markServed(long gameTime, BlockPos controller) {
        lastServedTick = gameTime;
        lastServedBy = controller.immutable();
    }

    /** Server tick for the master block: the unserved-tank thaw (see the class doc). Cheap when nothing is frozen. */
    public static void serverTick(
        net.minecraft.world.level.Level level,
        BlockPos pos,
        net.minecraft.world.level.block.state.BlockState state,
        CryotankBlockEntity tank
    ) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }

        // [stated] Nov 19 - a tank placed by a structure (Station G7's, with Penny in it) arrives with the master and
        // owner positions of the world it was saved in. Once per load, a block whose master is not inside its own tank
        // has the whole tank re-formed from the blocks as they stand - before anything below trusts isMaster().
        if (!tank.placementChecked) {
            tank.placementChecked = true;

            // Dec 7 - a tank turned by a structure re-forms; one turned or moved by anything else (WorldEdit, another
            // mod) is caught by its master not being a master of the same size any more.
            if (tank.structureReform) {
                tank.structureReform = false;
                tank.setChanged();
                CryotankFormation.reform(serverLevel, pos);
            } else if (tank.hasStaleMaster() || tank.hasBrokenMaster(serverLevel)) {
                CryotankFormation.repairStale(serverLevel, pos);
            }
        }

        if (!tank.isMaster() || !tank.hasSpecimen()) {
            return;
        }

        var now = level.getGameTime();

        if (tank.lastServedTick == Long.MIN_VALUE) {
            tank.lastServedTick = now;
            return;
        }

        if (now - tank.lastServedTick <= UNSERVED_GRACE_TICKS) {
            return;
        }

        // ⚠ Second pass, Oct 24: a controller in a chunk that is merely UNLOADED (the player standing at its edge) has
        // not
        // stopped serving - it is just not ticking. Thawing then would let a specimen break out because of where
        // someone
        // stood. Only a controller that is loaded and gone (broken, or no longer serving) lets the tank thaw.
        if (tank.lastServedBy != null && !level.isLoaded(tank.lastServedBy)) {
            tank.lastServedTick = now;
            return;
        }

        var ticks = tank.thawTicks + 1;
        var required = tank.thawTicksRequired();

        if (ticks < required) {
            tank.setThawTicks(ticks);
            tank.tickFrost();
            return;
        }

        if (CryoSpecimens.releaseFromTank(serverLevel, tank, null, true)) {
            tank.setSpecimen(null, 1.0F, 0.0F, 0.0F);
        } else {
            // A failed release (a UUID clash, a damaged save) is not retried every tick - each try builds an entity.
            tank.setThawTicks(Math.max(0, required - 100));
        }
    }

    /** The specimen's data sheet - see {@link SpecimenCard}. */
    private @Nullable CompoundTag card;

    public CryotankBlockEntity(BlockPos pos, BlockState state) {
        super(HumanBlockEntityTypes.CRYOTANK.get(), pos, state);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Shape
    // ------------------------------------------------------------------------------------------------------------

    /** The master's position; a block that has never been formed is its own master. */
    public BlockPos getMasterPos() {
        return master == null ? worldPosition : master;
    }

    public boolean isMaster() {
        return getMasterPos().equals(worldPosition);
    }

    /**
     * [stated] Oct 21 - moved with a ship. Its master moved with it (the whole tank goes), so it follows; the tube
     * controller that owns it follows if it came too, or lets go if it stayed behind.
     */
    @Override
    public void onShipMove(com.human.common.gameplay.ship.ShipMove move) {
        // Dec 7 - read back from offsets at the new spot: follow them from where this block was.
        if (master != null) {
            master = move.remapLoaded(worldPosition, master);
        }

        if (owner != null) {
            owner = move.remapLoaded(worldPosition, owner);
        }

        setChanged();
    }

    /**
     * After the whole batch: the master re-forms its tank from the blocks as they now stand - the specimen is carried
     * over by the re-form, and a tank that landed turned gets its master back on the corner the layout expects.
     */
    @Override
    public void afterShipMove(com.human.common.gameplay.ship.ShipMove move) {
        if (isMaster()) {
            CryotankFormation.reform(move.level(), worldPosition);
        }
    }

    public @Nullable BlockPos getOwner() {
        return owner;
    }

    void setOwner(@Nullable BlockPos owner) {
        if (!java.util.Objects.equals(this.owner, owner)) {
            this.owner = owner == null ? null : owner.immutable();
            setChanged();
        }
    }

    /**
     * @return true if anything changed. ⚠ The caller only re-sends a block whose shape changed: building a 15x15x15
     *         tank block by block re-forms the cluster on every placement, and re-sending all 3,375 blocks each time
     *         would be millions of packets.
     */
    boolean setShape(BlockPos master, int sizeX, int sizeY, int sizeZ) {
        if (master.equals(this.master) && sizeX == this.sizeX && sizeY == this.sizeY && sizeZ == this.sizeZ) {
            return false;
        }

        // A re-formed tank is a new tank: whichever controller reaches it first claims it again.
        this.owner = null;
        this.master = master.immutable();
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        return true;
    }

    /**
     * True when the saved master cannot be this block's master: a master is the tank's lowest corner, so this block
     * must lie inside the box that starts there and is the tank's size. A structure saves ABSOLUTE positions (vanilla
     * never moves block entity data with a template), so a tank placed anywhere but where it was built - or turned with
     * its structure - fails this. Pure arithmetic: never reads the world, so it is safe to ask with the old master far
     * away and unloaded.
     */
    boolean hasStaleMaster() {
        if (master == null) {
            return false;
        }

        var dx = worldPosition.getX() - master.getX();
        var dy = worldPosition.getY() - master.getY();
        var dz = worldPosition.getZ() - master.getZ();
        return dx < 0 || dy < 0 || dz < 0 || dx >= sizeX || dy >= sizeY || dz >= sizeZ;
    }

    /**
     * Dec 7 - true when the master this block points at is loaded but is not a cryotank master of this tank's size: the
     * tank was turned or moved by something that does not tell block entities (WorldEdit, another mod). A master in an
     * unloaded chunk is not judged.
     */
    boolean hasBrokenMaster(net.minecraft.server.level.ServerLevel level) {
        if (master == null || master.equals(worldPosition) || !level.isLoaded(master)) {
            return false;
        }

        return !(level.getBlockEntity(master) instanceof CryotankBlockEntity tank)
            || !tank.isMaster()
            || tank.sizeX != sizeX || tank.sizeY != sizeY || tank.sizeZ != sizeZ;
    }

    /** Dec 7 - waiting to be re-formed after a turned structure placed it. Saved, so it survives world generation. */
    private boolean structureReform;

    /**
     * Dec 7 - placed by a structure turned or mirrored: the links turn with it, and the tank re-forms on its first tick
     * (its master is on a corner the layout does not expect). A tank from a structure saved before links were offsets
     * is caught by the stale-master check as before.
     */
    @Override
    public void onStructurePlaced(net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rotation) {
        if (!com.human.common.gameplay.worldgen.structure.StructurePlacement.turns(mirror, rotation)) {
            return;
        }

        if (master != null && masterFromOffset) {
            master = com.human.common.gameplay.worldgen.structure.StructurePlacement.relink(worldPosition, master, true, mirror, rotation);
        }

        owner = null;
        structureReform = true;
        setChanged();
    }

    /** Makes this block its own master again, so a re-form finds the specimen it holds (see CryotankFormation). */
    void forgetStaleMaster() {
        master = null;
        owner = null;
        sizeX = 1;
        sizeY = 1;
        sizeZ = 1;
    }

    public int sizeX() {
        return sizeX;
    }

    public int sizeY() {
        return sizeY;
    }

    public int sizeZ() {
        return sizeZ;
    }

    public int blockCount() {
        return sizeX * sizeY * sizeZ;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Specimen
    // ------------------------------------------------------------------------------------------------------------

    public boolean hasSpecimen() {
        return specimen != null;
    }

    public @Nullable CompoundTag getSpecimen() {
        return specimen;
    }

    public float getScale() {
        return scale;
    }

    public float specimenWidth() {
        return specimenWidth;
    }

    public float specimenHeight() {
        return specimenHeight;
    }

    /**
     * Replaces the stored specimen's data and NOTHING else - [stated] Nov 13, a syringe draw from a frozen specimen
     * stores its new recovery time. Unlike {@link #setSpecimen} it keeps the frost, the thaw timer and the tank's
     * state, so sampling never makes the tank clear and re-frost.
     */
    void replaceSpecimenData(CompoundTag tag) {
        if (specimen != null) {
            specimen = tag;
            setChanged();
        }
    }

    /**
     * [stated] Nov 14 - turns the frozen specimen to face another way. Only its saved facing changes (the "Rotation" a
     * mob loads with), so it also comes out of the tank facing the new way. The frost, thaw timer and tank state are
     * kept, and the change is sent to clients so the tank redraws it.
     */
    void turnSpecimen(float degrees) {
        if (specimen == null) {
            return;
        }
        var tag = specimen.copy();
        var rotation = tag.getList("Rotation", net.minecraft.nbt.Tag.TAG_FLOAT);
        var yaw = rotation.size() >= 1 ? rotation.getFloat(0) : 0.0F;
        var turned = net.minecraft.util.Mth.wrapDegrees(yaw + degrees);
        var list = new net.minecraft.nbt.ListTag();
        list.add(net.minecraft.nbt.FloatTag.valueOf(turned));
        list.add(net.minecraft.nbt.FloatTag.valueOf(0.0F));
        tag.put("Rotation", list);
        specimen = tag;
        markUpdated();
    }

    void setSpecimen(@Nullable CompoundTag tag, float scale, float width, float height) {
        this.specimen = tag;
        this.scale = scale;
        this.specimenWidth = width;
        this.specimenHeight = height;
        this.thawTicks = 0;
        this.deactivated = false;

        if (tag == null) {
            this.card = null;
        }

        markUpdated();
        lightTank(tag != null);

        // A new specimen frosts over from clear; an empty tank is clear at once.
        frostTicks = 0;

        if (tag == null) {
            applyFrost(0);
        }
    }

    /**
     * One tick of frost, from the controller that keeps this tank. Running (a specimen, not deactivated, not thawing):
     * frosts over. Thawing - a deactivation, or power or cryofluid failing - the frost follows the thaw. Empty: clear.
     * ⚡ The blocks are only rewritten when the level STEPS (four levels), never every tick.
     */
    void tickFrost() {
        if (level == null || level.isClientSide || !isMaster()) {
            return;
        }

        var required = Math.max(1, thawTicksRequired());

        if (!hasSpecimen()) {
            frostTicks = 0;
        } else if (thawTicks > 0) {
            frostTicks = Math.min(frostTicks, Math.max(0, required - thawTicks));
        } else if (!deactivated && frostTicks < required) {
            frostTicks++;
        }

        applyFrost((int) Math.ceil(3.0 * frostTicks / required));
    }

    /** Sets every block of this tank to frost {@code frost} (0-3), only if it differs from what they show. */
    private void applyFrost(int frost) {
        if (level == null || level.isClientSide) {
            return;
        }

        var own = getBlockState();

        if (own.hasProperty(CryotankBlock.FROST) && own.getValue(CryotankBlock.FROST) == frost) {
            return;
        }

        var cursor = new BlockPos.MutableBlockPos();

        for (int x = 0; x < sizeX; x++) {
            for (int y = 0; y < sizeY; y++) {
                for (int z = 0; z < sizeZ; z++) {
                    cursor.set(worldPosition.getX() + x, worldPosition.getY() + y, worldPosition.getZ() + z);
                    var state = level.getBlockState(cursor);

                    if (state.getBlock() instanceof CryotankBlock && state.getValue(CryotankBlock.FROST) != frost) {
                        level.setBlock(
                            cursor,
                            state.setValue(CryotankBlock.FROST, frost),
                            net.minecraft.world.level.block.Block.UPDATE_CLIENTS
                        );
                    }
                }
            }
        }
    }

    /**
     * Lights every block of this tank while it holds a specimen, darkens it when it does not. Runs on this block - the
     * master, the tank's lowest corner - and walks the tank's box. ⚡ Only when a specimen goes in or out, never per
     * tick, and only blocks whose light actually changes are re-sent.
     */
    private void lightTank(boolean lit) {
        if (level == null || level.isClientSide) {
            return;
        }

        var cursor = new BlockPos.MutableBlockPos();

        for (int x = 0; x < sizeX; x++) {
            for (int y = 0; y < sizeY; y++) {
                for (int z = 0; z < sizeZ; z++) {
                    cursor.set(worldPosition.getX() + x, worldPosition.getY() + y, worldPosition.getZ() + z);
                    var state = level.getBlockState(cursor);

                    if (state.getBlock() instanceof CryotankBlock && state.getValue(CryotankBlock.LIT) != lit) {
                        level.setBlock(
                            cursor,
                            state.setValue(CryotankBlock.LIT, lit),
                            net.minecraft.world.level.block.Block.UPDATE_CLIENTS
                        );
                    }
                }
            }
        }
    }

    public int getPriority() {
        return priority;
    }

    void setPriority(int priority) {
        var clamped = Math.max(MIN_PRIORITY, Math.min(MAX_PRIORITY, priority));

        if (clamped != this.priority) {
            this.priority = clamped;
            setChanged();
        }
    }

    public boolean isDeactivated() {
        return deactivated;
    }

    void setDeactivated(boolean deactivated) {
        if (deactivated != this.deactivated) {
            this.deactivated = deactivated;
            setChanged();
        }
    }

    public @Nullable CompoundTag getCard() {
        return card;
    }

    void setCard(@Nullable CompoundTag card) {
        this.card = card;
        setChanged();
    }

    /** The entity type id of the specimen, e.g. {@code avp_alien:drone}, for the controller screen. */
    public @Nullable String specimenTypeId() {
        return specimen == null || !specimen.contains("id") ? null : specimen.getString("id");
    }

    public int getThawTicks() {
        return thawTicks;
    }

    /**
     * How long a thaw takes - and so how long an unpowered tank holds before the specimen breaks out, and how long the
     * glass takes to frost over or thaw clear.
     * <p>
     * [stated] Oct 3: it is HEAT LOSS. A bigger tank holds more cold and warms slower; a bigger creature has more body
     * mass and warms faster. So the time follows the ratio of tank volume to the creature's HITBOX volume (width x
     * width x height, as stored when it was frozen): {@code 10 s x cube root(tank / creature)}, between 5 seconds and 2
     * minutes. The slowest thaw is a small creature in a huge tank. [stated] "bigger = riskier, which is why those
     * should be high priority" - a big specimen in a snug tank breaks out in about 13 seconds without power.
     * </p>
     * The cube root keeps it sensible: doubling the tank adds about 26%, not 100%. Examples: a zombie in a 1x1x2 tube
     * ~14 s, a chicken there ~26 s, a queen-size hitbox in 5x5x7 ~13 s, a chicken in 15x15x15 the full 2 minutes.
     */
    public int thawTicksRequired() {
        var creature = (double) specimenWidth * specimenWidth * specimenHeight;

        // A specimen frozen before the hitbox was stored has no size: treat it as one block, never divide by zero.
        if (!(creature > 0.0)) {
            creature = 1.0;
        }

        var seconds = 10.0 * Math.cbrt(blockCount() / creature);
        return (int) Math.round(Math.max(5.0, Math.min(120.0, seconds)) * 20.0);
    }

    void setThawTicks(int ticks) {
        if (ticks != thawTicks) {
            thawTicks = ticks;
            setChanged();
        }
    }

    /** Saves AND tells watching clients - a specimen change has to reach the renderer. */
    void markUpdated() {
        setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);

        // Dec 7 - links are saved as offsets too ([stated] "world edit rotating structure placing other mods moving
        // them etc"), so a tank copied, pasted or moved by anything keeps its master and controller. The world
        // positions stay for older versions of the mod.
        if (master != null) {
            tag.putLong(NBT_MASTER, master.asLong());
            com.human.common.gameplay.worldgen.structure.StructurePlacement.writeLink(tag, "masterOffset", worldPosition, master);
        }

        tag.putIntArray(NBT_SIZE, new int[] { sizeX, sizeY, sizeZ });

        if (structureReform) {
            tag.putBoolean("structureReform", true);
        }

        if (owner != null) {
            tag.putLong("owner", owner.asLong());
            com.human.common.gameplay.worldgen.structure.StructurePlacement.writeLink(tag, "ownerOffset", worldPosition, owner);
        }

        tag.putInt("priority", priority);

        if (deactivated) {
            tag.putBoolean("deactivated", true);
        }

        if (card != null) {
            tag.put("card", card.copy());
        }

        if (specimen != null) {
            tag.put(NBT_SPECIMEN, specimen.copy());
            tag.putFloat(NBT_SCALE, scale);
            tag.putIntArray(NBT_DIMS, new int[] { Float.floatToIntBits(specimenWidth), Float.floatToIntBits(specimenHeight) });
            tag.putInt(NBT_THAW, thawTicks);
            tag.putInt("frostTicks", frostTicks);
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);

        masterFromOffset = tag.contains("masterOffset");
        structureReform = tag.getBoolean("structureReform");
        master = tag.contains("masterOffset")
            ? com.human.common.gameplay.worldgen.structure.StructurePlacement.readLink(tag, "masterOffset", worldPosition)
            : tag.contains(NBT_MASTER) ? BlockPos.of(tag.getLong(NBT_MASTER)) : null;

        owner = tag.contains("ownerOffset")
            ? com.human.common.gameplay.worldgen.structure.StructurePlacement.readLink(tag, "ownerOffset", worldPosition)
            : tag.contains("owner") ? BlockPos.of(tag.getLong("owner")) : null;
        priority = tag.contains("priority") ? tag.getInt("priority") : DEFAULT_PRIORITY;
        deactivated = tag.getBoolean("deactivated");
        card = tag.contains("card") ? tag.getCompound("card") : null;

        var size = tag.getIntArray(NBT_SIZE);

        if (size.length == 3) {
            sizeX = Math.max(1, size[0]);
            sizeY = Math.max(1, size[1]);
            sizeZ = Math.max(1, size[2]);
        }

        if (tag.contains(NBT_SPECIMEN)) {
            specimen = tag.getCompound(NBT_SPECIMEN);
            scale = tag.contains(NBT_SCALE) ? tag.getFloat(NBT_SCALE) : 1.0F;
            var dims = tag.getIntArray(NBT_DIMS);
            specimenWidth = dims.length == 2 ? Float.intBitsToFloat(dims[0]) : 0.0F;
            specimenHeight = dims.length == 2 ? Float.intBitsToFloat(dims[1]) : 0.0F;
            thawTicks = tag.getInt(NBT_THAW);
            frostTicks = tag.getInt("frostTicks");
        } else {
            specimen = null;
            thawTicks = 0;
        }
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
