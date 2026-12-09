package com.human.common.gameplay.head;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

/**
 * The human head item: placed on the floor or a wall, and worn like a player head (avp_human's renderer draws it where
 * a worn player head sits).
 */
public class HumanHeadItem extends StandingAndWallBlockItem implements Equipable {

    public HumanHeadItem(Block floor, Block wall, Properties properties) {
        super(floor, wall, properties, Direction.DOWN);
    }

    @Override
    public @NotNull EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }
}
