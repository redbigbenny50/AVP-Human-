package com.human.client.machine;

import com.human.common.gameplay.block.power.machine.ElectricMachineBlock;
import com.human.common.gameplay.distributor.DistributorBlockEntity;
import com.human.common.gameplay.distributor.DistributorFog;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;

/**
 * The distributor's fog on the client: simple fog particles in the vapor's colour. While the machine is working and the
 * client knows its vapor, it scans the room itself with the server's {@code DistributorRoom} (no packet carries the
 * room) and keeps each puff with a chance equal to the fog's strength there, so the cloud thins at the edges and stops
 * at walls.
 * <p>
 * Nothing runs beyond 64 blocks or while idle; the scan is budgeted per tick and repeats every 100 ticks, with at most
 * 24 particles a tick per distributor.
 */
public final class DistributorClientHooks {

    private static final int VIEW_DISTANCE = 64;

    private static final int RESCAN_TICKS = 100;

    private static final int SCAN_BUDGET = 2048;

    private static final int MAX_PUFFS_PER_TICK = 24;

    /** One puff per this many fog blocks, so a closet and a hangar look about as thick. */
    private static final int BLOCKS_PER_PUFF = 300;

    private DistributorClientHooks() {}

    public static void tick(DistributorBlockEntity distributor, boolean working) {
        var level = distributor.getLevel();
        var minecraft = Minecraft.getInstance();
        var kind = distributor.clientVapor;

        if (level == null || minecraft.player == null || !working || kind == null) {
            return;
        }

        var pos = distributor.getBlockPos();

        if (minecraft.player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > VIEW_DISTANCE * VIEW_DISTANCE) {
            return;
        }

        var room = distributor.clientRoom;
        var now = level.getGameTime();
        var state = distributor.getBlockState();
        var front = state.hasProperty(ElectricMachineBlock.FACING) ? state.getValue(ElectricMachineBlock.FACING) : Direction.NORTH;

        if (!room.isRunning() && (!room.hasResult() || !room.origin().equals(pos) || now - distributor.clientScanStarted >= RESCAN_TICKS)) {
            distributor.clientScanStarted = now;
            room.start(level, pos, front);
        }

        room.step(level, SCAN_BUDGET, now);

        var size = room.size();

        if (!room.hasResult() || size == 0) {
            return;
        }

        // The vapor's own cloud style: big, slow puffs.
        var style = com.human.common.gameplay.vapor.VaporLook.of(kind).cloud();
        var random = level.random;
        var puffs = Math.max(2, Math.min(MAX_PUFFS_PER_TICK, size / BLOCKS_PER_PUFF));
        var sizeAxis = DistributorFog.SIZE;
        var radius = DistributorFog.RADIUS;

        for (var i = 0; i < puffs; i++) {
            var index = room.cell(random.nextInt(size));

            // Kept with a chance equal to the strength: the fade and the rounded corners come from this.
            if (random.nextFloat() >= DistributorFog.strength(index)) {
                continue;
            }

            var dz = index % sizeAxis - radius;
            var dy = index / sizeAxis % sizeAxis - radius;
            var dx = index / (sizeAxis * sizeAxis) - radius;

            level.addParticle(
                com.human.common.gameplay.vapor.VaporParticleOptions.of(kind, style, 1.2F, 2.4F, 36 + random.nextInt(20)),
                pos.getX() + dx + random.nextDouble(),
                pos.getY() + dy + random.nextDouble(),
                pos.getZ() + dz + random.nextDouble(),
                0.0D,
                0.0D,
                0.0D
            );
        }

        // A steady puff out of the fan itself, so the fog visibly comes from the machine.
        level.addParticle(
            com.human.common.gameplay.vapor.VaporParticleOptions.of(kind, style, 0.5F, 1.4F, 30),
            pos.getX() + 0.5D + front.getStepX() * 0.7D,
            pos.getY() + 0.5D,
            pos.getZ() + 0.5D + front.getStepZ() * 0.7D,
            0.0D,
            0.0D,
            0.0D
        );
    }
}
