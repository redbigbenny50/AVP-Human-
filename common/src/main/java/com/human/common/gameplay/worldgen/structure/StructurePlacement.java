package com.human.common.gameplay.worldgen.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Dec 7 - what our block entities need to put their saved data right when a structure places them (see BLib's
 * {@code StructurePlacedBlockEntity}). [stated] "check and fix" the blocks that save settings by compass direction or
 * as a fixed spot in the world.
 * <p>
 * Turning per-face data needs only the mirror and rotation, which BLib hands over. A link to another block (a device's
 * fuse panel, a panel's devices) is saved as a position in the world the structure was BUILT in, and a template does
 * not keep where that was. It can be worked out, though: a device in the template names its panel's old position, and
 * the panel is in the template too, so old position minus the panel's spot in the template is the old corner. With
 * that, any old position inside the template maps to where that block is now. A link to a block that was NOT part of
 * the template, or a template with no panel to work from, maps to nothing and the link is dropped - the same rule as a
 * ship move ({@code ShipMove.remap}).
 * </p>
 * Set by {@code MixinStructureTemplate_StructurePlacement} for the length of one {@code placeInWorld}, and only read
 * from inside it, so worldgen threads each see their own placement.
 */
public final class StructurePlacement {

    private static final ThreadLocal<Placement> CURRENT = new ThreadLocal<>();

    /** The old corner of each template, worked out once. Weak: a datapack reload makes new templates. */
    private static final Map<StructureTemplate, Optional<BlockPos>> ORIGINS = Collections.synchronizedMap(new WeakHashMap<>());

    private static final String FUSE_PANEL_ID = "avp_human:fuse_panel";

    private static final String FUSE_PANEL_LINK = "fusePanel";

    private record Placement(
        BlockPos offset,
        StructurePlaceSettings settings,
        Vec3i size,
        @Nullable BlockPos origin
    ) {}

    private StructurePlacement() {}

    public static void begin(
        StructureTemplate template,
        List<StructureTemplate.Palette> palettes,
        BlockPos offset,
        StructurePlaceSettings settings
    ) {
        var origin = ORIGINS.computeIfAbsent(template, ignored -> findOrigin(palettes)).orElse(null);
        CURRENT.set(new Placement(offset.immutable(), settings, template.getSize(), origin));
    }

    public static void end() {
        CURRENT.remove();
    }

    /**
     * Where the block that stood at {@code oldPos} in the world the structure was built in is now, or null when that
     * cannot be known or the block was not part of the structure (drop the link).
     */
    public static @Nullable BlockPos remap(@Nullable BlockPos oldPos) {
        var placement = CURRENT.get();

        if (oldPos == null || placement == null || placement.origin() == null) {
            return null;
        }

        var local = oldPos.subtract(placement.origin());
        var size = placement.size();

        if (
            local.getX() < 0 || local.getY() < 0 || local.getZ() < 0
                || local.getX() >= size.getX() || local.getY() >= size.getY() || local.getZ() >= size.getZ()
        ) {
            return null;
        }

        return StructureTemplate.calculateRelativePosition(placement.settings(), local).offset(placement.offset()).immutable();
    }

    /**
     * A link a structure-placed block read back. Saved as an offset ({@code fromOffset}), it already followed the block
     * and only needs turning with the structure. Saved as an old world position (a structure built before links were
     * saved as offsets), it is worked out with {@link #remap}. Null when the link cannot be kept.
     */
    public static @Nullable BlockPos relink(
        BlockPos self,
        @Nullable BlockPos loaded,
        boolean fromOffset,
        Mirror mirror,
        Rotation rotation
    ) {
        if (loaded == null) {
            return null;
        }

        if (!fromOffset) {
            return remap(loaded);
        }

        return turns(mirror, rotation) ? self.offset(turnOffset(loaded.subtract(self), mirror, rotation)) : loaded;
    }

    /** Writes a link as an offset from its block, for {@link #readLink}. */
    public static void writeLink(net.minecraft.nbt.CompoundTag tag, String key, BlockPos self, BlockPos target) {
        var offset = target.subtract(self);
        tag.putIntArray(key, new int[] { offset.getX(), offset.getY(), offset.getZ() });
    }

    /** Reads a link written by {@link #writeLink}, or null if there is none. */
    public static @Nullable BlockPos readLink(net.minecraft.nbt.CompoundTag tag, String key, BlockPos self) {
        var offset = tag.getIntArray(key);
        return offset.length == 3 ? self.offset(offset[0], offset[1], offset[2]) : null;
    }

    public static boolean turns(Mirror mirror, Rotation rotation) {
        return mirror != Mirror.NONE || rotation != Rotation.NONE;
    }

    /** A compass face mirrored then turned, the order vanilla uses for the block states. Up and down never change. */
    public static Direction face(Direction face, Mirror mirror, Rotation rotation) {
        return rotation.rotate(mirror.mirror(face));
    }

    /** Per-face data indexed by {@link Direction#get3DDataValue()}, turned in place. */
    public static void turnFaces(byte[] faces, Mirror mirror, Rotation rotation) {
        var copy = faces.clone();

        for (var face : Direction.values()) {
            faces[face(face, mirror, rotation).get3DDataValue()] = copy[face.get3DDataValue()];
        }
    }

    /** As {@link #turnFaces(byte[], Mirror, Rotation)}, for objects. */
    public static <T> void turnFaces(T[] faces, Mirror mirror, Rotation rotation) {
        var copy = faces.clone();

        for (var face : Direction.values()) {
            faces[face(face, mirror, rotation).get3DDataValue()] = copy[face.get3DDataValue()];
        }
    }

    /** As {@link #turnFaces(byte[], Mirror, Rotation)}, for flags. */
    public static void turnFaces(boolean[] faces, Mirror mirror, Rotation rotation) {
        var copy = faces.clone();

        for (var face : Direction.values()) {
            faces[face(face, mirror, rotation).get3DDataValue()] = copy[face.get3DDataValue()];
        }
    }

    /** One bit a face, face {@code i} at bit {@code i}, turned. */
    public static byte turnBits(byte bits, Mirror mirror, Rotation rotation) {
        var out = 0;

        for (var face : Direction.values()) {
            if ((bits & 1 << face.get3DDataValue()) != 0) {
                out |= 1 << face(face, mirror, rotation).get3DDataValue();
            }
        }

        return (byte) out;
    }

    /** An offset to another block, turned. */
    public static BlockPos turnOffset(BlockPos offset, Mirror mirror, Rotation rotation) {
        return StructureTemplate.transform(offset, mirror, rotation, BlockPos.ZERO);
    }

    /**
     * The old corner: each fuse-panel link in the template votes for "old panel position minus a panel's spot in the
     * template", and the corner most links agree on wins. Empty when the template has no panel link.
     */
    private static Optional<BlockPos> findOrigin(List<StructureTemplate.Palette> palettes) {
        var votes = new HashMap<BlockPos, Integer>();

        for (var palette : palettes) {
            var panels = new java.util.ArrayList<BlockPos>();
            var links = new java.util.ArrayList<BlockPos>();

            for (var info : palette.blocks()) {
                var nbt = info.nbt();

                if (nbt == null) {
                    continue;
                }

                if (FUSE_PANEL_ID.equals(nbt.getString("id"))) {
                    panels.add(info.pos());
                }

                if (nbt.contains(FUSE_PANEL_LINK, Tag.TAG_LONG)) {
                    links.add(BlockPos.of(nbt.getLong(FUSE_PANEL_LINK)));
                }
            }

            for (var link : links) {
                for (var panel : panels) {
                    votes.merge(link.subtract(panel), 1, Integer::sum);
                }
            }
        }

        return votes.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey);
    }
}
