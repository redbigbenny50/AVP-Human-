package com.human.client.machine;

import com.human.common.gameplay.block.entity.machine.ElectricMachineBlockEntity;
import com.human.common.gameplay.block.power.machine.ElectricMachineBlock;
import com.human.common.gameplay.machine.MachineState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * One machine's working loop. A single looping sound instead of one clip per cycle, since re-triggered clips land up to
 * a tick late and the gaps are audible. Starts on the same tick as the animation clock ({@link MachineClientHooks}) and
 * stops itself when the machine stops, breaks, or the player leaves range.
 */
public class MachineWorkingSound extends AbstractTickableSoundInstance {

    /** Beyond this the loop is stopped outright rather than left playing at zero volume. */
    static final double RANGE = 20.0D;

    private final ElectricMachineBlockEntity machine;

    public MachineWorkingSound(ElectricMachineBlockEntity machine) {
        super(machine.getKind().workingSound(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.machine = machine;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.6F;
        this.pitch = 1.0F;

        var pos = machine.getBlockPos();

        this.x = pos.getX() + 0.5D;
        this.y = pos.getY() + 0.5D;
        this.z = pos.getZ() + 0.5D;
    }

    @Override
    public void tick() {
        if (machine.isRemoved() || !isWorking(machine) || !inRange(machine)) {
            stop();
        }
    }

    static boolean isWorking(ElectricMachineBlockEntity machine) {
        var state = machine.getBlockState();

        return state.hasProperty(ElectricMachineBlock.STATE) && state.getValue(ElectricMachineBlock.STATE) == MachineState.WORKING;
    }

    static boolean inRange(ElectricMachineBlockEntity machine) {
        var player = Minecraft.getInstance().player;

        return player != null && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos())) <= RANGE * RANGE;
    }
}
