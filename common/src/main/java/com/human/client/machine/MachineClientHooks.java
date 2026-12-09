package com.human.client.machine;

import com.human.common.gameplay.block.entity.machine.ElectricMachineBlockEntity;
import net.minecraft.client.Minecraft;

/**
 * The client side of a machine: its own animation clock and working sound. The tick a machine is seen to start
 * working is recorded, so its animation and sound start at frame 0 and machines never animate in lockstep. Reads
 * only the synced block state.
 */
public final class MachineClientHooks {

    private MachineClientHooks() {}

    public static void tick(ElectricMachineBlockEntity machine) {
        var level = machine.getLevel();

        if (level == null) {
            return;
        }

        var working = MachineWorkingSound.isWorking(machine);

        if (working && !machine.clientWorking) {
            machine.clientWorking = true;
            machine.clientWorkStart = level.getGameTime();
            startSound(machine);
        } else if (!working && machine.clientWorking) {
            machine.clientWorking = false;
            // The sound notices on its own tick and stops itself.
        } else if (working && machine.clientSound == null && MachineWorkingSound.inRange(machine)) {
            // Walked back into range of a machine that kept working: pick the loop back up.
            startSound(machine);
        }

        if (machine.clientSound instanceof MachineWorkingSound sound && sound.isStopped()) {
            machine.clientSound = null;
        }

        // The vaporizer animates its geo model rather than a texture strip.
        if (machine.getKind() == com.human.common.gameplay.machine.ElectricMachineKind.VAPORIZER) {
            VaporizerClientHooks.tick(machine, working);
        }

        // The Uranium Processor's lid, rotor and screen clips on its geo model.
        if (machine.getKind() == com.human.common.gameplay.machine.ElectricMachineKind.URANIUM_PROCESSOR) {
            UraniumProcessorClientHooks.tick(machine, working);
        }

        // The distributor's fog: placeholder particles in the vapor's colour.
        if (machine instanceof com.human.common.gameplay.distributor.DistributorBlockEntity distributor) {
            DistributorClientHooks.tick(distributor, working);
        }
    }

    private static void startSound(ElectricMachineBlockEntity machine) {
        if (!MachineWorkingSound.inRange(machine)) {
            return;
        }

        var sound = new MachineWorkingSound(machine);

        machine.clientSound = sound;
        Minecraft.getInstance().getSoundManager().play(sound);
    }
}
