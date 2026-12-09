package com.human.common.gameplay.power;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

/**
 * Which faces of a power block are breakers - closed, so nothing connects through them. A closed face is simply not
 * connectable, so the grid splits there and {@code PowerGrid} needs no change; open faces stay bidirectional, as other
 * mods expect. Power can route around a breaker if another path exists.
 * <p>
 * Saved as direction names, never a bitmask or ordinals; unknown names are ignored, so a bad tag leaves a face open
 * instead of failing the chunk load.
 */
public final class PowerPorts {

    public static final String NBT_KEY = "closedPorts";

    private final boolean[] closed = new boolean[Direction.values().length];

    public boolean isClosed(Direction direction) {
        return direction != null && closed[direction.ordinal()];
    }

    public boolean isOpen(Direction direction) {
        return !isClosed(direction);
    }

    /** @return true when the state actually changed, so the caller only re-links the grid when it must */
    public boolean setClosed(Direction direction, boolean value) {
        if (direction == null || closed[direction.ordinal()] == value) {
            return false;
        }

        closed[direction.ordinal()] = value;

        return true;
    }

    /** Turned with a ship that landed rotated (see ShipMove): each breaker moves to the face it now points at. */
    public void rotate(com.human.common.gameplay.ship.ShipMove move) {
        if (!move.rotated()) {
            return;
        }

        var copy = closed.clone();

        for (var face : Direction.values()) {
            closed[move.rotate(face).ordinal()] = copy[face.ordinal()];
        }
    }

    /** Placed by a structure turned or mirrored (see StructurePlacement). */
    public void turn(net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rotation) {
        com.human.common.gameplay.worldgen.structure.StructurePlacement.turnFaces(closed, mirror, rotation);
    }

    public boolean toggle(Direction direction) {
        return setClosed(direction, !isClosed(direction));
    }

    /** The closed faces as names, for the item component that survives a break. */
    public java.util.List<String> toNames() {
        var names = new java.util.ArrayList<String>();

        for (var direction : Direction.values()) {
            if (closed[direction.ordinal()]) {
                names.add(direction.getSerializedName());
            }
        }

        return names;
    }

    /** Cannot throw: an unknown name from a pasted or edited component is skipped, leaving that face open. */
    public void fromNames(java.util.List<String> names) {
        java.util.Arrays.fill(closed, false);

        for (var name : names) {
            var direction = Direction.byName(name);

            if (direction != null) {
                closed[direction.ordinal()] = true;
            }
        }
    }

    public void save(CompoundTag tag) {
        var names = new net.minecraft.nbt.ListTag();

        for (var direction : Direction.values()) {
            if (closed[direction.ordinal()]) {
                names.add(net.minecraft.nbt.StringTag.valueOf(direction.getSerializedName()));
            }
        }

        if (!names.isEmpty()) {
            tag.put(NBT_KEY, names);
        }
    }

    /** Cannot throw. Unknown names are skipped; a missing or wrongly-typed tag leaves every face open. */
    public void load(CompoundTag tag) {
        java.util.Arrays.fill(closed, false);

        if (!tag.contains(NBT_KEY, net.minecraft.nbt.Tag.TAG_LIST)) {
            return;
        }

        var names = tag.getList(NBT_KEY, net.minecraft.nbt.Tag.TAG_STRING);

        for (var i = 0; i < names.size(); i++) {
            var direction = Direction.byName(names.getString(i));

            if (direction != null) {
                closed[direction.ordinal()] = true;
            }
        }
    }
}
