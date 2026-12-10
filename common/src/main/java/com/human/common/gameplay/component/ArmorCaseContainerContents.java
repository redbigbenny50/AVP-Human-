package com.human.common.gameplay.component;

import com.blib.api.common.codec.v1.BLibCodecs;
import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

/**
 * The four pieces an Armor Case holds. {@code unread}: slot name (head, chest, legs, feet) to a piece whose mod was
 * removed, kept exactly as saved and written back, so it is there again if the mod returns. Its slot reads as empty and
 * is left alone by swaps.
 */
public record ArmorCaseContainerContents(
    ItemStack head,
    ItemStack chest,
    ItemStack legs,
    ItemStack feet,
    java.util.Map<String, com.mojang.serialization.Dynamic<?>> unread
) {

    public ArmorCaseContainerContents(ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet) {
        this(head, chest, legs, feet, java.util.Map.of());
    }

    public ArmorCaseContainerContents {
        unread = java.util.Map.copyOf(unread);
    }

    public static final ArmorCaseContainerContents EMPTY = new ArmorCaseContainerContents(
        ItemStack.EMPTY,
        ItemStack.EMPTY,
        ItemStack.EMPTY,
        ItemStack.EMPTY
    );

    /**
     * One held piece, or the raw saved piece when its mod was removed. Reading such a piece used to give an empty slot
     * (rather than failing, which would lose the whole case), and the next save wrote it as empty: the piece was gone.
     */
    private static final Codec<com.mojang.datafixers.util.Either<ItemStack, com.mojang.serialization.Dynamic<?>>> PIECE =
        Codec.either(ItemStack.OPTIONAL_CODEC, Codec.PASSTHROUGH);

    public static final Codec<ArmorCaseContainerContents> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            PIECE.fieldOf("head").forGetter(contents -> contents.saved("head", contents.head())),
            PIECE.fieldOf("chest").forGetter(contents -> contents.saved("chest", contents.chest())),
            PIECE.fieldOf("legs").forGetter(contents -> contents.saved("legs", contents.legs())),
            PIECE.fieldOf("feet").forGetter(contents -> contents.saved("feet", contents.feet()))
        )
            .apply(instance, ArmorCaseContainerContents::read)
    );

    private com.mojang.datafixers.util.Either<ItemStack, com.mojang.serialization.Dynamic<?>> saved(String slot, ItemStack piece) {
        var raw = unread.get(slot);
        return piece.isEmpty() && raw != null
            ? com.mojang.datafixers.util.Either.right(raw)
            : com.mojang.datafixers.util.Either.left(piece);
    }

    private static ArmorCaseContainerContents read(
        com.mojang.datafixers.util.Either<ItemStack, com.mojang.serialization.Dynamic<?>> head,
        com.mojang.datafixers.util.Either<ItemStack, com.mojang.serialization.Dynamic<?>> chest,
        com.mojang.datafixers.util.Either<ItemStack, com.mojang.serialization.Dynamic<?>> legs,
        com.mojang.datafixers.util.Either<ItemStack, com.mojang.serialization.Dynamic<?>> feet
    ) {
        var unread = new java.util.HashMap<String, com.mojang.serialization.Dynamic<?>>();
        head.ifRight(raw -> unread.put("head", raw));
        chest.ifRight(raw -> unread.put("chest", raw));
        legs.ifRight(raw -> unread.put("legs", raw));
        feet.ifRight(raw -> unread.put("feet", raw));

        return new ArmorCaseContainerContents(
            head.left().orElse(ItemStack.EMPTY),
            chest.left().orElse(ItemStack.EMPTY),
            legs.left().orElse(ItemStack.EMPTY),
            feet.left().orElse(ItemStack.EMPTY),
            unread
        );
    }

    /**
     * Whether {@code slot} (head, chest, legs or feet) holds a piece from a removed mod; swaps leave that slot alone.
     */
    public boolean isUnread(String slot) {
        return unread.containsKey(slot);
    }

    /** New pieces, keeping each removed-mod piece whose slot stays empty. */
    public ArmorCaseContainerContents withPieces(ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet) {
        var kept = new java.util.HashMap<>(unread);
        kept.keySet().removeIf(slot -> !switch (slot) {
            case "head" -> head.isEmpty();
            case "chest" -> chest.isEmpty();
            case "legs" -> legs.isEmpty();
            case "feet" -> feet.isEmpty();
            default -> false;
        });
        return new ArmorCaseContainerContents(head, chest, legs, feet, kept);
    }

    public static final StreamCodec<ArmorCaseContainerContents> STREAM_CODEC = RecordStreamCodec.of(
        BLibCodecs.Stream.ITEM_STACK,
        ArmorCaseContainerContents::head,
        BLibCodecs.Stream.ITEM_STACK,
        ArmorCaseContainerContents::chest,
        BLibCodecs.Stream.ITEM_STACK,
        ArmorCaseContainerContents::legs,
        BLibCodecs.Stream.ITEM_STACK,
        ArmorCaseContainerContents::feet,
        ArmorCaseContainerContents::new
    );

    public boolean isEmpty() {
        return head.isEmpty() && chest.isEmpty() && legs.isEmpty() && feet.isEmpty() && unread.isEmpty();
    }

    public boolean isFull() {
        return !head.isEmpty() && !chest.isEmpty() && !legs.isEmpty() && !feet.isEmpty();
    }
}
