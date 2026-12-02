package org.firstinspires.ftc.teamcode.core;

import com.bylazar.telemetry.PanelsTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import org.firstinspires.ftc.teamcode.hardware.Hardware;
import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.commands.Scheduler;
import org.firstinspires.ftc.teamcode.utilities.PersistentStorage;
import org.firstinspires.ftc.teamcode.utilities.PrettyTelemetry;

/**
 * The most core features of any OpMode without any robot-specific code, usable on any control hub to start an opmode with all the custom components initialized properly.
 */
public abstract class OpModeCore extends LinearOpMode {
	private static OpModeCore instance;
	protected Hardware hardware;
	protected PrettyTelemetry prettyTelem;
	private final Scheduler scheduler = new Scheduler();

	/**
	 * Returns the currently running {@link OpModeCore} instance.
	 *
	 * @return the active op mode instance.
	 */
	public static OpModeCore getInstance(){
		return instance;
	}

	/**
	 * Returns the shared pretty telemetry wrapper for the active op mode.
	 *
	 * @return the active {@link PrettyTelemetry} instance.
	 */
	public static PrettyTelemetry getTelemetry(){
		return instance.prettyTelem;
	}

	/**
	 * Runs the FTC linear op mode lifecycle and dispatches to framework hooks in a fixed order.
	 */
	@Override
	public void runOpMode(){
		instance = this;
		try {
			initialize();
			waitForStart();
			runStartHook();
			while(opModeIsActive()){
				tick();
			}
		} finally {
			if (hardware != null) {
				hardware.close();
			}
		}
	}

	/**
	 * Performs one-time framework initialization, runs framework pre-initialization,
	 * and then invokes {@link #onInitialize()} for subclass setup.
	 */
	protected void initialize(){
		this.hardware = new Hardware(hardwareMap);
		PersistentStorage.init(hardwareMap);
		this.prettyTelem = new PrettyTelemetry(telemetry, PanelsTelemetry.INSTANCE.getFtcTelemetry());
		frameworkInitialize();
		onInitialize();
	}

	/**
	 * Hook for framework-owned initialization that must happen before consumer setup.
	 * Consumers should use {@link #onInitialize()} for their own setup.
	 */
	protected void frameworkInitialize(){}

	/**
	 * Hook for subclass-specific initialization after framework services and telemetry are ready.
	 * Runs when the 'init' button is pressed on the Driver Station.
	 */
	protected void onInitialize(){}

	/**
	 * Runs the subclass start hook once after {@link #waitForStart()} completes. Private and not
	 * called {@code run()}, so {@code run(...)} inside an opmode means the command factory.
	 */
	private void runStartHook(){
		onRun();
	}

	/**
	 * Hook for subclass work that should run once when the op mode starts.
	 * Runs when the play button is pressed on the Driver Station.
	 */
	protected void onRun(){}

	/**
	 * Runs one full tick in this order:
	 * {@link #beforeTick()}, {@link #frameworkTick()}, {@link #onTick()}, then scheduled
	 * {@link Command}s, then every {@code PositionControl}/{@code VelocityControl} built from
	 * {@link #hardware}, so targets set anywhere in the loop, by code or commands, take effect in
	 * the same loop.
	 * <p>
	 * If you want to invoke a tick, this is the standard method to call.
	 */
	public final void tick(){
		beforeTick();
		frameworkTick();
		onTick();
		scheduler.update();
		hardware.updateControls();
	}

	/**
	 * Hook for subclass work that must happen before the framework tick runs.
	 * Runs before {@link #frameworkTick()}, meaning that it will run before any hardware updates.
	 */
	protected void beforeTick(){}

	/**
	 * Performs the shared framework tick behavior. Subclasses that override this must call {@code super.frameworkTick()}.
	 * Do not override this method unless you know what you're doing.
	 */
	protected void frameworkTick(){
		hardware.invalidateCaches();
		this.prettyTelem.update();
	}

	/**
	 * Hook for subclass work that should run after the framework tick completes.
	 * Runs after {@link #frameworkTick()}, meaning that it will run after any hardware updates.
	 * <p>
	 * If you want to run something every tick, this is the standard method to override.
	 */
	protected void onTick(){}

	// ---------------------------------------------------------------------------------------------
	// Commands. The scheduler belongs to this opmode run, so nothing carries over to the next one.
	// Commands only run once the opmode has started; scheduling during init queues them for the
	// first loop.
	// ---------------------------------------------------------------------------------------------

	/** Starts {@code command}; see {@link Scheduler#schedule}. */
	protected final void schedule(Command command){
		scheduler.schedule(command);
	}

	/** Stops {@code command} if it's running or waiting. */
	protected final void cancel(Command command){
		scheduler.cancel(command);
	}

	/** Stops every running or waiting command; defaults come back once their requirements are free. */
	protected final void cancelAll(){
		scheduler.cancelAll();
	}

	/** @return whether {@code command} is running or waiting to run. */
	protected final boolean isScheduled(Command command){
		return scheduler.isScheduled(command);
	}

	/** Runs {@code command} whenever nothing else is using what it requires; see {@link Scheduler#setDefault}. */
	protected final void setDefault(Command command){
		scheduler.setDefault(command);
	}

	/** Stops using {@code command} as a default. */
	protected final void removeDefault(Command command){
		scheduler.removeDefault(command);
	}

	/** @return this opmode's scheduler, for code outside the opmode that schedules commands. */
	public final Scheduler getScheduler(){
		return scheduler;
	}
}
