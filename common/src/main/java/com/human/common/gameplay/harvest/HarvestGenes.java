package com.human.common.gameplay.harvest;

import com.blib.api.common.data_sync.v1.model.DataUser;
import com.human.common.gameplay.entity.manager.GeneContainer;
import com.human.common.gameplay.gene.Gene;
import com.human.common.gameplay.gene.Genes;
import com.human.common.model.GeneCarrier;
import com.human.common.network.packet.C2SHarvestPickPayload;
import com.human.common.network.packet.S2COpenHarvestWheelPayload;
import com.human.common.registry.init.HumanHarvest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SuspiciousEffectHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Harvest genes (team-reviewed design, Oct 25/26; products and brushing [stated] Nov 13). Any mob can carry them, xenos
 * included ([stated] "yes because its hilarious") - but never undead, constructs, spirits or bosses, which carry no
 * genes at all.
 * <ul>
 * <li><b>Action genes</b> say HOW: Milkable (bucket), Bowl-feeding (bowl), Shearable (shears), Brushable (brush),
 * Egg-laying (on its own).</li>
 * <li><b>What comes out</b>: a bucket draws the carrier's substance genes (Milk, Slime, Honey, Ink) and any bucket
 * product genes; shears, brush and bowl give the carrier's PRODUCT genes for that tool (an armadillo's scutes injected
 * into a pig), and with none, what the carrier's own species gives (its harvest_products file, else the defaults - see
 * HarvestProducts).</li>
 * <li>More than one thing for a tool: using it opens a selection wheel to pick one - any tool, not only the
 * bucket.</li>
 * <li><b>Cooldown:</b> each action gene has its own: 2 minutes at the lowest dose, shrinking to 30 seconds at the cap.
 * Egg-laying uses the same timer as its laying interval.</li>
 * <li>Where vanilla already does exactly the same thing (milking a cow or goat, shearing a sheep, a bowl on a
 * mooshroom, brushing an armadillo, a chicken laying) vanilla is left alone.</li>
 * </ul>
 */
public final class HarvestGenes {

    public static final int COOLDOWN_BASE_TICKS = 2 * 60 * 20;

    public static final int COOLDOWN_FLOOR_TICKS = 30 * 20;

    /** How far the player may be from the mob when the wheel's pick arrives. */
    private static final double PICK_RANGE_SQR = 8.0 * 8.0;

    /** ⚠ New tools go at the END: cooldowns are saved by ordinal. */
    public enum Tool {

        BUCKET(1, Genes.MILKABLE),
        BOWL(2, Genes.BOWL_FEEDING),
        SHEARS(4, Genes.SHEARABLE),
        EGGS(8, Genes.EGG_LAYING),
        BRUSH(16, Genes.BRUSHABLE);

        public final int bit;

        public final Gene gene;

        Tool(int bit, Gene gene) {
            this.bit = bit;
            this.gene = gene;
        }

        public static @Nullable Tool of(ItemStack held) {
            if (held.is(Items.BUCKET)) {
                return BUCKET;
            }
            if (held.is(Items.BOWL)) {
                return BOWL;
            }
            if (held.is(Items.SHEARS)) {
                return SHEARS;
            }
            if (held.is(Items.BRUSH)) {
                return BRUSH;
            }
            return null;
        }

        public static @Nullable Tool byOrdinal(int ordinal) {
            var values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
        }
    }

    /** What a bucket can draw. Order is the wheel's order. */
    public enum Substance {

        MILK(Genes.MILK),
        SLIME(Genes.SLIME),
        HONEY(Genes.HONEY),
        INK(Genes.INK);

        public final Gene gene;

        Substance(Gene gene) {
            this.gene = gene;
        }

        public static @Nullable Substance byOrdinal(int ordinal) {
            var values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
        }

        /** What a bucket comes back as. */
        public ItemStack result() {
            return switch (this) {
                case MILK -> new ItemStack(Items.MILK_BUCKET);
                case HONEY -> new ItemStack(com.human.common.registry.init.item.HumanItems.HONEY_BUCKET.get());
                case SLIME -> SubstanceBucketItem.of(Items.SLIME_BALL);
                case INK -> SubstanceBucketItem.of(Items.INK_SAC);
            };
        }
    }

    /**
     * One thing a tool can get from this mob: the item the wheel shows, and how to make the real stack (a count range,
     * a suspicious stew's random effect).
     */
    public record Option(
        Item shown,
        java.util.function.Function<RandomSource, ItemStack> make
    ) {}

    private HarvestGenes() {}

    // ---------------------------------------------------------------- what a mob carries

    public static boolean carries(GeneContainer container, Gene gene) {
        return container.getActiveGeneMap().getValue(gene) > 0;
    }

    /** The bucket substances this mob carries, in wheel order. */
    public static List<Substance> substances(GeneContainer container) {
        var list = new ArrayList<Substance>();
        for (var substance : Substance.values()) {
            if (carries(container, substance.gene)) {
                list.add(substance);
            }
        }
        return list;
    }

    /**
     * Everything this tool can get from this mob, in a stable order (so the wheel's pick means the same thing on both
     * ends). Empty when the mob gives nothing for it.
     */
    public static List<Option> options(LivingEntity target, GeneContainer container, Tool tool) {
        var options = new ArrayList<Option>();

        if (tool == Tool.BUCKET) {
            for (var substance : substances(container)) {
                options.add(new Option(substance.result().getItem(), $ -> substance.result()));
            }
        }

        for (var item : HarvestProductGenes.carried(container, tool)) {
            options.add(new Option(item, random -> finish(new ItemStack(item, defaultCount(tool, random)), random)));
        }

        if (options.isEmpty()) {
            if (tool == Tool.BUCKET) {
                // Milkable with no substance and no product: plain milk, as before.
                options.add(new Option(Items.MILK_BUCKET, $ -> new ItemStack(Items.MILK_BUCKET)));
            } else {
                var own = HarvestProducts.productFor(target.getType(), tool);
                var item = own == null ? null : own.resolve();
                if (item != null) {
                    options.add(new Option(item, own::roll));
                }
            }
        }

        return options;
    }

    private static int defaultCount(Tool tool, RandomSource random) {
        return tool == Tool.SHEARS ? 1 + random.nextInt(2) : 1;
    }

    /** Last touches on a harvested stack: a suspicious stew gets a random flower's effect, as vanilla's do. */
    static ItemStack finish(ItemStack stack, RandomSource random) {
        if (stack.is(Items.SUSPICIOUS_STEW) && !stack.has(DataComponents.SUSPICIOUS_STEW_EFFECTS)) {
            var holders = SuspiciousEffectHolder.getAllEffectHolders();
            if (!holders.isEmpty()) {
                stack.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, holders.get(random.nextInt(holders.size())).getSuspiciousEffects());
            }
        }
        return stack;
    }

    /**
     * The tools this mob answers to through its genes, as {@link Tool} bits - leaving out what vanilla already does the
     * same way, so a bred cow with Milkable + Milk is still milked by vanilla.
     */
    public static int toolMask(LivingEntity entity, GeneContainer container) {
        var mask = 0;

        if (carries(container, Genes.MILKABLE)) {
            var substances = substances(container);
            var products = HarvestProductGenes.carried(container, Tool.BUCKET);
            var plainMilk = products.isEmpty() && (substances.isEmpty() || (substances.size() == 1 && substances
                .getFirst() == Substance.MILK));
            if (!(plainMilk && (entity instanceof Cow || entity instanceof Goat))) {
                mask |= Tool.BUCKET.bit;
            }
        }

        if (
            carries(container, Genes.BOWL_FEEDING) && !(entity instanceof MushroomCow && HarvestProductGenes.carried(container, Tool.BOWL)
                .isEmpty())
        ) {
            mask |= Tool.BOWL.bit;
        }

        if (
            carries(container, Genes.SHEARABLE) && !(entity instanceof Sheep && HarvestProductGenes.carried(container, Tool.SHEARS)
                .isEmpty())
        ) {
            mask |= Tool.SHEARS.bit;
        }

        if (
            carries(container, Genes.BRUSHABLE) && !(entity instanceof Armadillo && HarvestProductGenes.carried(container, Tool.BRUSH)
                .isEmpty())
        ) {
            mask |= Tool.BRUSH.bit;
        }

        return mask;
    }

    /** Keeps the synced tool flag in step with the genes. Called by GeneManager whenever the active genes change. */
    public static void refreshSyncedMask(LivingEntity entity, GeneContainer container) {
        if (!(entity instanceof DataUser user)) {
            return;
        }

        var mask = toolMask(entity, container);
        var key = HumanHarvest.ENTITY_HARVEST_TOOLS.get();

        if (!java.util.Objects.equals(user.getDataContainer().get(key), mask)) {
            user.getDataContainer().set(key, mask);
        }
    }

    /** The synced flag, readable on either side. */
    public static int syncedMask(LivingEntity entity) {
        if (!(entity instanceof DataUser user)) {
            return 0;
        }
        var value = user.getDataContainer().get(HumanHarvest.ENTITY_HARVEST_TOOLS.get());
        return value == null ? 0 : value;
    }

    /**
     * Cooldown for an action gene at this concentration: 2 minutes at the lowest dose down to 30 seconds at the cap.
     */
    public static int cooldownTicks(GeneContainer container, Gene actionGene) {
        var fraction = Math.clamp(container.getActiveGeneMap().getValue(actionGene) / Genes.cap(actionGene), 0.0, 1.0);
        return (int) Math.round(COOLDOWN_BASE_TICKS + (COOLDOWN_FLOOR_TICKS - COOLDOWN_BASE_TICKS) * fraction);
    }

    // ---------------------------------------------------------------- using a tool on a mob (server)

    /**
     * Server side of a click with {@code tool}. Returns true when the click was the harvest's (whether or not anything
     * came out), so the caller can claim it.
     */
    public static boolean interact(Player player, InteractionHand hand, LivingEntity target, Tool tool) {
        if (!(target instanceof GeneCarrier carrier)) {
            return false;
        }

        var manager = carrier.getOrCreateGeneManager();
        var container = manager.getGeneContainer();

        if ((toolMask(target, container) & tool.bit) == 0) {
            return false;
        }

        var remaining = manager.getHarvestCooldownRemaining(tool);
        if (remaining > 0) {
            // TODO: Use proper translatable here.
            player.displayClientMessage(Component.literal("Not ready to harvest yet (" + ((remaining + 19) / 20) + "s)."), true);
            return true;
        }

        var options = options(target, container, tool);

        if (options.isEmpty()) {
            // TODO: Use proper translatable here.
            player.displayClientMessage(Component.literal("Nothing to harvest."), true);
            return true;
        }

        if (options.size() > 1 && player instanceof ServerPlayer serverPlayer) {
            var ids = new StringBuilder();
            for (var option : options) {
                if (!ids.isEmpty()) {
                    ids.append(';');
                }
                ids.append(BuiltInRegistries.ITEM.getKey(option.shown()));
            }
            com.human.Human.MOD.networking()
                .sendToClient(serverPlayer, new S2COpenHarvestWheelPayload(target.getId(), tool.ordinal(), hand.ordinal(), ids.toString()));
            return true;
        }

        harvest(player, hand, target, tool, options.getFirst());
        return true;
    }

    /** Hands one option over, the way its tool does, and starts the tool's cooldown. */
    private static void harvest(Player player, InteractionHand hand, LivingEntity target, Tool tool, Option option) {
        var manager = ((GeneCarrier) target).getOrCreateGeneManager();
        var result = option.make().apply(target.getRandom());

        switch (tool) {
            case BUCKET -> {
                give(player, hand, result);
                target.playSound(
                    result.is(com.human.common.registry.init.item.HumanItems.HONEY_BUCKET.get())
                        ? SoundEvents.BEEHIVE_DRIP
                        : SoundEvents.COW_MILK,
                    1.0F,
                    1.0F
                );
            }
            case BOWL -> {
                give(player, hand, result);
                target.playSound(SoundEvents.MOOSHROOM_MILK, 1.0F, 1.0F);
            }
            case SHEARS -> {
                target.spawnAtLocation(result, 1.0F);
                target.level().playSound(null, target, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.0F);
                player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            case BRUSH -> {
                target.spawnAtLocation(result, 1.0F);
                target.level().playSound(null, target, SoundEvents.ARMADILLO_BRUSH, SoundSource.PLAYERS, 1.0F, 1.0F);
                player.getItemInHand(hand).hurtAndBreak(16, player, LivingEntity.getSlotForHand(hand));
            }
            case EGGS -> {
                return;
            }
        }

        manager.startHarvestCooldown(tool, cooldownTicks(manager.getGeneContainer(), tool.gene));
    }

    private static void give(Player player, InteractionHand hand, ItemStack result) {
        var held = player.getItemInHand(hand);
        player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, result));
    }

    /**
     * The wheel's pick. ⚠ Re-checks everything: the player, the tool in hand, the mob, the option (worked out again, so
     * a stale or forged index can only ever pick something the mob really gives) and the cooldown.
     */
    public static void handlePick(C2SHarvestPickPayload payload, Player player) {
        var tool = Tool.byOrdinal(payload.tool());
        var hand = payload.hand() == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;

        if (tool == null || Tool.of(player.getItemInHand(hand)) != tool) {
            return;
        }

        if (!(player.level().getEntity(payload.entityId()) instanceof LivingEntity target) || !target.isAlive()) {
            return;
        }

        if (player.distanceToSqr(target) > PICK_RANGE_SQR || !(target instanceof GeneCarrier carrier)) {
            return;
        }

        var manager = carrier.getOrCreateGeneManager();
        var container = manager.getGeneContainer();

        if ((toolMask(target, container) & tool.bit) == 0 || manager.getHarvestCooldownRemaining(tool) > 0) {
            return;
        }

        var options = options(target, container, tool);

        if (payload.index() < 0 || payload.index() >= options.size()) {
            return;
        }

        harvest(player, hand, target, tool, options.get(payload.index()));
    }

    // ---------------------------------------------------------------- egg-laying (once a second, from GeneManager)

    /** Lays an egg when its timer is up. Chickens are left to vanilla. */
    public static void tickEggLaying(LivingEntity entity) {
        if (entity instanceof Chicken || !(entity instanceof GeneCarrier carrier) || entity.isBaby()) {
            return;
        }

        var manager = carrier.getOrCreateGeneManager();
        var container = manager.getGeneContainer();

        if (!carries(container, Genes.EGG_LAYING) || manager.getHarvestCooldownRemaining(Tool.EGGS) > 0) {
            return;
        }

        entity.playSound(SoundEvents.CHICKEN_EGG, 1.0F, (entity.getRandom().nextFloat() - entity.getRandom().nextFloat()) * 0.2F + 1.0F);
        entity.spawnAtLocation(Items.EGG);
        manager.startHarvestCooldown(Tool.EGGS, cooldownTicks(container, Genes.EGG_LAYING));
    }
}
