package com.human.common.network.packet;

import com.human.HumanResources;
import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Opens the harvest wheel ([stated] Nov 13 - for any tool, not only the bucket). {@code options} is the items the mob
 * gives for {@code tool}, as item ids joined by ';', in the server's order - the pick sends back an index into it, and
 * the server works the list out again before giving anything.
 */
public record S2COpenHarvestWheelPayload(
    int entityId,
    int tool,
    int hand,
    String options
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = HumanResources.location("open_harvest_wheel");

    public static final Type<S2COpenHarvestWheelPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<S2COpenHarvestWheelPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.INT,
        S2COpenHarvestWheelPayload::entityId,
        StreamCodecs.INT,
        S2COpenHarvestWheelPayload::tool,
        StreamCodecs.INT,
        S2COpenHarvestWheelPayload::hand,
        StreamCodecs.STRING_UTF8,
        S2COpenHarvestWheelPayload::options,
        S2COpenHarvestWheelPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
