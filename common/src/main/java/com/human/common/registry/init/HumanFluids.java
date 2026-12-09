package com.human.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import com.human.common.gameplay.fluid.HumanFluidFactory;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;

import java.util.function.Supplier;

/**
 * The mod's own fluids. Each is registered as a pair, source and flowing, that name each other, so they are separate
 * holders. {@code initialize()} must run before {@link com.human.common.registry.init.block.CoreBlocks} registers the
 * liquid blocks, because a block's constructor takes its source fluid.
 */
public class HumanFluids {

    public static final BLibRegistry<Fluid> REGISTRY = Human.MOD.registries().create(BuiltInRegistries.FLUID);

    /**
     * Typed as plain {@link Fluid}, not {@code LatexFluid.Source}: on NeoForge the registered object is a subclass from
     * {@link HumanFluidFactory}. Cast to {@link net.minecraft.world.level.material.FlowingFluid} for the flowing-fluid
     * API, which both loaders' classes satisfy.
     */
    public static final BLibHolder<Fluid> LATEX = create("latex", HumanFluidFactory::createLatexSource);

    public static final BLibHolder<Fluid> FLOWING_LATEX = create(
        "flowing_latex",
        HumanFluidFactory::createLatexFlowing
    );

    /** Honey, built the same way as latex. The press makes it; the freezer and time harden it. */
    public static final BLibHolder<Fluid> HONEY = create("honey", HumanFluidFactory::createHoneySource);

    public static final BLibHolder<Fluid> FLOWING_HONEY = create("flowing_honey", HumanFluidFactory::createHoneyFlowing);

    /** Cryofluid, the cryotube fuel. The press makes it from cryogel. */
    public static final BLibHolder<Fluid> CRYOFLUID = create("cryofluid", HumanFluidFactory::createCryofluidSource);

    public static final BLibHolder<Fluid> FLOWING_CRYOFLUID = create(
        "flowing_cryofluid",
        HumanFluidFactory::createCryofluidFlowing
    );

    private static <T extends Fluid> BLibHolder<T> create(String path, Supplier<T> fluidSupplier) {
        return REGISTRY.createHolder(path, fluidSupplier);
    }

    public static void initialize() {
        REGISTRY.registerAll();
    }
}
