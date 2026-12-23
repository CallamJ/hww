# AGENTS.md

Guidance for AI coding agents working in a repository built on HWW. HWW ships this file to every fork, so it describes HWW and how to write robot code with it. It doesn't describe any particular robot.

## What this repository is

- A team's robot code, on top of HWW: an opmode framework and hardware wrapper for the FTC SDK (12.0.0), with mechanism controls, a command system, and driving on Pedro Pathing 3.
- The people you're helping are usually FTC students. Prefer simple code they can read and change over clever code, and tell them what still has to be checked on the robot.
- If `ROBOT.md` exists at the repository root, read it before you start. It's the team's own notes about their robot: its mechanisms, wiring and conventions. It wins over this file where they disagree. HWW never ships or edits `ROBOT.md`, so that's where anything specific to the team belongs. If the team asks you to write something down for future sessions, put it there, not here.

## Who owns which files

- **The team's:** Robot classes and opmodes in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/`, any team-defined subpackages, and `ROBOT.md`.
- **Robot-specific Pedro settings** belong in `pedro/Constants.java` under that directory. Preserve the team's motor names, directions, odometry settings, and tuning when merging HWW updates.
- **HWW's:** the `Hww/` library (Java package `dev.cjomaa.hww`), the Pedro tuning tools under `TeamCode`, `HwwChecks/`, `HwwLint/`, `docs/`, `zensical.toml`, `requirements-docs.txt`, `.github/workflows/docs.yml`, `justfile`, `README.md` and this file. Don't edit these to make robot code work. A fork that changes framework files gets a merge conflict every time HWW updates the same lines. If HWW has a bug or is missing something, say so plainly and suggest raising it with HWW. If the team needs it today, work around it in their own code, and say that it's a workaround.
- **The FTC SDK's:** `FtcRobotController/`. Don't edit it.

Keep robot code under `org.firstinspires.ftc.teamcode` so Sloth can reload it. Updates to the `Hww` library require a full install with **TeamCode**.

Before writing a helper, check whether HWW already has it. Controllers, filters, gearing math, pose geometry, command combinators and vendor parts are all there, and the team's code should use them instead of carrying its own copies.

## Read before you write

Use the [local documentation](docs/README.md) for this checkout. The [class index](docs/reference/README.md) and [method index](docs/reference/methods.md) link to signatures and behavior. The online site tracks upstream HWW and may describe a different version.

| Working on | Read |
| --- | --- |
| Standalone quickstarts for teleop, mechanism control, shared robots and autonomous | `docs/getting-started.md`, `docs/quickstarts/` |
| Opmode hooks, loop order, gamepads | `docs/opmodes.md`, `docs/concepts/loop-order.md`, `docs/guides/gamepads.md` |
| The robot class, alliances, an autonomous routine | `docs/robot.md`, `docs/guides/alliances.md` |
| Getting a motor, servo or sensor | `docs/hardware.md`, `docs/guides/motors.md`, `docs/guides/servos.md`, `docs/guides/sensors.md` |
| Encoder resets and homing | `docs/concepts/encoder-zeros.md`, `docs/guides/homing.md` |
| Position targets, manual power and builder settings | `docs/quickstarts/position-control.md`, `docs/guides/manual-power.md`, `docs/reference/position-control.md`, `docs/reference/position-control-builder.md` |
| Overriding a default command with manual control | `docs/guides/manual-override.md` |
| Units, sensors, control algorithms and profiles | `docs/controls.md`, `docs/concepts/units.md`, `docs/concepts/absolute-sensors.md`, `docs/concepts/controllers.md`, `docs/concepts/motion-profiles.md` |
| Velocity, motor groups and hub loops | `docs/quickstarts/velocity-control.md`, `docs/guides/multiple-motors.md`, `docs/guides/hub-controls.md` |
| Sequences, button actions, defaults and conflicts | `docs/commands.md`, `docs/guides/command-buttons.md`, `docs/guides/command-conflicts.md`, `docs/guides/compose-commands.md` |
| Paths, turns, driver control | `docs/driving.md`, `docs/guides/path-segments.md`, `docs/guides/driver-control.md` |
| Positions, headings, red and blue | `docs/poses.md` |
| Telemetry and logging | `docs/display.md` |
| A Limelight or a webcam | `docs/vision.md`, `docs/guides/webcam.md`. Identify webcam clusters by name. BIOBUZZ clusters move and cannot establish field position. |
| Auto to teleop and persistent settings | `docs/between-opmodes.md`, `docs/guides/match-values.md`, `docs/guides/match-policy.md`, `docs/guides/persistent-storage.md` |
| Installing, hot reload, live tuning | `docs/tools.md` |
| An error message, or something behaving oddly | `docs/troubleshooting.md` |

Then read the Javadoc of each HWW class you use. The class docs carry the usage rules and examples. If a doc and the code disagree, the code is right, and the user should hear about the mismatch.

## How robot code is written with HWW

**Opmodes**

- Extend `TeleOpCore` or `OpModeCore`, or `RobotTeleOp<R>` / `RobotAuto<R>` when there's a robot class. Put code in the hooks: `onInitialize`, `onInitLoop`, `onRun`, `beforeTick`, `onTick`. Hooks never call `super`.
- Never write the loop yourself. Don't use `waitForStart()`, `sleep(...)`, `while (opModeIsActive())` or any other wait inside a hook or a command. To wait for a time or a condition, schedule a command.
- `telemetry`, `hardwareMap` and, outside a teleop, the gamepads are hidden on purpose, and using them doesn't compile. Use `display`, `hardware` and the `SmartGamepad`s. Don't reach around them with casts or `super`.
- `robot`, `hardware`, `display` and the gamepads are null until INIT. Never use them in an opmode's field initializer, initializer block or constructor. Declare the field and assign it in `onInitialize()`. Inside a lambda is fine, and so is a robot class's field, because a robot is built at INIT. The build stops on a direct use (`... is null until INIT ...`), but it can't see through a method call, so don't hide one there.
- Each alliance is its own opmode: a one-line class, `static` if it's nested, that `implements RedAlliance` or `BlueAlliance`. An autonomous never reads a gamepad.

**The robot class**

- One class holds every mechanism, with a constructor that takes a `RobotContext`. Extend `PedroRobot` if the robot drives with Pedro, otherwise `Robot`.
- A mechanism works in its own units. Logic that needs the field, such as aiming at a goal, goes in the robot class as a method that returns a command.
- A new robot is built for every opmode run. Don't keep robot state in `static` fields.
- For an auto-to-teleop handoff, see [Between opmodes](docs/between-opmodes.md#share-the-configuration). Share one `static final MatchStateConfig<MyRobot>` configuration. Return that same object from `matchStateConfig()` in both opmodes. Keep practice opmodes opted out. Use `pose()`, `position(...)` for a relative control or `value(...)` for simple data. Getters run each active auto loop and setters run during teleop INIT. Never carry hardware, targets or motor powers across runs.

**Hardware and controls**

- Get every device from `hardware` or a hub, by configuration name or by port.
- A device has at most one control. Don't call `setPower` on a motor that has a control, and set its direction with `motor.setDirection(...)`.
- For a manual override on a position control, schedule `lift.manualPower(() -> -gamepad2.leftStickY)` and cancel it on release to hold there. If no commands use it, `setManualPower(power)` followed by `holdCurrentPosition()` on release works directly. A new target also ends manual power.
- Work out `unitsPerTick` with `Gearing` and the vendor helpers (`GoBilda`, `Rev`, `Melonbotics`, `AndyMark`). Don't hand-compute tick counts or take them from the SDK's motor type.
- `control.getResolution()` returns the encoder step in the control's units. `build()` rejects a tolerance below half a step. A supplied reading or ongoing absolute correction gives `NaN` and skips that check. Initial alignment alone keeps the encoder step. See `docs/concepts/units.md#resolution`.
- Numbers measured on the robot are calibration: offsets, gains, tolerances, limits, directions, poses. Never change, round, drop or invent one as a side effect of another edit. If a refactor moves one, check that every call site still has it.

**Commands**

- Two commands that require the same thing can't run together, and the newest one wins. A command you write that uses a mechanism must `.requires(...)` the same object that the mechanism's own commands require: the control, or `robot.drive`.
- Arguments are worked out when a command is built, which for an autonomous is when START is pressed. Anything that depends on where the robot is when the step runs needs `defer(...)`, or code in `onStart` / `onUpdate`.
- Commands that run at the same time (`parallel`, `race`, `deadline`) can't share a requirement.
- Methods that run things take an `Action`: a command, or plain code that runs once, as in `sequence(lift.moveTo(28), claw::open)`. A lambda is never a `Command`: where one is needed (a variable, `setDefault`, a chained `.requires(...)`), wrap it in `run(...)`. `run(code)` runs the code once, unlike WPILib's `run` and unlike older HWW, where it repeated; `repeat(code)` with no count runs code every loop. `instant` and `forever` no longer exist. Never wrap a command in a lambda: `() -> lift.moveTo(28)` makes it and throws it away, and the build stops with `makes a command, but nothing runs it`.
- For a `Supplier<Command>` named `score`, pass `score.get()` to create the command now or `defer(score, requirements...)` to create it at start. Passing `score::get` as an action discards the command and fails the build.
- Canceling a command doesn't stop a mechanism. A control keeps its last target.
- Prefer moving a mechanism with commands throughout. A direct `setTarget` doesn't interrupt a command that's using the same control.

**Driving**

- Paths, turns and driver control come from `robot.drive`. Never call `follower.update()`; HWW does it every loop.
- Poses are in inches and degrees, with headings positive counter-clockwise. Write poses for one alliance and map them with `fromRed()` / `fromBlue()`. Don't write a second set by hand.
- Driver control takes forward, left and counter-clockwise, each -1 to 1. With SDK sticks that's `-leftStickY`, `-leftStickX`, `-rightStickX`.
- A custom command that drives the robot requires `robot.drive`.

**Gamepads and display**

- A teleop's gamepads are new objects every loop. Code that runs later, such as a command or a display line, reads `gamepad1` inside a lambda and never from a saved variable.
- Use `display.show(...)` for values read every loop, `display.put(...)` for values you set, and `display.log` for events.

**Live tuning**

- A Panels `@Configurable` class holds only `public static` numbers and booleans. Don't put `@Configurable` on a robot, a mechanism or an opmode.

## Deliberate, so don't "fix" it

- `targetSdk` is pinned to 28. The FTC SDK requires it.
- The source level is Java 8: no `var`, records, switch expressions or text blocks. Lambdas and method references are fine.
- Handoffs are off by default. The next user INIT consumes a fresh sample unless the sender's [policy](docs/guides/match-policy.md) returns `KEEP`. The age limit, robot, alliance and configuration checks always apply. Policies run even for non-HWW opmodes, so stick to the supplied metadata and return immediately. A restored pose replaces teleop's `startPose()`. Check `restoredFromAuto()` in teleop's `onInitialize()`. Keep the team's fallback for standalone teleop.
- The SDK members that HWW hides are hidden so that mistakes fail at compile time.

## Checking your work

- Build with `./gradlew :TeamCode:assembleDebug` (`.\gradlew.bat :TeamCode:assembleDebug` on Windows). The unit tests in `Hww/` cover HWW itself. There are none for robot code, so don't invent test commands.
- The build runs HWW's own checks (`HwwChecks/`) and stops with a message at the line when one fails. Fix the code. Don't suppress a check, and don't take its line out of `TeamCode/build.gradle`.
- A build that passes isn't a robot that works. Say what still needs checking on the robot: motor and encoder directions, units, gains, limits, paths, and the blue side of anything written for red.
- Never say something was tested on the robot unless the user tested it.
- This code moves real mechanisms near people. Keep travel limits in place, don't add opmodes that drive motor ports by number on a robot you haven't been told about, and point out anything that could move during INIT.

## When HWW updates

- A team gets HWW updates by syncing its fork: `git pull upstream master`, or **Sync fork** on GitHub. Afterward, build, then fix the robot code against whatever changed, using `docs/`.
- In a merge conflict on a file HWW owns, take HWW's version. The exception is `Constants.java`: keep the team's names and tuning. Never resolve a conflict by keeping an old copy of a framework file.
- `docs/` and this file update with the code, so they describe the version of HWW this repository has.
