package com.human.common.gameplay.aquarium;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

import java.util.HashMap;
import java.util.Map;

/**
 * Nov 2 - how long a tank a creature needs. [stated] Nov 2: a creature fits when the tank's longest side is at least
 * one and a half times its length in the tank, where it is drawn at 65%. [stated] Nov 28: the largest tank is now 20
 * long (it was 7), so whale sharks and giant squid fit the big tanks.
 * <p>
 * The lengths below are each creature's in-tank length in blocks (65% of its model's longest horizontal extent),
 * MEASURED from the model each entity's renderer actually loads in Hybrid Aquatic 1.7.4 and Ben's Sharks 1.2.6 - not
 * estimated. Any other creature (vanilla, other mods) uses its hitbox width instead, which for every vanilla fish needs
 * a tank of 1.
 * </p>
 */
public final class AquariumSizes {

    /** [stated] Nov 28: tanks are at most 20 long (7 before). Follows {@link AquariumFormation#MAX_LONG}. */
    public static final int LONGEST_TANK = AquariumFormation.MAX_LONG;

    private static final Map<String, Float> LENGTHS = build();

    private AquariumSizes() {}

    /** The tank length a creature needs: at least 1. More than {@link #LONGEST_TANK} means it fits no tank. */
    public static int requiredLength(EntityType<?> type) {
        var length = LENGTHS.get(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        var inTank = length != null ? length : type.getWidth() * AquariumCreatures.TANK_SCALE;
        return Math.max(1, (int) Math.ceil(inTank * 1.5F - 1.0E-4F));
    }

    /** True when a tank whose longest side is {@code longestSide} can hold this creature. */
    public static boolean fits(EntityType<?> type, int longestSide) {
        return requiredLength(type) <= longestSide;
    }

    private static Map<String, Float> build() {
        var m = new HashMap<String, Float>();
        m.put("hybrid_aquatic:african_butterflyfish", 0.53F);
        m.put("hybrid_aquatic:anglerfish", 0.56F);
        m.put("hybrid_aquatic:argonaut", 3.6F);
        m.put("hybrid_aquatic:arrow_squid", 1.1F);
        m.put("hybrid_aquatic:barracuda", 2.36F);
        m.put("hybrid_aquatic:barrel_jellyfish", 0.49F);
        m.put("hybrid_aquatic:barreleye", 0.35F);
        m.put("hybrid_aquatic:basking_shark", 3.68F);
        m.put("hybrid_aquatic:beakling", 1.18F);
        m.put("hybrid_aquatic:betta", 0.4F);
        m.put("hybrid_aquatic:big_red_jellyfish", 0.85F);
        m.put("hybrid_aquatic:blobfish", 1.14F);
        m.put("hybrid_aquatic:blowfish", 0.45F);
        m.put("hybrid_aquatic:blue_jellyfish", 0.45F);
        m.put("hybrid_aquatic:box_jellyfish", 0.16F);
        m.put("hybrid_aquatic:boxfish", 0.36F);
        m.put("hybrid_aquatic:bull_shark", 3.15F);
        m.put("hybrid_aquatic:carp", 0.69F);
        m.put("hybrid_aquatic:cepheidae_jellyfish", 0.49F);
        m.put("hybrid_aquatic:cichlid", 0.57F);
        m.put("hybrid_aquatic:clownfish", 0.39F);
        m.put("hybrid_aquatic:coconut_crab", 0.43F);
        m.put("hybrid_aquatic:coelacanth", 1.26F);
        m.put("hybrid_aquatic:colossal_squid", 4.51F);
        m.put("hybrid_aquatic:comb_jelly", 0.37F);
        m.put("hybrid_aquatic:corydora", 0.57F);
        m.put("hybrid_aquatic:cosmic_jellyfish", 0.28F);
        m.put("hybrid_aquatic:crayfish", 0.43F);
        m.put("hybrid_aquatic:crown_jellyfish", 0.71F);
        m.put("hybrid_aquatic:cuttlefish", 0.69F);
        m.put("hybrid_aquatic:damselfish", 0.33F);
        m.put("hybrid_aquatic:danio", 0.28F);
        m.put("hybrid_aquatic:decorator_crab", 0.67F);
        m.put("hybrid_aquatic:discus", 0.31F);
        m.put("hybrid_aquatic:dragonfish", 1.12F);
        m.put("hybrid_aquatic:dugong", 3.33F);
        m.put("hybrid_aquatic:dungeness_crab", 0.3F);
        m.put("hybrid_aquatic:fangtooth", 0.57F);
        m.put("hybrid_aquatic:fiddler_crab", 0.26F);
        m.put("hybrid_aquatic:firefly_squid", 0.73F);
        m.put("hybrid_aquatic:firework_jellyfish", 0.49F);
        m.put("hybrid_aquatic:flashlight_fish", 0.37F);
        m.put("hybrid_aquatic:flower_crab", 0.43F);
        m.put("hybrid_aquatic:flying_fish", 0.51F);
        m.put("hybrid_aquatic:frilled_shark", 1.62F);
        m.put("hybrid_aquatic:garden_eel", 0.28F);
        m.put("hybrid_aquatic:ghost_crab", 0.35F);
        m.put("hybrid_aquatic:giant_isopod", 0.61F);
        m.put("hybrid_aquatic:giant_squid", 5.53F);
        m.put("hybrid_aquatic:goblin_shark", 2.89F);
        m.put("hybrid_aquatic:golden_dorado", 1.54F);
        m.put("hybrid_aquatic:goldfish", 0.65F);
        m.put("hybrid_aquatic:gourami", 0.37F);
        m.put("hybrid_aquatic:great_white_shark", 2.96F);
        m.put("hybrid_aquatic:hagfish", 0.77F);
        m.put("hybrid_aquatic:hammerhead_shark", 1.93F);
        m.put("hybrid_aquatic:hatchetfish", 0.49F);
        m.put("hybrid_aquatic:hermit_crab", 0.33F);
        m.put("hybrid_aquatic:herring", 0.59F);
        m.put("hybrid_aquatic:horseshoe_crab", 0.47F);
        m.put("hybrid_aquatic:hound_shark", 1.72F);
        m.put("hybrid_aquatic:john_dory", 0.53F);
        m.put("hybrid_aquatic:lantern_shark", 1.12F);
        m.put("hybrid_aquatic:lightfoot_crab", 0.43F);
        m.put("hybrid_aquatic:lionfish", 0.65F);
        m.put("hybrid_aquatic:lions_mane_jellyfish", 2.44F);
        m.put("hybrid_aquatic:lobster", 0.58F);
        m.put("hybrid_aquatic:mackerel", 0.57F);
        m.put("hybrid_aquatic:mahi", 1.37F);
        m.put("hybrid_aquatic:manatee", 3.49F);
        m.put("hybrid_aquatic:manta_ray", 2.76F);
        m.put("hybrid_aquatic:mauve_stinger", 0.24F);
        m.put("hybrid_aquatic:moon_jellyfish", 0.2F);
        m.put("hybrid_aquatic:moray_eel", 1.26F);
        m.put("hybrid_aquatic:nautilus", 0.57F);
        m.put("hybrid_aquatic:needlefish", 1.02F);
        m.put("hybrid_aquatic:nomura_jellyfish", 1.38F);
        m.put("hybrid_aquatic:oarfish", 3.66F);
        m.put("hybrid_aquatic:ocean_sunfish", 2.23F);
        m.put("hybrid_aquatic:octopus", 0.73F);
        m.put("hybrid_aquatic:opah", 0.87F);
        m.put("hybrid_aquatic:orca", 4.27F);
        m.put("hybrid_aquatic:otter", 0.83F);
        m.put("hybrid_aquatic:parrotfish", 0.65F);
        m.put("hybrid_aquatic:pearlfish", 0.45F);
        m.put("hybrid_aquatic:piranha", 0.36F);
        m.put("hybrid_aquatic:pleco", 1.54F);
        m.put("hybrid_aquatic:pupfish", 0.39F);
        m.put("hybrid_aquatic:ratfish", 0.77F);
        m.put("hybrid_aquatic:rockfish", 0.55F);
        m.put("hybrid_aquatic:sand_tiger_shark", 2.7F);
        m.put("hybrid_aquatic:scalyfoot_snail", 0.61F);
        m.put("hybrid_aquatic:sea_angel", 0.37F);
        m.put("hybrid_aquatic:sea_bass", 0.69F);
        m.put("hybrid_aquatic:sea_cucumber", 0.57F);
        m.put("hybrid_aquatic:sea_nettle", 0.57F);
        m.put("hybrid_aquatic:sea_slug", 0.49F);
        m.put("hybrid_aquatic:sea_urchin", 0.57F);
        m.put("hybrid_aquatic:seadragon", 0.63F);
        m.put("hybrid_aquatic:seahorse", 0.2F);
        m.put("hybrid_aquatic:shiner", 1.02F);
        m.put("hybrid_aquatic:shrimp", 0.41F);
        m.put("hybrid_aquatic:sixgill_shark", 3.17F);
        m.put("hybrid_aquatic:sleeper_shark", 3.13F);
        m.put("hybrid_aquatic:slickhead", 1.79F);
        m.put("hybrid_aquatic:snailfish", 0.53F);
        m.put("hybrid_aquatic:spider_crab", 0.8F);
        m.put("hybrid_aquatic:squirrelfish", 0.33F);
        m.put("hybrid_aquatic:starfish", 0.4F);
        m.put("hybrid_aquatic:stingray", 0.65F);
        m.put("hybrid_aquatic:stonefish", 0.49F);
        m.put("hybrid_aquatic:sunfish", 0.65F);
        m.put("hybrid_aquatic:surgeonfish", 0.53F);
        m.put("hybrid_aquatic:tetra", 0.28F);
        m.put("hybrid_aquatic:thresher_shark", 1.94F);
        m.put("hybrid_aquatic:tiger_barb", 0.37F);
        m.put("hybrid_aquatic:trevally", 0.73F);
        m.put("hybrid_aquatic:triggerfish", 0.73F);
        m.put("hybrid_aquatic:tripod_fish", 0.98F);
        m.put("hybrid_aquatic:trout", 1.62F);
        m.put("hybrid_aquatic:tuna", 2.03F);
        m.put("hybrid_aquatic:umbrella_octopus", 0.49F);
        m.put("hybrid_aquatic:vampire_crab", 0.35F);
        m.put("hybrid_aquatic:vampire_squid", 1.02F);
        m.put("hybrid_aquatic:viperfish", 0.98F);
        m.put("hybrid_aquatic:whale_shark", 5.06F);
        m.put("hybrid_aquatic:wrasse", 0.93F);
        m.put("hybrid_aquatic:yeti_crab", 0.33F);
        // vanilla models are built in code, not files: lengths from their model dimensions (dolphin ~40 px nose to tail
        // fin, adult turtle ~26 px shell and head)
        m.put("minecraft:dolphin", 1.63F);
        m.put("minecraft:turtle", 1.06F);
        m.put("benssharks:barracuda", 1.38F);
        m.put("benssharks:blacktip_reef_shark", 1.5F);
        m.put("benssharks:bonnethead_shark", 1.34F);
        m.put("benssharks:cookiecutter_shark", 1.22F);
        m.put("benssharks:krill", 0.28F);
        m.put("benssharks:pilot_fish", 0.61F);
        m.put("benssharks:remora", 1.14F);
        return m;
    }
}
