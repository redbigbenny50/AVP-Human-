package com.human.common.gameplay.fluid;

import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/**
 * Something in the world that holds one fluid: a placed canister, a fluid tank, a machine's tank. Pipes hold nothing;
 * contents live here. One NeoForge handler and one Fabric storage serve every endpoint, so implementing this gets pipes
 * and bucket handling. {@link #canFill} and {@link #canDrain} are asked per transfer, since other mods cache handlers.
 */
public interface FluidEndpoint {

    FluidContent getContent();

    int getCapacity();

    /** @return how much of the fluid fits / was put in, in millibuckets */
    int insert(Fluid fluid, int maxAmount, boolean simulate);

    /**
     * @param fluid the fluid wanted, or null for whatever is inside
     * @return how much would come out / came out, in millibuckets
     */
    int extract(@Nullable Fluid fluid, int maxAmount, boolean simulate);

    /**
     * For transactional callers only (Fabric): change without saving or syncing, since it may be rolled back. Follow
     * with {@link #notifyContentChanged()} once final.
     */
    void setContentSilently(FluidContent content);

    void notifyContentChanged();

    /** Whether a pipe on this face may put fluid in. Null = no particular face (a query, a probe mod). */
    boolean canFill(@Nullable Direction side);

    /** Whether a pipe on this face may take fluid out. Null = no particular face. */
    boolean canDrain(@Nullable Direction side);

    /** Whether this face is a port at all. A face that can neither fill nor drain exposes nothing. */
    default boolean isPort(@Nullable Direction side) {
        return canFill(side) || canDrain(side);
    }
}
