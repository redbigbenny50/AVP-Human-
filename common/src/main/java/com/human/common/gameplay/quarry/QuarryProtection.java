package com.human.common.gameplay.quarry;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Whether the quarry's owner may break a block, asked of the game itself so every protection mod answers. Each loader
 * fires its block-break check for a fake player carrying the owner's id (NeoForge {@code BlockEvent.BreakEvent}, Fabric
 * {@code PlayerBlockBreakEvents.BEFORE}), so claims that stop the owner stop the quarry too.
 * <p>
 * Never asked about an unloaded chunk: a protection mod answering would load it. Callers check first.
 */
public interface QuarryProtection {

    /** Id used when a terminal has no owner (placed by a machine or before ownership was saved). */
    UUID UNOWNED = UUID.nameUUIDFromBytes("avp_human:quarry".getBytes(java.nio.charset.StandardCharsets.UTF_8));

    String UNOWNED_NAME = "[Quarry]";

    /** @return true when the owner may break the block at {@code pos} */
    boolean mayBreak(ServerLevel level, BlockPos pos, @Nullable UUID owner);

    static boolean check(ServerLevel level, BlockPos pos, @Nullable UUID owner) {
        if (!level.isLoaded(pos)) {
            return true;
        }

        // Asked as a question, so a covered pipe in the area doesn't lose its facade cover to the check.
        return com.blib.api.common.block.v1.BlockBreakQuery.ask(() -> Holder.get().mayBreak(level, pos, owner));
    }

    /** The owner's real name where the server knows it, so claim mods that work by name still match. */
    static GameProfile profileFor(ServerLevel level, @Nullable UUID owner) {
        if (owner == null) {
            return new GameProfile(UNOWNED, UNOWNED_NAME);
        }

        var cache = level.getServer().getProfileCache();
        var known = cache != null ? cache.get(owner) : java.util.Optional.<GameProfile>empty();

        return known.map(profile -> new GameProfile(owner, profile.getName())).orElseGet(() -> new GameProfile(owner, UNOWNED_NAME));
    }

    final class Holder {

        private static QuarryProtection current = (level, pos, owner) -> true;

        private Holder() {}

        public static QuarryProtection get() {
            return current;
        }

        public static void install(@Nullable QuarryProtection protection) {
            current = protection == null ? (level, pos, owner) -> true : protection;
        }
    }
}
