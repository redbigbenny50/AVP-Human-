package com.human.common.gameplay.head;

import com.human.common.gameplay.entity.living.human.AbstractHuman;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Nov 29 - how a human head looks: the same five layers the living human is drawn with (skin, eyes, hair and, for men,
 * a beard), each with its colour. [stated] "any human from the modules drops its head with its skin".
 *
 * @param beard the beard variant, or -1 for none (women never have one, as on the living human)
 */
public record HumanHeadLook(
    boolean male,
    int hair,
    int beard,
    int skinColor,
    int hairColor,
    int eyeColor
) {

    /** The look of a head with no data (creative tab, commands): the human defaults, clean shaven. */
    public static final HumanHeadLook DEFAULT = new HumanHeadLook(true, 0, -1, 0xEED0B6, 0x86462C, 0xA1CAF1);

    public static final Codec<HumanHeadLook> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            Codec.BOOL.fieldOf("male").forGetter(HumanHeadLook::male),
            Codec.INT.fieldOf("hair").forGetter(HumanHeadLook::hair),
            Codec.INT.optionalFieldOf("beard", -1).forGetter(HumanHeadLook::beard),
            Codec.INT.fieldOf("skin_color").forGetter(HumanHeadLook::skinColor),
            Codec.INT.fieldOf("hair_color").forGetter(HumanHeadLook::hairColor),
            Codec.INT.fieldOf("eye_color").forGetter(HumanHeadLook::eyeColor)
        ).apply(instance, HumanHeadLook::new)
    );

    public static final StreamCodec<ByteBuf, HumanHeadLook> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        HumanHeadLook::male,
        ByteBufCodecs.VAR_INT,
        HumanHeadLook::hair,
        ByteBufCodecs.INT,
        HumanHeadLook::beard,
        ByteBufCodecs.INT,
        HumanHeadLook::skinColor,
        ByteBufCodecs.INT,
        HumanHeadLook::hairColor,
        ByteBufCodecs.INT,
        HumanHeadLook::eyeColor,
        HumanHeadLook::new
    );

    /** {@return the look of this human's head, read from the values its own renderer draws with} */
    public static HumanHeadLook of(AbstractHuman human) {
        var beard = human.getBeardVariantOrNull();
        return new HumanHeadLook(
            human.isMale.get(),
            human.hairVariant.get(),
            beard == null ? -1 : beard,
            human.skinColor.get(),
            human.hairColor.get(),
            human.eyeColor.get()
        );
    }
}
