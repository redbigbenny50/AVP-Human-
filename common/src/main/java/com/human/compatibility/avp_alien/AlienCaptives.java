package com.human.compatibility.avp_alien;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/**
 * Whether an entity is a captive being carried off by a xenomorph (avp_alien's host capture rides the host on the
 * captor). Marines use it to keep a carried marine's AI off, which {@code Marine.tick} would otherwise switch back on,
 * and to avoid shooting the captive. Recognises the captor by avp_alien's {@code aliens} tag by name, so without
 * avp_alien it is always false.
 */
public final class AlienCaptives {

    private static final TagKey<EntityType<?>> ALIENS = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("avp_alien", "aliens")
    );

    private AlienCaptives() {
        throw new UnsupportedOperationException();
    }

    /** {@return whether {@code entity} is riding a xenomorph - i.e. being carried off as a host} */
    public static boolean isCarriedOff(Entity entity) {
        var vehicle = entity.getVehicle();

        return vehicle != null && vehicle.getType().is(ALIENS);
    }
}
