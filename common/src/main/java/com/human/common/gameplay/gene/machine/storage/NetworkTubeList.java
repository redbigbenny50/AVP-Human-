package com.human.common.gameplay.gene.machine.storage;

import com.human.Human;
import com.human.common.gameplay.gene.tube.GeneTubeItem;
import com.human.common.network.packet.S2CNetworkTubesPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The network storage list a genetic machine's screen shows (Recombinator, Splicer): filled tubes in Gene Storage on
 * the machine's power grid, isolated storages excluded. Rebuilt once a second while open and sent only on change; the
 * server keeps what each index points at, so clicks are resolved and re-checked here.
 */
public final class NetworkTubeList {

    /** Most tubes listed (keeps the packet well under its size limit). */
    public static final int MAX_LISTED = 300;

    public interface Menu {

        /** A click on listed tube {@code index}. */
        void pull(int index);
    }

    private final List<GeneStorageNetwork.Member> storages = new ArrayList<>();

    private final List<Integer> slots = new ArrayList<>();

    private @Nullable String lastSent;

    /** Rebuilds the list and sends it to {@code player} if it changed. */
    public void refresh(ServerLevel level, BlockPos machine, ServerPlayer player) {
        refresh(level, machine, player, contents -> true);
    }

    /**
     * As above, listing only the tubes {@code listed} accepts. A tube that is left out is not counted against
     * {@link #MAX_LISTED} either, so tubes a machine cannot use never crowd out ones it can.
     */
    public void refresh(
        ServerLevel level,
        BlockPos machine,
        ServerPlayer player,
        java.util.function.Predicate<GeneTubeItem.Contents> listed
    ) {
        storages.clear();
        slots.clear();
        var text = new StringBuilder();
        var storageNumber = 0;
        outer:
        for (var member : GeneStorageNetwork.storagesFor(level, machine, machine)) {
            storageNumber++;
            var rack = member.rack();
            for (int slot = 0; slot < rack.getContainerSize(); slot++) {
                var contents = GeneTubeItem.read(rack.getItem(slot));
                if (contents == null || !listed.test(contents)) {
                    continue;
                }
                if (slots.size() >= MAX_LISTED) {
                    break outer;
                }
                text.append(slots.size())
                    .append('\t')
                    .append(contents.gene())
                    .append('\t')
                    .append(contents.value())
                    .append('\t')
                    .append(contents.operation().name())
                    .append('\t')
                    .append(contents.perDose())
                    .append('\t')
                    .append(storageNumber)
                    .append('\t')
                    // the stack's size: identical tubes stack (up to 16) in one rack slot, and the list must say so
                    .append(rack.getItem(slot).getCount())
                    .append('\n');
                storages.add(member);
                slots.add(slot);
            }
        }
        var snapshot = text.toString();
        if (!snapshot.equals(lastSent)) {
            lastSent = snapshot;
            Human.MOD.networking().sendToClient(player, new S2CNetworkTubesPayload(snapshot));
        }
    }

    /** The storage and slot listed at {@code index}, or null when the index is stale. */
    public @Nullable GeneStorageNetwork.Member storage(int index) {
        if (index < 0 || index >= storages.size()) {
            return null;
        }

        var member = storages.get(index);

        // The list is refreshed once a second. A storage broken (its tubes leave on the dropped item) or unloaded since
        // then must not hand out a tube, or the tube would exist twice.
        if (member instanceof net.minecraft.world.level.block.entity.BlockEntity blockEntity && blockEntity.isRemoved()) {
            return null;
        }

        return member;
    }

    public int slot(int index) {
        return index >= 0 && index < slots.size() ? slots.get(index) : -1;
    }

    /** Forces the next refresh to send (after something was taken). */
    public void invalidate() {
        lastSent = null;
    }
}
