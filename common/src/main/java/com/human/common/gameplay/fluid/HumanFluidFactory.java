package com.human.common.gameplay.fluid;

import net.minecraft.world.level.material.Fluid;

import java.util.function.Supplier;

/**
 * Loader hook for fluids. NeoForge needs every fluid to override {@code getFluidType()}, which does not exist in the
 * vanilla API common compiles against, so NeoForge installs subclasses here. It must install them before
 * {@code Human.initialize()} runs the registries, or latex is invisible and physics-less on NeoForge only. Fabric uses
 * the defaults.
 */
public final class HumanFluidFactory {

    private static Factory factory = new Factory() {};

    private HumanFluidFactory() {}

    public static void setFactory(Factory newFactory) {
        factory = newFactory == null ? new Factory() {} : newFactory;
    }

    public static Fluid createLatexSource() {
        return factory.createLatexSource().get();
    }

    public static Fluid createLatexFlowing() {
        return factory.createLatexFlowing().get();
    }

    public static Fluid createHoneySource() {
        return factory.createHoneySource().get();
    }

    public static Fluid createHoneyFlowing() {
        return factory.createHoneyFlowing().get();
    }

    public static Fluid createCryofluidSource() {
        return factory.createCryofluidSource().get();
    }

    public static Fluid createCryofluidFlowing() {
        return factory.createCryofluidFlowing().get();
    }

    /** The defaults are the plain common classes, which is exactly what Fabric wants. */
    public interface Factory {

        default Supplier<Fluid> createLatexSource() {
            return LatexFluid.Source::new;
        }

        default Supplier<Fluid> createLatexFlowing() {
            return LatexFluid.Flowing::new;
        }

        default Supplier<Fluid> createHoneySource() {
            return HoneyFluid.Source::new;
        }

        default Supplier<Fluid> createHoneyFlowing() {
            return HoneyFluid.Flowing::new;
        }

        default Supplier<Fluid> createCryofluidSource() {
            return CryofluidFluid.Source::new;
        }

        default Supplier<Fluid> createCryofluidFlowing() {
            return CryofluidFluid.Flowing::new;
        }
    }
}
