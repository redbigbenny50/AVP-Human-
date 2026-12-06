package com.human.client.compat;

import com.blib.api.client.viewer.v1.BLibViewers;
import com.blib.api.client.viewer.v1.ViewerCategory;
import com.blib.api.client.viewer.v1.ViewerPage;
import com.blib.api.client.viewer.v1.ViewerSlot;
import com.human.Human;
import com.human.common.gameplay.cryotech.CryoStationJob;
import com.human.common.gameplay.cryotech.FrostCoating;
import com.human.common.registry.init.HumanCryotech;
import com.human.common.registry.init.item.HumanItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * [stated] Oct 24 - recipe viewers are part of every build. The Cryo Station's tab on JEI, REI and EMI alike (through
 * BLib's shared viewer layer), one page per job, read from {@link CryoStationJob} so it always matches the station:
 * <ul>
 * <li>powder snow bucket to a Cryofluid bucket;</li>
 * <li>water bucket and a Cryogel to a Cryofluid bucket;</li>
 * <li>slime ball to Cryogel;</li>
 * <li>a melee weapon and a Cryogel to the same weapon, Frost Coated - every coatable weapon cycles through it.</li>
 * </ul>
 */
public final class CryoViewers {

    public static final ResourceLocation CRYO_STATION = ResourceLocation.fromNamespaceAndPath(Human.MOD_ID, "cryo_station");

    private CryoViewers() {}

    public static void register() {
        BLibViewers.registerCategory(
            new ViewerCategory(
                CRYO_STATION,
                Component.literal("Cryo Station"),
                () -> new ItemStack(HumanCryotech.STATION_ITEM.get()),
                () -> List.of(new ItemStack(HumanCryotech.STATION_ITEM.get()))
            )
        );
        BLibViewers.registerPages(CryoViewers::pages);
    }

    private static List<ViewerPage> pages() {
        var pages = new ArrayList<ViewerPage>();
        var gel = new ItemStack(HumanItems.CRYOGEL.get());
        var fluid = new ItemStack(HumanItems.CRYOFLUID_BUCKET.get());
        var handOnly = Component.literal("By hand only - no hoppers or pipes.").withStyle(ChatFormatting.GRAY);

        pages.add(
            new ViewerPage(
                CRYO_STATION,
                List.of(ViewerSlot.of(new ItemStack(Items.POWDER_SNOW_BUCKET))),
                List.of(ViewerSlot.of(fluid)),
                List.of(Component.literal("Cryofluid tab: a powder snow bucket."), handOnly),
                CryoStationJob.CRYOFLUID.ticks()
            )
        );
        pages.add(
            new ViewerPage(
                CRYO_STATION,
                List.of(ViewerSlot.of(new ItemStack(Items.WATER_BUCKET)), ViewerSlot.of(gel)),
                List.of(ViewerSlot.of(fluid)),
                List.of(Component.literal("Cryofluid tab: a water bucket and a Cryogel."), handOnly),
                CryoStationJob.CRYOFLUID.ticks()
            )
        );
        pages.add(
            new ViewerPage(
                CRYO_STATION,
                List.of(ViewerSlot.of(new ItemStack(Items.SLIME_BALL))),
                List.of(ViewerSlot.of(gel)),
                List.of(Component.literal("Cryogel tab: a slime ball - no blue ice."), handOnly),
                CryoStationJob.CRYOGEL.ticks()
            )
        );

        var weapons = new ArrayList<ItemStack>();
        var coated = new ArrayList<ItemStack>();

        for (var item : BuiltInRegistries.ITEM) {
            var stack = new ItemStack(item);

            if (FrostCoating.canCoat(stack)) {
                weapons.add(stack);
                coated.add(FrostCoating.coat(stack));
            }
        }

        if (!weapons.isEmpty()) {
            pages.add(
                new ViewerPage(
                    CRYO_STATION,
                    List.of(ViewerSlot.of(weapons), ViewerSlot.of(gel)),
                    List.of(
                        ViewerSlot.of(coated)
                            .withTooltip(
                                Component.literal(FrostCoating.HITS + " hits: 1.5x damage to mobs weak to cold,")
                                    .withStyle(ChatFormatting.AQUA),
                                Component.literal("chills, puts out fire, may freeze a weak mob solid.").withStyle(ChatFormatting.AQUA)
                            )
                    ),
                    List.of(Component.literal("Frost Coating tab: any melee weapon and a Cryogel."), handOnly),
                    CryoStationJob.FROST_COATING.ticks()
                )
            );
        }

        return pages;
    }
}
