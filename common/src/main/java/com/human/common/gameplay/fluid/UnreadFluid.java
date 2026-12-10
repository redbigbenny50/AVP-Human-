package com.human.common.gameplay.fluid;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * A saved liquid whose mod is not installed. Tanks read it as empty; without this the next save wrote the tank empty
 * and the liquid was gone for good. Kept as saved and written back while the tank stays empty, so it returns with the
 * mod.
 */
public final class UnreadFluid {

    private UnreadFluid() {}

    /** {@return the saved id and amount, when they name a liquid that is not registered} Null otherwise. */
    public static @Nullable CompoundTag keep(CompoundTag tag, String idKey, String amountKey) {
        var id = ResourceLocation.tryParse(tag.getString(idKey));

        if (id == null || tag.getInt(amountKey) <= 0 || BuiltInRegistries.FLUID.containsKey(id)) {
            return null;
        }

        var kept = new CompoundTag();
        kept.putString(idKey, tag.getString(idKey));
        kept.putInt(amountKey, tag.getInt(amountKey));
        return kept;
    }

    /** Writes a kept liquid back, only while the tank holds nothing else. */
    public static void writeBack(CompoundTag tag, @Nullable CompoundTag kept, boolean tankEmpty) {
        if (kept != null && tankEmpty) {
            tag.merge(kept);
        }
    }
}
