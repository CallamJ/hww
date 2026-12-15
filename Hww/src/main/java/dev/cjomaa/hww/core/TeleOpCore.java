package dev.cjomaa.hww.core;

import com.qualcomm.robotcore.hardware.Gamepad;

/**
 * Base class for teleops. {@link #gamepad1} and {@link #gamepad2} contain snapshots of the current and
 * previous gamepad readings. A press or release has the same value throughout {@link #onInitLoop()} or
 * {@link #onTick()} and the commands that follow.
 * <pre>{@code
 * @Override protected void onTick() {
 *     intake.setPower(gamepad1.rightTrigger);
 *     if (gamepad2.aPressed()) schedule(robot.lift.moveTo(28));
 * }
 * }</pre>
 * A button held through START does not register a second press. HWW replaces both snapshots each loop. A
 * command can read the latest input through a supplier such as {@code () -> gamepad1.leftStickX}. Saving
 * {@code gamepad1} would retain a single loop's readings. {@link SmartGamepad#getRaw()} returns the live SDK
 * gamepad.
 */
public abstract class TeleOpCore extends OpModeCore {

    /** Driver 1's gamepad this loop: buttons, sticks, presses ({@code aPressed()}), rumble. */
    protected SmartGamepad gamepad1;

    /** Driver 2's gamepad this loop. */
    protected SmartGamepad gamepad2;

    private final Gamepad previous1 = new Gamepad();
    private final Gamepad previous2 = new Gamepad();

    @Override
    final void frameworkInitialize() {
        // Nothing counts as pressed at INIT: start from the current state.
        previous1.copy(sdkGamepad1());
        previous2.copy(sdkGamepad2());
        readGamepads();
    }

    @Override
    final void frameworkInitTick() {
        readGamepads();
    }

    @Override
    final void frameworkTick() {
        readGamepads();
        super.frameworkTick();
    }

    /** Captures both gamepads and saves the current readings for next loop's press and release checks. */
    private void readGamepads() {
        gamepad1 = read(sdkGamepad1(), previous1);
        gamepad2 = read(sdkGamepad2(), previous2);
    }

    static SmartGamepad read(Gamepad live, Gamepad previous) {
        Gamepad now = new Gamepad();
        now.copy(live);
        Gamepad last = new Gamepad();
        last.copy(previous);
        previous.copy(now);
        return new SmartGamepad(live, now, last);
    }
}
