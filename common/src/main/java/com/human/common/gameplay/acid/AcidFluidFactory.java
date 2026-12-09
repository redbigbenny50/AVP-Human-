package com.human.common.gameplay.acid;

import net.minecraft.world.level.material.Fluid;

/**
 * Loader hook for the acid fluids, as {@link com.human.common.gameplay.fluid.HumanFluidFactory}: NeoForge needs
 * subclasses adding {@code getFluidType()}, which common cannot declare. Defaults are the plain common classes
 * (Fabric). NeoForge must install its factory before {@code Human.initialize()}, where the fluid holders are
 * registered.
 */
public final class AcidFluidFactory {

    private static Factory factory = new Factory() {};

    private AcidFluidFactory() {}

    public static void setFactory(Factory newFactory) {
        factory = newFactory == null ? new Factory() {} : newFactory;
    }

    public static Fluid source(AcidKind kind) {
        return factory.source(kind);
    }

    public static Fluid flowing(AcidKind kind) {
        return factory.flowing(kind);
    }

    public interface Factory {

        default Fluid source(AcidKind kind) {
            return new AcidFluid.Source(kind);
        }

        default Fluid flowing(AcidKind kind) {
            return new AcidFluid.Flowing(kind);
        }
    }
}
