package dev.cjomaa.hww.core;

import com.bylazar.telemetry.PanelsTelemetry;
import com.bylazar.telemetry.TelemetryManager;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import dev.cjomaa.hww.hardware.Hardware;
import dev.cjomaa.hww.commands.Command;
import dev.cjomaa.hww.commands.Scheduler;
import dev.cjomaa.hww.utilities.PersistentStorage;

/**
 * The base of every opmode: it creates {@link #hardware} and telemetry, runs the loop, steps
 * commands and controls, and cleans up. Put your code in the hooks; none of them need {@code super}:
 * <ul>
 *   <li>{@link #onInitialize()}: once, when INIT is pressed.</li>
 *   <li>{@link #onInitLoop()}: every loop between INIT and START. Scheduled commands and
 *   mechanism controls run after this hook.</li>
 *   <li>{@link #onRun()}: once, when start is pressed.</li>
 *   <li>{@link #onTick()} (and {@link #beforeTick()}): every loop after start.</li>
 * </ul>
 * Hooks must return quickly so the loop keeps running: to wait for something, schedule a command
 * ({@code lift.moveTo(28)}, {@code waitUntil(...)}) rather than looping. A hook still running after
 * a second (ten for {@code onInitialize}) puts a warning on the Driver Station.
 * <p>
 * For a robot whose mechanisms are shared between opmodes, extend {@link RobotTeleOp} or
 * {@link RobotAuto} instead.
 */
public abstract class OpModeCore extends LinearOpMode {
    static final long HOOK_LIMIT_MS = 1_000;
    static final long INIT_LIMIT_MS = 10_000;

    private static OpModeCore instance;
    protected Hardware hardware;
    /** What the robot shows on the Driver Station and Panels; see {@link Display}. */
    protected Display display;

    /**
     * Not available in HWW opmodes: use {@link #display} ({@code display.show}, {@code display.put},
     * {@code display.log}). {@link Display} drives the SDK telemetry, so writing to it directly would
     * add a new line every loop.
     */
    @Deprecated
    protected final UseDisplayInstead telemetry = null;

    /**
     * Not available in HWW opmodes: get devices from {@link #hardware}, which caches them and keeps
     * one object per device. Libraries that need the SDK map can use {@code hardware.getHardwareMap()}.
     */
    @Deprecated
    protected final UseHardwareInstead hardwareMap = null;

    /**
     * Not available outside teleops: extend {@link TeleOpCore} (or {@link RobotTeleOp}), whose
     * {@code gamepad1} and {@code gamepad2} are {@link SmartGamepad}s with presses, releases and rumble.
     */
    @Deprecated
    protected final UseTeleOpCoreForGamepads gamepad1 = null;

    /** See {@link #gamepad1}. */
    @Deprecated
    protected final UseTeleOpCoreForGamepads gamepad2 = null;

    /** Placeholder for the SDK's gamepads, so using them fails to compile with this name; teleops get {@link SmartGamepad}s. */
    public static final class UseTeleOpCoreForGamepads {
        private UseTeleOpCoreForGamepads() {
        }
    }

    /** Placeholder for the SDK's {@code telemetry}, so using it fails to compile with this name; use {@code display}. */
    public static final class UseDisplayInstead {
        private UseDisplayInstead() {
        }
    }

    /** Placeholder for the SDK's {@code hardwareMap}, so using it fails to compile with this name; use {@code hardware}. */
    public static final class UseHardwareInstead {
        private UseHardwareInstead() {
        }
    }

    private final Scheduler scheduler = new Scheduler(this::commandFinished);
    private final HookWatchdog watchdog = new HookWatchdog();
    HandoffDelivery.Offer incomingHandoff;

    /**
     * Returns the currently running {@link OpModeCore} instance.
     *
     * @return the active op mode instance.
     */
    public static OpModeCore getInstance() {
        return instance;
    }

    /** Runs the whole opmode: init, the init loop, start, the loop, and cleanup. Not overridable. */
    @Override
    public final void runOpMode() {
        instance = this;
        watchdog.start();
        try {
            initialize();
            while (opModeInInit()) {
                initTick();
            }
            if (isStopRequested()) {
                return;
            }
            watched("onRun", HOOK_LIMIT_MS, this::onRun);
            robotStart();
            while (opModeIsActive()) {
                tick();
            }
        } finally {
            try {
                if (hardware != null) {
                    robotStop();
                }
            } finally {
                if (hardware != null) {
                    hardware.close();
                }
                Display.clearCurrent(display);
                watchdog.stop();
            }
        }
        // Reached only after START and normal cleanup, never after an exception or STOP in INIT.
        robotFinished();
    }

    private void initialize() {
        this.hardware = new Hardware(super.hardwareMap);
        PersistentStorage.init(super.hardwareMap);
        TelemetryManager panels = PanelsTelemetry.INSTANCE.getTelemetry();
        this.display = new Display(super.telemetry, new Display.Panels() {
            @Override
            public void addData(String key, Object value) {
                panels.addData(key, value);
            }

            @Override
            public void addLine(String line) {
                panels.addLine(line);
            }

            @Override
            public void update() {
                panels.update();
            }
        }, Display::writeToRobotLog);
        Display.setCurrent(display);
        frameworkInitialize();
        robotInitialize();
        // RobotTeleOp already considered its offer while choosing the start pose.
        if (incomingHandoff != null) {
            incomingHandoff.decide(this, null, null);
            incomingHandoff = null;
        }
        watched("onInitialize", INIT_LIMIT_MS, this::onInitialize);
    }

    private void initTick() {
        hardware.invalidateCaches();
        frameworkInitTick();
        robotTick(false);
        watched("onInitLoop", HOOK_LIMIT_MS, this::onInitLoop);
        watched("a command", HOOK_LIMIT_MS, scheduler::updateDuringInit);
        hardware.updateControls();
        display.update();
    }

    /**
     * Runs one loop in this order: {@link #beforeTick()}, the framework step (fresh readings,
     * telemetry, gamepads in teleop), the robot's update, {@link #onTick()}, scheduled
     * {@link Command}s, then every {@code PositionControl}/{@code VelocityControl}, so targets set
     * anywhere in the loop, by code or commands, take effect in the same loop.
     */
    public final void tick() {
        watched("beforeTick", HOOK_LIMIT_MS, this::beforeTick);
        frameworkTick();
        robotTick(true);
        watched("onTick", HOOK_LIMIT_MS, this::onTick);
        watched("a command", HOOK_LIMIT_MS, scheduler::update);
        hardware.updateControls();
        robotAfterTick();
    }

    /**
     * Not used in HWW opmodes: the framework runs init, the init loop and start for you. Put code for
     * start in {@link #onRun()}.
     *
     * @throws IllegalStateException always.
     */
    @Deprecated
    @Override
    public final void waitForStart() {
        throw new IllegalStateException(
                "waitForStart() isn't used in HWW opmodes: the framework runs init and start itself. Put code for start in onRun().");
    }

    // ---------------------------------------------------------------------------------------------
    // Hooks for your code. None need super.
    // ---------------------------------------------------------------------------------------------

    /** Once, when INIT is pressed, after {@link #hardware} and telemetry are ready. */
    protected void onInitialize() {
    }

    /** Every loop between INIT and START, with fresh readings. Commands scheduled here run this loop. */
    protected void onInitLoop() {
    }

    /** Once, when start is pressed. */
    protected void onRun() {
    }

    /** Every loop after start, before fresh readings are taken. */
    protected void beforeTick() {
    }

    /** Every loop after start, with fresh readings. The usual place for per-loop code. */
    protected void onTick() {
    }

    // ---------------------------------------------------------------------------------------------
    // Framework steps. Package-private, so only the framework's own classes can hook in.
    // ---------------------------------------------------------------------------------------------

    /** The SDK's gamepads, for the framework's own classes. */
    com.qualcomm.robotcore.hardware.Gamepad sdkGamepad1() {
        return super.gamepad1;
    }

    com.qualcomm.robotcore.hardware.Gamepad sdkGamepad2() {
        return super.gamepad2;
    }

    /** Framework setup before {@link #onInitialize()}. */
    void frameworkInitialize() {
    }

    /** Framework work each init loop, before {@link #onInitLoop()}. */
    void frameworkInitTick() {
    }

    /** Fresh readings and telemetry each loop after start. */
    void frameworkTick() {
        hardware.invalidateCaches();
        display.update();
    }

    /** Building the robot, before {@link #onInitialize()}. */
    void robotInitialize() {
    }

    /** Right after {@link #onRun()}. */
    void robotStart() {
    }

    /** Updates framework-owned robot hardware each loop and runs the user robot update after START. */
    void robotTick(boolean started) {
    }

    /** After commands and controls, while this loop's readings are still available. */
    void robotAfterTick() {
    }

    /** A scheduled command ended normally. */
    void commandFinished(Command command) {
    }

    /** After a started opmode ends normally. Hardware has already closed. */
    void robotFinished() {
    }

    /** When the opmode ends, however it ends, before hardware is closed. */
    void robotStop() {
        scheduler.cancelAll();
    }

    /** Runs {@code code}, warning on the Driver Station if it hasn't returned after {@code limitMs}. */
    final void watched(String hook, long limitMs, Runnable code) {
        watchdog.enter(hook, limitMs);
        try {
            code.run();
        } finally {
            watchdog.exit();
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Commands. The scheduler belongs to this opmode run, so nothing carries over to the next one.
    // Explicitly scheduled commands run during INIT too. Defaults begin at START.
    // ---------------------------------------------------------------------------------------------

    /** Starts {@code command}; see {@link Scheduler#schedule}. */
    protected final void schedule(Command command) {
        scheduler.schedule(command);
    }

    /** Stops {@code command} if it's running or waiting. */
    protected final void cancel(Command command) {
        scheduler.cancel(command);
    }

    /** Stops every running or waiting command; defaults come back once their requirements are free. */
    protected final void cancelAll() {
        scheduler.cancelAll();
    }

    /** @return whether {@code command} is running or waiting to run. */
    protected final boolean isScheduled(Command command) {
        return scheduler.isScheduled(command);
    }

    /** After START, runs {@code command} whenever nothing else is using what it requires; see {@link Scheduler#setDefault}. */
    protected final void setDefault(Command command) {
        scheduler.setDefault(command);
    }

    /** Stops using {@code command} as a default. */
    protected final void removeDefault(Command command) {
        scheduler.removeDefault(command);
    }

    /** @return this opmode's scheduler, for code outside the opmode that schedules commands. */
    public final Scheduler getScheduler() {
        return scheduler;
    }
}
