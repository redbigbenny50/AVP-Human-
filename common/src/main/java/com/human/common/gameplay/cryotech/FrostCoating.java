package com.human.common.gameplay.cryotech;

import com.human.common.gameplay.fluid.CryoFreezing;
import com.human.common.gameplay.freeze.FrozenSolid;
import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.tag.HumanEntityTypeTags;
import com.human.common.registry.tag.HumanItemTags;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * [stated] Dec 2 - the Cryo Station's Frost Coating: "Frost coating for melee weapons not ammo. The frost effect lasts
 * for a good number of its say 100 and it does 1.5x additional damage to mobs weak to cold and other effects you think
 * might be good". On any melee weapon, vanilla or another mod's, for one Cryogel.
 * <ul>
 * <li>Lasts {@link #HITS} landed hits, counted down by the tooltip ("Frost Coating: 84/100"); coating again tops it
 * back up, never stacks. The weapon shimmers while coated.</li>
 * <li>{@link #DAMAGE_MULTIPLIER}x damage to mobs weak to cold: the {@code avp_human:weak_to_cold} tag - the blaze,
 * magma cube and strider, avp_alien's nether strain, and the yautja ([stated] "Most yautja are weak to cold as well").
 * A mob carrying the {@link #COLD_RESISTANT} entity tag is left out - [stated] "A cold weather clan later" gets
 * it.</li>
 * <li>Every hit chills: a short Slowness and a little frost on the frost meter (never enough to freeze-damage), and it
 * puts out a mob on fire.</li>
 * <li>A mob at {@link #FREEZE_HEALTH} health or less has a {@link #FREEZE_CHANCE} chance a hit to be frozen solid - the
 * chem thrower's freeze ({@link FrozenSolid#forceFreeze}), so every freeze rule still holds (never a player, the nether
 * strain's freeze-or-burst, bosses that never freeze).</li>
 * <li>Cold-immune mobs - vanilla's freeze-immune ones, irradiated xenos, anyone in a full cryo suit or with a full cold
 * resistance gene - take none of it.</li>
 * </ul>
 * A hit is a melee blow by a player or a mob, with the coated weapon in its main hand. Applied in
 * {@code MixinLivingEntity_FrostCoating} (the damage, before armour, like the marine's bonus) and
 * {@code MixinLivingEntity_FrozenAttacker} (the chill, the freeze and the wear, after the hit lands).
 */
public final class FrostCoating {

    /** [stated] "say 100". */
    public static final int HITS = 100;

    /** [stated] "1.5x additional damage to mobs weak to cold". */
    public static final float DAMAGE_MULTIPLIER = 1.5F;

    /** A hit at this share of health or less may freeze the mob solid. */
    public static final float FREEZE_HEALTH = 0.20F;

    public static final float FREEZE_CHANCE = 0.25F;

    /** The chill: Slowness for this long, and this much on the frost meter. */
    public static final int SLOW_TICKS = 40;

    public static final int CHILL_TICKS = 40;

    /**
     * The entity tag (scoreboard tag, {@code /tag}) that takes a mob off the cold-weak list even though its type is on
     * it. [stated] Dec 2 - the yautja are one entity type whatever their clan; the cold-weather clan to come will carry
     * this.
     */
    public static final String COLD_RESISTANT = "avp_cold_resistant";

    /**
     * What a weapon carries: the hits left, and whether the coating turned on its shimmer (so it only takes off a
     * shimmer it put there).
     */
    public record Coat(
        int hits,
        boolean shimmer
    ) {

        public static final Codec<Coat> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                Codec.INT.fieldOf("hits").forGetter(Coat::hits),
                Codec.BOOL.optionalFieldOf("shimmer", false).forGetter(Coat::shimmer)
            ).apply(instance, Coat::new)
        );

        public static final StreamCodec<ByteBuf, Coat> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            Coat::hits,
            ByteBufCodecs.BOOL,
            Coat::shimmer,
            Coat::new
        );
    }

    private FrostCoating() {}

    /**
     * Whether {@code stack} is a melee weapon: a sword, axe, trident or mace (or a subclass, which covers most modded
     * swords and axes), anything in {@code avp_human:frost_coatable}, or any single item that is not a digging tool and
     * adds main hand attack damage (spears, daggers, other mods' weapons). Guns add none, so they are never coated.
     */
    public static boolean canCoat(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        var item = stack.getItem();

        if (
            item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem || item instanceof MaceItem
                || stack.is(HumanItemTags.FROST_COATABLE)
        ) {
            return true;
        }

        if (item instanceof DiggerItem || stack.getMaxStackSize() > 1 || stack.is(HumanItemTags.GUNS)) {
            return false;
        }

        var modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);

        for (var entry : modifiers.modifiers()) {
            if (
                entry.attribute().is(Attributes.ATTACK_DAMAGE) && entry.slot().test(EquipmentSlot.MAINHAND) && entry.modifier().amount() > 0
            ) {
                return true;
            }
        }

        return false;
    }

    public static @Nullable Coat coatOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }

        var coat = stack.get(HumanDataComponents.FROST_COATING.get());
        return coat == null || coat.hits() <= 0 ? null : coat;
    }

    /** {@return a copy of {@code weapon}, freshly coated, one of it} */
    public static ItemStack coat(ItemStack weapon) {
        var coated = weapon.copyWithCount(1);
        var old = coated.get(HumanDataComponents.FROST_COATING.get());
        // The shimmer: turned on only if nothing else had already decided whether it shines.
        var shimmer = old != null ? old.shimmer() : !coated.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);

        if (shimmer) {
            coated.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        coated.set(HumanDataComponents.FROST_COATING.get(), new Coat(HITS, shimmer));
        return coated;
    }

    /** {@return the coated weapon behind this hit, or null} A melee blow, the weapon in the attacker's main hand. */
    private static @Nullable ItemStack weaponOf(DamageSource source) {
        if (
            !(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker
                || !(source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) || source.is(
                    DamageTypes.MOB_ATTACK_NO_AGGRO
                ))
        ) {
            return null;
        }

        var weapon = attacker.getMainHandItem();
        return coatOf(weapon) != null ? weapon : null;
    }

    /** {@return whether the cold does nothing to this mob at all} */
    public static boolean isColdImmune(LivingEntity target) {
        return CryoFreezing.isImmune(target) || target.isInvulnerableTo(CryoFreezing.damageSource(target));
    }

    /** {@return whether this mob takes the coating's extra damage} */
    public static boolean isWeakToCold(LivingEntity target) {
        return target.getType().is(HumanEntityTypeTags.WEAK_TO_COLD) && !target.getTags().contains(COLD_RESISTANT) && !isColdImmune(target);
    }

    /** The damage a hit on {@code target} deals: {@link #DAMAGE_MULTIPLIER}x for a coated blow on a cold-weak mob. */
    public static float modifyDamage(LivingEntity target, DamageSource source, float amount) {
        if (target.level().isClientSide || weaponOf(source) == null || !isWeakToCold(target)) {
            return amount;
        }

        return amount * DAMAGE_MULTIPLIER;
    }

    /** After a coated blow has landed on {@code target}: the chill, the fire put out, the freeze, and one hit worn. */
    public static void afterHit(LivingEntity target, DamageSource source) {
        if (target.level().isClientSide) {
            return;
        }

        var weapon = weaponOf(source);

        if (weapon == null) {
            return;
        }

        wear(weapon);

        if (!target.isAlive() || isColdImmune(target)) {
            return;
        }

        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 0), source.getEntity());

        if (target.canFreeze()) {
            // Up to one tick short of frozen through: the frost shows, vanilla's freeze damage never starts.
            target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() - 1, target.getTicksFrozen() + CHILL_TICKS));
        }

        if (target.isOnFire()) {
            target.clearFire();
        }

        if (target.getHealth() <= target.getMaxHealth() * FREEZE_HEALTH && target.getRandom().nextFloat() < FREEZE_CHANCE) {
            FrozenSolid.forceFreeze(target);
        }
    }

    /** One hit with {@code weapon}: its coating wears down, and comes off after the last. */
    private static void wear(ItemStack weapon) {
        var coat = weapon.get(HumanDataComponents.FROST_COATING.get());

        if (coat == null) {
            return;
        }

        if (coat.hits() > 1) {
            weapon.set(HumanDataComponents.FROST_COATING.get(), new Coat(coat.hits() - 1, coat.shimmer()));
            return;
        }

        weapon.remove(HumanDataComponents.FROST_COATING.get());

        if (coat.shimmer()) {
            weapon.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        }
    }

    /** The tooltip lines, under the item's name; none for an uncoated item. */
    public static List<Component> tooltip(ItemStack stack) {
        var coat = coatOf(stack);

        if (coat == null) {
            return List.of();
        }

        return List.of(
            Component.translatable("tooltip.avp_human.frost_coating", coat.hits(), HITS).withStyle(ChatFormatting.AQUA),
            Component.translatable("tooltip.avp_human.frost_coating.bonus").withStyle(ChatFormatting.GRAY)
        );
    }
}
