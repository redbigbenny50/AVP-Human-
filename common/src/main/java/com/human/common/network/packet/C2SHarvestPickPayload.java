package com.human.common.network.packet;

import com.human.HumanResources;
import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** The harvest wheel's pick: an index into the options the wheel was opened with, for that tool and hand. */
public record C2SHarvestPickPayload(
    int entityId,
    int tool,
    int index,
    int hand
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = HumanResources.location("harvest_pick");

    public static final Type<C2SHarvestPickPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<C2SHarvestPickPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.INT,
        C2SHarvestPickPayload::entityId,
        StreamCodecs.INT,
        C2SHarvestPickPayload::tool,
        StreamCodecs.INT,
        C2SHarvestPickPayload::index,
        StreamCodecs.INT,
        C2SHarvestPickPayload::hand,
        C2SHarvestPickPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
