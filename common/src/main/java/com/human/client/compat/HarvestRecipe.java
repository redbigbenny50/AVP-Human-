package com.human.client.compat;

import com.human.common.gameplay.harvest.HarvestGenes;
import com.human.common.gameplay.harvest.SubstanceBucketItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * The harvest genes for JEI, REI and EMI (one shared list, like DryingRecipe): what each harvest gene gives, the
 * substance bucket emptying back into items in a crafting grid, and a slime bucket placing its block. [stated] Oct 24 -
 * every new item, drop and conversion gets its recipe-viewer page in the same build.
 */
public record HarvestRecipe(
    List<ItemStack> inputs,
    Component how,
    List<ItemStack> outputs
) {

    public static List<HarvestRecipe> all() {
        var rows = new java.util.ArrayList<>(general());
        rows.addAll(perMob());
        return rows;
    }

    /**
     * [stated] Nov 13 - one row per mob product: its spawn egg and the tool in, what it gives out. Read from the
     * harvest table the server sends with its recipes (HarvestTableRecipe), so data packs' products show up too.
     */
    private static List<HarvestRecipe> perMob() {
        var rows = new java.util.ArrayList<HarvestRecipe>();
        var level = net.minecraft.client.Minecraft.getInstance().level;

        if (level == null) {
            return rows;
        }

        for (var holder : level.getRecipeManager().getAllRecipesFor(com.human.common.registry.init.HumanRecipes.HARVEST_TABLE_TYPE.get())) {
            for (var entry : holder.value().entries()) {
                var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(entry.entity()).orElse(null);
                var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(entry.item()).orElse(null);
                var tool = toolItem(entry.tool());

                if (type == null || item == null || tool == null) {
                    continue;
                }

                var inputs = new java.util.ArrayList<ItemStack>();
                var egg = net.minecraft.world.item.SpawnEggItem.byId(type);
                if (egg != null) {
                    inputs.add(new ItemStack(egg));
                }
                inputs.add(new ItemStack(tool));

                rows.add(
                    new HarvestRecipe(
                        inputs,
                        Component.literal(verb(entry.tool()) + " on a ").append(type.getDescription()),
                        List.of(new ItemStack(item, Math.max(1, entry.max())))
                    )
                );
            }
        }

        return rows;
    }

    private static net.minecraft.world.item.@org.jetbrains.annotations.Nullable Item toolItem(String tool) {
        return switch (tool) {
            case "brush" -> Items.BRUSH;
            case "shear" -> Items.SHEARS;
            case "bowl" -> Items.BOWL;
            case "milk" -> Items.BUCKET;
            default -> null;
        };
    }

    private static String verb(String tool) {
        return switch (tool) {
            case "brush" -> "Brush";
            case "shear" -> "Shears";
            case "bowl" -> "Bowl";
            default -> "Bucket";
        };
    }

    private static List<HarvestRecipe> general() {
        var slime = SubstanceBucketItem.of(Items.SLIME_BALL);
        var ink = SubstanceBucketItem.of(Items.INK_SAC);

        return List.of(
            new HarvestRecipe(
                List.of(new ItemStack(Items.BUCKET)),
                Component.literal("Bucket on a Milkable mob (Milk, or no substance)"),
                List.of(HarvestGenes.Substance.MILK.result())
            ),
            new HarvestRecipe(
                List.of(new ItemStack(Items.BUCKET)),
                Component.literal("Bucket on a Milkable mob with Slime"),
                List.of(slime)
            ),
            new HarvestRecipe(
                List.of(new ItemStack(Items.BUCKET)),
                Component.literal("Bucket on a Milkable mob with Honey"),
                List.of(HarvestGenes.Substance.HONEY.result())
            ),
            new HarvestRecipe(
                List.of(new ItemStack(Items.BUCKET)),
                Component.literal("Bucket on a Milkable mob with Ink"),
                List.of(ink)
            ),
            new HarvestRecipe(
                List.of(new ItemStack(Items.BOWL)),
                Component.literal("Bowl on a Bowl-feeding mob: passive, else suspicious"),
                List.of(new ItemStack(Items.MUSHROOM_STEW), new ItemStack(Items.SUSPICIOUS_STEW))
            ),
            new HarvestRecipe(
                List.of(new ItemStack(Items.SHEARS)),
                Component.literal("Shears on a Shearable mob: wool if fluffy, else leather"),
                List.of(new ItemStack(Items.WHITE_WOOL, 2), new ItemStack(Items.LEATHER, 2))
            ),
            new HarvestRecipe(
                List.of(new ItemStack(Items.BRUSH)),
                Component.literal("Brush on a Brushable mob"),
                List.of(new ItemStack(Items.ARMADILLO_SCUTE))
            ),
            new HarvestRecipe(List.of(), Component.literal("An Egg-laying mob lays on its own"), List.of(new ItemStack(Items.EGG))),
            new HarvestRecipe(
                List.of(slime),
                Component.literal("Alone in a crafting grid"),
                List.of(new ItemStack(Items.SLIME_BALL, 9), new ItemStack(Items.BUCKET))
            ),
            new HarvestRecipe(
                List.of(ink),
                Component.literal("Alone in a crafting grid"),
                List.of(new ItemStack(Items.INK_SAC, 9), new ItemStack(Items.BUCKET))
            ),
            new HarvestRecipe(
                List.of(slime),
                Component.literal("Use on a block to place it"),
                List.of(new ItemStack(Items.SLIME_BLOCK))
            )
        );
    }
}
