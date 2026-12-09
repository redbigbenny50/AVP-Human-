package com.human.client.machine;

import com.blib.api.client.animation.v1.command.AzCommand;
import com.blib.api.client.animation.v1.command.AzTarget;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehavior;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;
import com.human.client.animation.block.UraniumProcessorAnimator;
import com.human.common.gameplay.block.entity.machine.ElectricMachineBlockEntity;
import com.human.common.gameplay.block.power.machine.ElectricMachineBlock;
import com.human.common.gameplay.machine.MachineState;
import com.human.common.gameplay.uranium.UraniumProcessorBlockEntity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Uranium Processor's model clips, played from what the server already syncs (block state and lid flag), on the
 * gene separator's three tracks: the lid (open while the screen is, never while spinning), the rotor (spin_up into the
 * loop, spin_down from the loop's start angle) and the screen (dark, steady or dancing bars).
 * <p>
 * BLib drops a command sent before the animator exists, so nothing is marked shown until it reached an animator.
 */
public final class UraniumProcessorClientHooks {

    /** spin_up is 2 s long. */
    private static final int SPIN_UP_TICKS = 40;

    /** The spinning loop is 0.5 s. */
    private static final int SPIN_LOOP_TICKS = 10;

    private static AzCommand<ElectricMachineBlockEntity> clip(String track, String name, AzPlayBehavior behavior) {
        return AzCommand.<ElectricMachineBlockEntity>idempotent().play(AzTarget.track(track), name, behavior).build();
    }

    private static final AzCommand<ElectricMachineBlockEntity> LID_OPEN = clip(
        UraniumProcessorAnimator.LID_TRACK,
        "lid_open",
        AzPlayBehaviors.HOLD_ON_LAST_FRAME
    );

    private static final AzCommand<ElectricMachineBlockEntity> LID_CLOSE = clip(
        UraniumProcessorAnimator.LID_TRACK,
        "lid_close",
        AzPlayBehaviors.HOLD_ON_LAST_FRAME
    );

    private static final AzCommand<ElectricMachineBlockEntity> SPIN_UP = clip(
        UraniumProcessorAnimator.ROTOR_TRACK,
        "spin_up",
        AzPlayBehaviors.HOLD_ON_LAST_FRAME
    );

    private static final AzCommand<ElectricMachineBlockEntity> SPINNING = clip(
        UraniumProcessorAnimator.ROTOR_TRACK,
        "spinning",
        AzPlayBehaviors.LOOP
    );

    private static final AzCommand<ElectricMachineBlockEntity> SPIN_DOWN = clip(
        UraniumProcessorAnimator.ROTOR_TRACK,
        "spin_down",
        AzPlayBehaviors.HOLD_ON_LAST_FRAME
    );

    private static final AzCommand<ElectricMachineBlockEntity> SCREEN_OFF = clip(
        UraniumProcessorAnimator.SCREEN_TRACK,
        "screen_off",
        AzPlayBehaviors.LOOP
    );

    private static final AzCommand<ElectricMachineBlockEntity> SCREEN_ON = clip(
        UraniumProcessorAnimator.SCREEN_TRACK,
        "screen_on",
        AzPlayBehaviors.LOOP
    );

    private static final AzCommand<ElectricMachineBlockEntity> SCREEN_WORKING = clip(
        UraniumProcessorAnimator.SCREEN_TRACK,
        "screen_working",
        AzPlayBehaviors.LOOP
    );

    /** What each machine is currently showing - weak, so an unloaded machine is forgotten with it. */
    private static final class Shown {

        int lid = -1;

        int rotor = -1;

        int screen = -1;

        int spinChain = -1;

        int spinLoopTicks = -1;

        boolean spinDownPending;
    }

    private static final Map<ElectricMachineBlockEntity, Shown> SHOWN = new WeakHashMap<>();

    private UraniumProcessorClientHooks() {}

    public static void tick(ElectricMachineBlockEntity machine, boolean working) {
        if (com.blib.internal.client.animation.AzAnimatorAccessor.getOrNull(machine) == null) {
            return;
        }

        var shown = SHOWN.computeIfAbsent(machine, $ -> new Shown());
        var state = machine.getBlockState();
        var machineState = state.hasProperty(ElectricMachineBlock.STATE) ? state.getValue(ElectricMachineBlock.STATE) : MachineState.OFF;

        // Lid
        var lid = machine instanceof UraniumProcessorBlockEntity processor && processor.clientLidOpen && !working ? 1 : 0;
        if (lid != shown.lid) {
            // Coming into view closed needs nothing: the model's rest pose is the closed lid.
            if (lid == 1) {
                LID_OPEN.dispatchForBlockEntity(machine);
            } else if (shown.lid == 1) {
                LID_CLOSE.dispatchForBlockEntity(machine);
            }
            shown.lid = lid;
        }

        // Rotor
        var rotor = working ? 1 : 0;
        if (rotor != shown.rotor) {
            if (rotor == 1) {
                shown.spinDownPending = false;
                shown.spinLoopTicks = -1;
                SPIN_UP.dispatchForBlockEntity(machine);
                shown.spinChain = SPIN_UP_TICKS;
            } else if (shown.rotor == 1) {
                shown.spinChain = -1;
                if (shown.spinLoopTicks < 0) {
                    SPIN_DOWN.dispatchForBlockEntity(machine);
                } else {
                    shown.spinDownPending = true;
                }
            }
            shown.rotor = rotor;
        }
        if (shown.spinChain >= 0 && --shown.spinChain == 0) {
            SPINNING.dispatchForBlockEntity(machine);
            shown.spinChain = -1;
            shown.spinLoopTicks = 0;
        } else if (shown.spinLoopTicks >= 0) {
            shown.spinLoopTicks++;
        }
        if (shown.spinDownPending && (shown.spinLoopTicks < 0 || shown.spinLoopTicks % SPIN_LOOP_TICKS == 0)) {
            shown.spinDownPending = false;
            shown.spinLoopTicks = -1;
            SPIN_DOWN.dispatchForBlockEntity(machine);
        }

        // Screen
        var screen = switch (machineState) {
            case OFF -> 0;
            case ON -> 1;
            case WORKING -> 2;
        };
        if (screen != shown.screen) {
            (screen == 0 ? SCREEN_OFF : screen == 1 ? SCREEN_ON : SCREEN_WORKING).dispatchForBlockEntity(machine);
            shown.screen = screen;
        }
    }
}
