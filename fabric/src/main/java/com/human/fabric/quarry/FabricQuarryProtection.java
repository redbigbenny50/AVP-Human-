package com.human.fabric.quarry;

import com.human.common.gameplay.quarry.QuarryProtection;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The quarry's permission check on Fabric: Fabric API's {@link PlayerBlockBreakEvents#BEFORE} for a fake player
 * carrying the owner's id. Claim mods that hook Architectury's own event instead (FTB Chunks on Fabric) are not
 * reached.
 */
public final class FabricQuarryProtection implements QuarryProtection {

    private FabricQuarryProtection() {}

    public static void install() {
        QuarryProtection.Holder.install(new FabricQuarryProtection());
    }

    @Override
    public boolean mayBreak(ServerLevel level, BlockPos pos, @Nullable UUID owner) {
        var player = FakePlayer.get(level, QuarryProtection.profileFor(level, owner));
        var state = level.getBlockState(pos);

        return PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, level.getBlockEntity(pos));
    }
}
