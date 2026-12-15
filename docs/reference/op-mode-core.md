# OpModeCore

`org.firstinspires.ftc.teamcode.core.OpModeCore`

Base class for HWW opmodes. The protected fields `hardware` and `display` become available before `onInitialize()`. Use [TeleOpCore](tele-op-core.md) for gamepad input. The SDK fields `telemetry`, `hardwareMap` and both gamepads are hidden in this base class.

## Lifecycle hooks

### onInitialize

`protected void onInitialize()`

Runs once at INIT after hardware setup and any robot construction or handoff. Initialize device fields and register display entries here.

### onInitLoop

`protected void onInitLoop()`

Runs once per loop between INIT and START after sensor refresh. Explicitly scheduled commands and controls run afterward.

### onRun

`protected void onRun()`

Runs once at START, before [RobotAuto](robot-auto.md) schedules its routine. STOP during INIT skips this hook.

### beforeTick

`protected void beforeTick()`

Runs at the beginning of each active loop. Sensor and gamepad readings still belong to the preceding loop.

### onTick

`protected void onTick()`

Runs once per active loop after the robot update and before commands and controls. Return promptly so later steps can execute.

## Commands

### schedule

`protected void schedule(Command command)`

Queues a command. A request from a hook starts at the next scheduler update, normally later in that loop. A request from a command starts next loop.

### cancel

`protected void cancel(Command command)`

Cancels this exact command instance. A running command receives `end(true)`. A queued command is removed without starting.

### cancelAll

`protected void cancelAll()`

Cancels running, queued and waiting commands. Registered defaults remain available.

### isScheduled

`protected boolean isScheduled(Command command)`

Returns `true` for a running, queued or waiting command. Registration as a default alone does not count.

### setDefault

`protected void setDefault(Command command)`

Registers a command to run after START when all its requirements are available. A command with no requirements throws `IllegalArgumentException`.

### removeDefault

`protected void removeDefault(Command command)`

Unregisters the specified default and interrupts it if running.

### getScheduler

`Scheduler getScheduler()`

Returns this opmode's [Scheduler](scheduler.md). Its commands and registrations last for one run.

## Framework entry points

### getInstance

`static OpModeCore getInstance()`

Returns the most recently started HWW opmode instance. Its presence does not indicate that a run is active. Use [Display](display.md) for telemetry outside an opmode.

### runOpMode

`void runOpMode()`

Executes the complete lifecycle. HWW owns this final SDK entry point. Override the individual hooks above.

### tick

`void tick()`

Executes an entire active loop, including hooks, commands and controls. HWW calls this automatically. Calling it from `onTick()` re-enters the same hook.

### waitForStart

`void waitForStart()`

Always throws `IllegalStateException`. HWW handles the transition from INIT to START.

## Related pages

[Opmode lifecycle](../opmodes.md) · [Class index](README.md) · [Method index](methods.md)
