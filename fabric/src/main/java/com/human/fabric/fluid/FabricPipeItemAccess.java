package com.human.fabric.fluid;

import com.human.common.gameplay.item.pipe.PipeItemAccess;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Other mods' inventories that are not vanilla-style containers, for our item pipes on Fabric, through the Transfer
 * API. Each move runs in its own transaction, committed only when real. Storage defaults to top and sides in, bottom
 * out.
 */
public final class FabricPipeItemAccess implements PipeItemAccess {

    /** Most entries one look reads, so a huge modded storage cannot stall a pipe round. */
    private static final int MAX_VIEWS = 512;

    /**
     * Where the next look at a storage bigger than MAX_VIEWS starts, per position and face, as on NeoForge. Without it
     * every look read the same first entries, so items past them were never pulled. Bounded, so it never grows.
     */
    private static final java.util.Map<Long, Integer> CURSORS = java.util.Collections.synchronizedMap(
        new java.util.LinkedHashMap<>(64, 0.75F, true) {

            @Override
            protected boolean removeEldestEntry(java.util.Map.Entry<Long, Integer> eldest) {
                return size() > 4096;
            }
        }
    );

    private FabricPipeItemAccess() {}

    public static void install() {
        PipeItemAccess.Holder.install(new FabricPipeItemAccess());
    }

    @Override
    public @Nullable Port openForeign(Level level, BlockPos pos, Direction side) {
        var storage = ItemStorage.SIDED.find(level, pos, side);

        if (storage == null) {
            return null;
        }

        return new Port() {

            /** Every non-empty view, for the fabricator's storage view. Reading moves nothing. */
            @Override
            public void listContents(java.util.function.ObjIntConsumer<ItemStack> sink) {
                for (var view : storage.nonEmptyViews()) {
                    sink.accept(view.getResource().toStack(), (int) Math.min(Integer.MAX_VALUE, view.getAmount()));
                }
            }

            @Override
            public boolean present() {
                return true;
            }

            @Override
            public boolean canInsert() {
                return storage.supportsInsertion() && PipeItemAccess.defaultIn(side);
            }

            @Override
            public boolean canExtract() {
                return storage.supportsExtraction() && PipeItemAccess.defaultOut(side);
            }

            @Override
            public @Nullable Offer peek(int max, java.util.function.Predicate<ItemStack> allowed) {
                if (Transaction.isOpen()) {
                    return null;
                }

                // Most worn first: a damageable item gives the most damaged copy of that item.
                net.fabricmc.fabric.api.transfer.v1.item.ItemVariant chosen = null;
                var chosenDamage = -1;

                // One look reads at most MAX_VIEWS entries of a huge modded storage, starting where the last look
                // stopped and wrapping round to the start, so every entry gets its turn.
                var key = pos.asLong() * 6 + side.ordinal();
                var start = Math.max(0, CURSORS.getOrDefault(key, 0));
                var index = -1;
                var looked = 0;
                var chosenIndex = -1;
                var lastRead = -1;
                var reachedEnd = true;
                var done = false;

                for (var pass = 0; pass < 2 && !done && looked < MAX_VIEWS; pass++) {
                    // Pass 0 reads from the cursor to the end; pass 1 wraps to read from 0 up to the cursor.
                    if (pass == 1 && (start == 0 || !reachedEnd)) {
                        break;
                    }

                    index = -1;

                    for (var view : storage.nonEmptyViews()) {
                        index++;

                        if (pass == 0 && index < start) {
                            continue;
                        }

                        if (pass == 1 && index >= start) {
                            break;
                        }

                        if (looked >= MAX_VIEWS) {
                            reachedEnd = false;
                            break;
                        }

                        looked++;
                        lastRead = index;

                        var candidate = view.getResource();
                        var stack = candidate.toStack();

                        if (!allowed.test(stack)) {
                            continue;
                        }

                        if (chosen == null) {
                            chosen = candidate;
                            chosenDamage = stack.getDamageValue();
                            chosenIndex = index;

                            if (!stack.isDamageableItem()) {
                                done = true;
                                break;
                            }
                        } else if (candidate.getItem() == chosen.getItem() && stack.getDamageValue() > chosenDamage) {
                            chosen = candidate;
                            chosenDamage = stack.getDamageValue();
                            chosenIndex = index;
                        }
                    }
                }

                // Only a storage too big for one look needs a cursor; small ones always start at 0 as before.
                if (looked >= MAX_VIEWS || start > 0) {
                    CURSORS.put(key, chosenIndex >= 0 ? chosenIndex : lastRead + 1);
                }

                if (chosen != null) {
                    var variant = chosen;

                    long available;

                    try (var measure = Transaction.openOuter()) {
                        available = storage.extract(variant, max, measure);
                    }

                    if (available > 0) {
                        var offered = variant.toStack((int) available);

                        return new Offer() {

                            @Override
                            public ItemStack stack() {
                                return offered;
                            }

                            @Override
                            public int take(int count) {
                                try (var move = Transaction.openOuter()) {
                                    var took = storage.extract(variant, count, move);
                                    move.commit();
                                    return (int) Math.min(Integer.MAX_VALUE, took);
                                }
                            }
                        };
                    }
                }

                // The chosen copy could not be taken out (a locked slot, say): offer the first one that can, as before.
                var scanned = 0;

                for (var view : storage.nonEmptyViews()) {
                    if (++scanned > MAX_VIEWS) {
                        break;
                    }

                    var variant = view.getResource();

                    if (!allowed.test(variant.toStack())) {
                        continue;
                    }

                    long available;

                    try (var measure = Transaction.openOuter()) {
                        available = storage.extract(variant, max, measure);
                    }

                    if (available > 0) {
                        var offered = variant.toStack((int) available);

                        return new Offer() {

                            @Override
                            public ItemStack stack() {
                                return offered;
                            }

                            @Override
                            public int take(int count) {
                                try (var move = Transaction.openOuter()) {
                                    var took = storage.extract(variant, count, move);
                                    move.commit();
                                    return (int) Math.min(Integer.MAX_VALUE, took);
                                }
                            }
                        };
                    }
                }

                return null;
            }

            /** Takes back what the pipe just put in, when its source gave less than promised. */
            @Override
            public int retract(ItemStack like, int count) {
                if (like.isEmpty() || count <= 0 || Transaction.isOpen()) {
                    return 0;
                }

                try (var move = Transaction.openOuter()) {
                    var took = storage.extract(ItemVariant.of(like), count, move);
                    move.commit();
                    return (int) Math.min(Integer.MAX_VALUE, took);
                }
            }

            @Override
            public int insert(ItemStack stack) {
                if (stack.isEmpty() || Transaction.isOpen()) {
                    return 0;
                }

                try (var move = Transaction.openOuter()) {
                    var inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), move);

                    move.commit();

                    return (int) inserted;
                }
            }

            @Override
            public Object storage() {
                return pos.immutable();
            }
        };
    }
}
