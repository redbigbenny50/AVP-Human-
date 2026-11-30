package com.human.common.gameplay.head;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 29 - the human head item: placed on the floor or a wall, and worn like a player head (vanilla puts an Equipable
 * item in the head slot; avp_human's renderer draws it exactly where a worn player head sits).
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
