package com.human.common.gameplay.fluid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * A quantity of one fluid from any mod, the unit every avp_human container uses. Millibuckets, {@value #BUCKET} to a
 * bucket; the Fabric bridge converts droplets at the loader edge. A flowing fluid is stored as its source, so the two
 * merge.
 */
public record FluidContent(
    Fluid fluid,
    int amount,
    @org.jetbrains.annotations.Nullable net.minecraft.resources.ResourceLocation unreadId,
    int unreadAmount
) {

    /**
     * A plain quantity. The two unread fields are only ever set by {@link #HOLDING_CODEC} for a saved fluid whose mod
     * is not installed: such a content is empty, and is written back as saved until it is filled with something.
     */
    public FluidContent(Fluid fluid, int amount) {
        this(fluid, amount, null, 0);
    }

    public static final int BUCKET = 1000;

    public static final FluidContent EMPTY = new FluidContent(Fluids.EMPTY, 0);

    public static final Codec<FluidContent> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(FluidContent::fluid),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("amount").forGetter(FluidContent::amount)
        ).apply(instance, FluidContent::new)
    );

    /**
     * For things that hold a fluid (an item's contents): a fluid whose mod was removed reads back as empty instead of
     * failing and losing the whole item. Saved like {@link #CODEC}; recipes keep the strict codec so a recipe naming a
     * missing fluid is dropped rather than made free.
     */
    public static final Codec<FluidContent> HOLDING_CODEC = RecordCodecBuilder.<Saved>create(
        instance -> instance.group(
            net.minecraft.resources.ResourceLocation.CODEC.fieldOf("fluid").forGetter(Saved::id),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("amount").forGetter(Saved::amount)
        ).apply(instance, Saved::new)
    ).xmap(Saved::toContent, Saved::of);

    /**
     * The saved form for {@link #HOLDING_CODEC}. An id that does not resolve is kept (unreadId) and written back as it
     * was: read as empty, a canister or machine item lost its fluid for good when the fluid's mod was removed.
     */
    private record Saved(
        net.minecraft.resources.ResourceLocation id,
        int amount
    ) {

        FluidContent toContent() {
            var fluid = BuiltInRegistries.FLUID.getOptional(id).orElse(null);

            if (fluid == null) {
                return new FluidContent(Fluids.EMPTY, 0, id, amount);
            }

            return new FluidContent(fluid, amount);
        }

        static Saved of(FluidContent content) {
            if (content.isEmpty() && content.unreadId() != null) {
                return new Saved(content.unreadId(), content.unreadAmount());
            }

            return new Saved(BuiltInRegistries.FLUID.getKey(content.fluid()), content.amount());
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidContent> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.registry(Registries.FLUID),
        FluidContent::fluid,
        ByteBufCodecs.VAR_INT,
        FluidContent::amount,
        FluidContent::new
    );

    public FluidContent {
        fluid = sourceOf(fluid);

        // An empty fluid holds nothing, and nothing is always the empty fluid - there is exactly one "empty".
        if (fluid == Fluids.EMPTY || amount <= 0) {
            fluid = Fluids.EMPTY;
            amount = 0;
        } else {
            unreadId = null;
            unreadAmount = 0;
        }
    }

    public static FluidContent of(Fluid fluid, int amount) {
        return new FluidContent(fluid, amount);
    }

    public boolean isEmpty() {
        return amount <= 0;
    }

    /** Whether this holds nothing, or holds the same fluid as the given one. */
    public boolean accepts(Fluid other) {
        return isEmpty() || fluid.isSame(other);
    }

    public FluidContent withAmount(int newAmount) {
        return new FluidContent(fluid, newAmount);
    }

    public static Fluid sourceOf(Fluid fluid) {
        return fluid instanceof FlowingFluid flowing ? flowing.getSource() : fluid;
    }
}
