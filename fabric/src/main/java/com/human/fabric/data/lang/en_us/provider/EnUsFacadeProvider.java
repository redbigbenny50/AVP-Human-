package com.human.fabric.data.lang.en_us.provider;

import com.blib.api.common.block.v1.facade.FacadeShape;
import com.human.common.registry.init.HumanFacades;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

import java.util.Map;
import java.util.function.Consumer;

/** Names and the recipe-viewer information page for the plastic facades. */
public final class EnUsFacadeProvider {

    private static final Map<FacadeShape, String> NAMES = Map.ofEntries(
        Map.entry(FacadeShape.BLOCK, "Plastic Facade"),
        Map.entry(FacadeShape.SLAB, "Plastic Facade Slab"),
        Map.entry(FacadeShape.STAIRS, "Plastic Facade Stairs"),
        Map.entry(FacadeShape.SLOPE, "Plastic Facade Slope"),
        Map.entry(FacadeShape.HALF_SLOPE, "Plastic Facade Half Slope"),
        Map.entry(FacadeShape.OUTSIDE_CORNER, "Plastic Facade Outside Corner"),
        Map.entry(FacadeShape.HALF_OUTSIDE_CORNER, "Plastic Facade Half Outside Corner"),
        Map.entry(FacadeShape.INSIDE_CORNER, "Plastic Facade Inside Corner"),
        Map.entry(FacadeShape.HALF_INSIDE_CORNER, "Plastic Facade Half Inside Corner"),
        Map.entry(FacadeShape.TRIANGLE, "Plastic Facade Triangle"),
        Map.entry(FacadeShape.SLAB_TRIANGLE, "Plastic Facade Slab Triangle"),
        Map.entry(FacadeShape.VERTICAL_SLAB, "Plastic Facade Vertical Slab"),
        Map.entry(FacadeShape.VERTICAL_OUTSIDE_CORNER, "Plastic Facade Vertical Outside Corner"),
        Map.entry(FacadeShape.VERTICAL_INSIDE_CORNER, "Plastic Facade Vertical Inside Corner")
    );

    public static final Consumer<FabricLanguageProvider.TranslationBuilder> CONSUMER = builder -> {
        HumanFacades.blocks().forEach((shape, block) -> builder.add(block.get(), NAMES.get(shape)));

        builder.add("info.avp_human.plastic_facades.title", "Plastic Facades");
        builder.add(
            "info.avp_human.plastic_facades.cutting",
            "Cut any full plastic block into 4 Plastic Facades in a stonecutter. Cut a Plastic Facade again for the shapes: 2 of each half-height shape or vertical piece, or 1 of each other full-height shape."
        );
        builder.add(
            "info.avp_human.plastic_facades.shapes",
            "14 shapes: block, slab, stairs, full and half slope, full and half outside corner, full and half inside corner, full and slab triangle, and the vertical slab with its outside and inside corners."
        );
        builder.add(
            "info.avp_human.plastic_facades.placing",
            "The tall side faces away from you, like stairs. Corners, triangles and vertical corners go on the side of the face you click. A full slope placed where walls meet on two sides turns sideways into that corner. Facade stairs turn corners next to other facade stairs, as stairs do."
        );
        builder.add(
            "info.avp_human.plastic_facades.upside_down",
            "Click the underside of a block, or the upper half of its side, to place one upside down."
        );
        builder.add(
            "info.avp_human.plastic_facades.disguise",
            "Right-click a facade with a solid full block or glass (plain, tinted, coloured or industrial) to disguise it as that block. It keeps its shape, and the block is stored inside. Right-click again with a different block to swap: the old block comes back to you. Stairs and slabs give the look of the block they are made of. A block with a front, like a screen, faces you. A light block makes the facade glow."
        );
        builder.add(
            "info.avp_human.plastic_facades.undisguise",
            "Sneak and right-click with both hands empty to take the block back. A broken facade drops the block it holds."
        );
        builder.add(
            "info.avp_human.plastic_facades.pipes",
            "Pipes, cables and cryoconduits: right-click one with a facade to cover it, or right-click a placed facade with one to put it inside. It keeps working, and shows wherever the shape doesn't cover it. A cover takes a disguise, glows and turns stair corners like a placed facade."
        );
        builder.add(
            "info.avp_human.plastic_facades.pipes_break",
            "Breaking a covered pipe, cable or cryoconduit takes the facade off first and leaves it in place."
        );
        builder.add(
            "info.avp_human.plastic_facades.other_mods",
            "Other mods' pipes and cables take a facade cover the same way: Create, Pipez, Oritech, Refined Storage, Stellaris, Ad Astra, Mekanism, Thermal, AE2 and more. The cover stays on when a piston, a Create contraption or a Create Aeronautics machine moves the pipe. Add others in config/blib-facade-pipes.txt."
        );
        builder.add("info.avp_human.plastic_facades.acid", "Acid-proof, like all plastic.");
    };

    private EnUsFacadeProvider() {}
}
