package com.human.common.gameplay.item;

import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

/**
 * A short blade that fights from either hand. Extends {@link SwordItem} so everything that asks "is this a sword"
 * (cobwebs, enchantments, trades) keeps working. The dagger behaviour comes from the {@code avp_human:daggers} tag, so
 * other mods' daggers join in by being tagged.
 */
public class DaggerItem extends SwordItem {

    public DaggerItem(Tier tier, Properties properties) {
        super(tier, properties);
    }
}
