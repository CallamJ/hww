package org.firstinspires.ftc.teamcode.core;

import com.qualcomm.robotcore.hardware.Gamepad;

/**
 * Base class for tele-operated op modes that need stable edge-triggered gamepad handling: write
 * {@link #checkGamepads} and read presses like {@code gamepad2.aPressed()}. Gamepads are only
 * checked after start; a button held through start doesn't count as a fresh press.
 */
public abstract class TeleOpCore extends OpModeCore {

	protected final Gamepad previousGamepad1 = new Gamepad();
	protected final Gamepad previousGamepad2 = new Gamepad();

	@Override
	final void frameworkInitialize(){
		rememberGamepads();
	}

	/** Keeps the remembered state current through init, so the first loop's presses are real. */
	@Override
	final void frameworkInitTick(){
		rememberGamepads();
	}

	@Override
	final void frameworkTick() {
		checkGamepads();
		super.frameworkTick();
	}

	private void rememberGamepads(){
		previousGamepad1.copy(gamepad1);
		previousGamepad2.copy(gamepad2);
	}

	/**
	 * Snapshots controller state, wraps it in {@link SmartGamepad}, dispatches to the subclass,
	 * then stores the current state for the next tick's edge detection.
	 */
	private void checkGamepads() {
		//store the current game pads since this state can change while in a check cycle
		Gamepad gamepad1Base = new Gamepad();
		gamepad1Base.copy(this.gamepad1);
		Gamepad gamepad2Base = new Gamepad();
		gamepad2Base.copy(this.gamepad2);

		// wrap with our own gamepad wrapper, since the official SDK can lie about rising/falling edge detections
		SmartGamepad gamepad1 = new SmartGamepad(gamepad1Base, previousGamepad1);
		SmartGamepad gamepad2 = new SmartGamepad(gamepad2Base, previousGamepad2);

		watched("checkGamepads", HOOK_LIMIT_MS, () -> checkGamepads(gamepad1, gamepad2));

		//save the last gamepad state to compare again later
		previousGamepad1.copy(gamepad1Base);
		previousGamepad2.copy(gamepad2Base);
	}

	/**
	 * Check for button updates on all controllers. Runs every loop after start, before
	 * {@link #onTick()}.
	 *
	 * @param gamepad1 the state of gamepad1.
	 * @param gamepad2 the state of gamepad2.
	 */
	protected abstract void checkGamepads(SmartGamepad gamepad1, SmartGamepad gamepad2);
}
