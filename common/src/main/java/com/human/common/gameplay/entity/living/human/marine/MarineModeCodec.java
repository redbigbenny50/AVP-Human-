package com.human.common.gameplay.entity.living.human.marine;

import com.just.codec.schema.CodecSchema;
import com.just.core.functional.result.Result;

public final class MarineModeCodec {

    private static final String KEY_FOLLOW = "follow";

    private static final String KEY_HOLD = "hold";

    private static final String KEY_SENTRY = "sentry";

    private static final String TYPE = "type";

    public static <T> Result<MarineMode, T> decode(
        CodecSchema<T> schema,
        T input
    ) {
        return schema.getField(input, TYPE)
            .andThen(schema::getStringValue)
            // The type string is the whole payload (see encode); the enum sub-codecs would fail reading a map.
            .andThen(type -> switch (type) {
                case KEY_FOLLOW -> Result.<MarineMode, T>ok(MarineMode.FOLLOW);
                case KEY_HOLD -> Result.<MarineMode, T>ok(MarineMode.HOLD);
                case KEY_SENTRY -> Result.<MarineMode, T>ok(MarineMode.SENTRY);
                default -> Result.err(input);
            });
    }

    /**
     * The base must be a map, not the enum's own encoding: an {@code EnumCodec} yields a bare string that
     * {@code createField} cannot add a {@code type} key to, so every marine reloaded on its default mode. Each enum
     * has one INSTANCE, so the {@code type} string is the whole payload.
     */
    public static <T> T encode(
        CodecSchema<T> schema,
        MarineMode value
    ) {
        if (value == MarineMode.FOLLOW) {
            return schema.createField(schema.emptyMap(), TYPE, schema.createStringValue(KEY_FOLLOW));
        }

        if (value == MarineMode.HOLD) {
            return schema.createField(schema.emptyMap(), TYPE, schema.createStringValue(KEY_HOLD));
        }

        if (value == MarineMode.SENTRY) {
            return schema.createField(schema.emptyMap(), TYPE, schema.createStringValue(KEY_SENTRY));
        }

        throw new IllegalStateException("Unknown MarineMode: " + value);
    }

    private MarineModeCodec() {
        throw new UnsupportedOperationException();
    }
}
