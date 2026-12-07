package com.human.common.gameplay.component;

import com.blib.api.common.codec.v1.BLibCodecs;
import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

public record ArmorCaseContainerContents(
    ItemStack head,
    ItemStack chest,
    ItemStack legs,
    ItemStack feet
) {

    public static final ArmorCaseContainerContents EMPTY = new ArmorCaseContainerContents(
        ItemStack.EMPTY,
        ItemStack.EMPTY,
        ItemStack.EMPTY,
        ItemStack.EMPTY
    );

    /**
     * One held piece. Dec 6 - a piece whose mod was removed reads back as an empty slot. Read strictly, it failed, and
     * that failure took the whole Armor Case - and the other three pieces in it - out of the inventory.
     */
    private static final Codec<ItemStack> PIECE = Codec.withAlternative(
        ItemStack.OPTIONAL_CODEC,
        com.mojang.serialization.MapCodec.unit(ItemStack.EMPTY).codec()
    );

    public static final Codec<ArmorCaseContainerContents> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            PIECE.fieldOf("head").forGetter(ArmorCaseContainerContents::head),
            PIECE.fieldOf("chest").forGetter(ArmorCaseContainerContents::chest),
            PIECE.fieldOf("legs").forGetter(ArmorCaseContainerContents::legs),
            PIECE.fieldOf("feet").forGetter(ArmorCaseContainerContents::feet)
        )
            .apply(instance, ArmorCaseContainerContents::new)
    );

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
        return head.isEmpty() && chest.isEmpty() && legs.isEmpty() && feet.isEmpty();
    }

    public boolean isFull() {
        return !head.isEmpty() && !chest.isEmpty() && !legs.isEmpty() && !feet.isEmpty();
    }
}
