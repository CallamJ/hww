package dev.cjomaa.hww.core;

import com.qualcomm.robotcore.hardware.Gamepad;

/**
 * Base class for teleops. {@link #gamepad1} and {@link #gamepad2} are {@link SmartGamepad}s,
 * refreshed at the start of every loop, so presses work in any hook; most teleop code goes in
 * {@link #onTick()}, which also has this loop's fresh readings:
 * <pre>{@code
 * @Override protected void onTick() {
 *     intake.setPower(gamepad1.rightTrigger);
 *     if (gamepad2.aPressed()) schedule(robot.lift.moveTo(28));
 * }
 * }</pre>
 * They also work in {@link #onInitLoop()}. A button already held when start is pressed doesn't
 * count as a fresh press. Because they're new objects each loop, anything that reads them later
 * (a command) reads them in a lambda, {@code () -> gamepad1.leftStickX}, not from a saved
 * {@code gamepad1}. The SDK's own gamepads aren't available; {@link SmartGamepad#getRaw()}
 * reaches them for anything not covered.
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

    /** Takes this loop's state, compared with last loop's for presses and releases. */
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
