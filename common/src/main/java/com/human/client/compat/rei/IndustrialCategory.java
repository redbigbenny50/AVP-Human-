package com.human.client.compat.rei;

import com.human.Human;
import com.human.HumanResources;
import com.human.common.registry.init.HumanBlocks;
import com.human.common.registry.init.item.HumanBlockItems;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public class IndustrialCategory implements DisplayCategory<IndustrialDisplay> {

    public static final ResourceLocation TEXTURE = HumanResources.location("textures/gui/container/industrial_furnace_gui.png");

    public static final CategoryIdentifier<IndustrialDisplay> INDUSTRIAL_FURNACE =
        CategoryIdentifier.of(Human.MOD_ID, "industrial_furnace_gui");

    @Override
    public CategoryIdentifier<? extends IndustrialDisplay> getCategoryIdentifier() {
        return INDUSTRIAL_FURNACE;
    }

    @Override
    public Component getTitle() {
        return HumanBlocks.INDUSTRIAL_FURNACE.get().getName();
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(HumanBlockItems.INDUSTRIAL_FURNACE_BLOCK.get().getDefaultInstance());
    }

    @Override
    public List<Widget> setupDisplay(IndustrialDisplay display, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<>();

        widgets.add(Widgets.createRecipeBase(bounds));

        var centerX = bounds.getCenterX();
        var centerY = bounds.getCenterY();
        var inputX = centerX - 28;
        var outputX = centerX + 28;
        var slotY = centerY - 9;

        widgets.add(
            Widgets.createSlot(new Point(inputX, slotY))
                .entries(display.getInputEntries().getFirst())
                .markInput()
        );

        widgets.add(
            Widgets.createSlot(new Point(outputX, slotY))
                .entries(display.getOutputEntries().getFirst())
                .markOutput()
        );

        widgets.add(
            Widgets.createArrow(new Point(centerX - 9, slotY))
                .animationDurationTicks(40)
        );

        return widgets;
    }

    @Override
    public int getDisplayHeight() {
        return 90;
    }
}
