# AGENTS.md

## Repo Context

- HWW is Team 18650's hardware-wrapper fork of the FTC SDK: the shared base the team's season repo (`18650-sdk-biobuzz`) and `hww-swerve` sync from. It holds the opmode framework, the command system, hardware wrappers and mechanism control, vision helpers, and Pedro Pathing tuning, but no robot code; robot opmodes and subsystems live in the forks.
- Callam is the primary owner and lead student programmer. Most agent help should assume his normal use case: evolving the framework and hardware APIs so they stay simple to use from robot code, without losing local context.
- Eben and Peter may contribute, but `TeamCode/` is fundamentally a student-owned codebase and changes should respect that style and intent.
- The code is hand-written and evolved over several seasons. APIs here are used by the forks, so renames and behaviour changes ripple downstream on the next sync; say so when making them.

## Default Agent Stance

- Optimize first for helping Callam move the framework and hardware APIs forward safely and quickly.
- Read the class you're changing and its callers (including docs, examples, and this file) before assuming behaviour from names alone.
- Make small, behavior-aware edits unless a larger refactor is explicitly requested.
- Check API behaviour with small JVM programs against the Gradle-built classes where possible, and say what still needs the robot.

## Project Map

- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/`
  Lifecycle and opmode framework.
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`
  Where opmodes go in the forks (the README points users here). Empty in HWW, which has no robot opmodes.
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/hardware/`
  Smart FTC hardware wrappers, cache management, sensor configuration, and mechanism control. `PositionControl` / `VelocityControl` (built from `motor.positionControl()` / `velocityControl()`, `crServo.positionControl(sensor)`, or a `MotorGroup` / `CRServoGroup` for several motors turning one mechanism (`hardware.motors(names...)`, `hub.motors(ports...)`, or `MotorGroup.of(motors...)` across hubs): same power to all, measured by the first motor's encoder unless `.averaged()`, direction still set per motor) drive a mechanism in its own units (work out `unitsPerTick` with `Gearing`: `GoBilda.yellowJacket(312).stage(20, 60).degreesPerTick()`, `Rev.hdHex(4, 3)`, `Rev.throughBore()`, or `Gearing.encoder(n).gearbox(r)` for anything else; `.spool(d, unit).inchesPerTick()` for linear. The vendor helpers in `hardware/gobilda/GoBilda` and `hardware/rev/Rev` use the exact stage ratios, not the rounded labels. Never take counts from the SDK motor type, whose goBILDA entry assumes the 60 RPM gearbox) with a controller, a required `tolerance` for `isBusy()`, a `Travel` (`free`, `continuous`, `wrapped`, `clamped`; chosen once per new target; `continuous` and `wrapped` keep their previous choice unless another way is better by a margin, default 1/36 of the period (10°), set with `hysteresis(margin)`. This stops sensor jitter or a wobbling target near half a turn, or a sub-360° `wrapped` dead zone, from flipping direction. `continuous` corrects with the plain error to its stored target and only re-picks the short way, statefully, past half a turn plus the margin, which also handles sensors that wrap at ±180; don't go back to re-wrapping the error every loop), and optionally a trapezoidal `profile(maxVel, maxAccel)` with `kV`/`kA`, or a velocity `maxAcceleration` ramp. Controls always limit their output to ±1, and `referenceVoltage(volts)` scales the whole output (PID, feedforward, profile terms) by volts / `hardware.getBatteryVoltage()` before that limit (turned on before tuning, any fixed value works; added to already-tuned gains, it must be the voltage they were tuned at); it lives on the control, not `SmartMotor` (which stays SDK-faithful) or the controllers (which stay pure maths). `BatteryMonitor` reads the Control Hub's input voltage only once something has asked, then at the start of a loop every 100 ms (`setBatteryReadIntervalMs`), smoothed, ignoring readings outside 7-20 V; with no valid reading the output is left unscaled. Includes `hardware/controllers/` (`PID`, `VelocityPID`, `Feedforward`, `TrapezoidProfile`; controllers implement just `calculate(target, measured)` + `reset()`) and `hardware/filters/` (`DataFilter` with an optional `reset()`, `RollingAverage`, time-based `LowPassFilter`, `SlewRateLimiter`). The PID maths (`BasePIDController`) times steps in seconds between calls, skips integral/derivative on the first call after construction or `reset()`, clamps the integral (default ±1), and applies kS toward the target. Position `PID` applies only feedforward inside its `deadband`; `VelocityPID` always runs the full loop. Arrival (`tolerance`/`isBusy`) belongs to the control, not the controller. Gravity, directional, hybrid and bang-bang controllers and the old `components/` axis classes were removed; add gravity as a `Feedforward`. Build controllers with `PID.builder().kP(..).kD(..).kS(..).feedforward(..).deadband(..).build()` (each gain also takes a `DoubleSupplier` for live tuning; `feedforward` calls add up); `VelocityPID.builder()` adds `kV`/`kS`. `PID.builder().continuous()` (for direct use such as drivetrain heading; `continuous(period)` for other units) keeps its direction near ±180° by the same default margin, set with `.hysteresis(margin)` exactly as on `Travel`. `derivativeFilter(new LowPassFilter(..))` smooths kD and is reset with the controller, so give each controller its own filter instance.
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/commands/`
  Command system modelled on Pedro's Ivy, but with a scheduler per opmode run (`OpModeCore` owns it and exposes `schedule`/`cancel`/`cancelAll`/`isScheduled`/`setDefault`/`removeDefault`/`getScheduler()`). A `Command` is `start` / `update` / `isDone` / `end(interrupted)` plus `requirements()`; build one with `Command.build().onStart(..).onUpdate(..).doneWhen(..).onEnd(..).requires(..)` or the `Commands` factories (`instant`, `run`, `waitSeconds`, `waitUntil`, `sequence`, `parallel`, `race`, `deadline`, `repeat`, `forever`, `either`, `select`, `defer(factory, requirements...)`) and fluent `then`/`with`/`raceWith`/`until`/`withTimeout`/`unless`. Controls hand out commands that require them: `PositionControl.moveTo`, `VelocityControl.spinUpTo`/`spinDown`; `drive/DriveCommands.follow(follower, path)` for Pedro 3 (requires the follower, holds position if interrupted; the opmode still calls `follower.update()`). Rules: `schedule()` only queues; the scheduler starts queued commands at the start of its update (later in the same loop for opmode hook code, the next loop from inside a command, never during init). Newest wins on a shared requirement unless the new one is `.ifBusy(WAIT|SKIP)` or the running one is `.uninterruptible()` (then the new one is skipped, or waits with WAIT). `setDefault(cmd)` runs a command whenever its requirements are free, restarting it fresh each time; any other command takes over from a default regardless of options. Groups hold all their parts' requirements for their whole run; a sequence hands over to its next step in the same loop; `end()` is only called on commands that started; `repeat`/`forever` start each further run the loop after the last finished. Decorators (`ifBusy`, `uninterruptible`, `requires` on a non-builder) return new objects, so cancel what was scheduled. Priorities and suspend from Ivy were left out on purpose (use `uninterruptible` and defaults). `OpModeCore`'s internal start step is the private `runStartHook()`, not `run()`, so `run(...)` in an opmode resolves to the command factory; don't add a `run` method back to the framework classes.
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/drive/`
  Drive configuration and Pedro Pathing constants.
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/vision/`
  AprilTag readers (`AprilTagReader`, `MultiAprilTagReader`) and `Detection` types used by aiming/localization.
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/utilities/`
  `Pose`, `PrettyTelemetry`, `PersistentStorage`, and small support types (`Direction`, `AngleUnit`, `Notifier`, `RollingPercentileWindow`).
- `FtcRobotController/`
  Mostly upstream FTC SDK app code. Avoid edits unless the reason is explicit.

## Primary Entry Points

- `core/OpModeCore.java`
  The base lifecycle. It owns `Hardware`, `PersistentStorage`, telemetry setup, and the per-loop cache invalidation flow.
- `core/TeleOpCore.java`
  Adds stable edge-detected gamepad handling on top of `OpModeCore`.
- `hardware/Hardware.java`
  Where every device comes from (by config name or hub port), and where control and battery updates run.
- `commands/Scheduler.java`
  The rules for scheduling, sharing, and default commands.

## Key Non-Obvious Contracts

- `OpModeCore.frameworkTick()` invalidates hardware caches every loop through `hardware.invalidateCaches()`. Hardware wrappers depend on that refresh cycle. Devices create their caches with `Device.cache(...)` (refreshed in creation order, so create a cache before any cache that reads it) and fold in sub-devices with `Device.include(...)`; `Hardware` collects them on registration. Devices don't implement `Caching` and don't expose invalidate/update methods.
- `OpModeCore.tick()` runs `beforeTick()`, `frameworkTick()`, `onTick()`, then the command scheduler, then `Hardware.updateControls()`, which runs every `PositionControl`/`VelocityControl`, so targets set anywhere in a loop apply in that loop; nothing runs during init. Building a control claims its device, or every device in a group, all or none (a second control on any of them throws), switches a motor to `RUN_WITHOUT_ENCODER`, and sets its power every loop, so don't also call `setPower` on it. Direction comes only from `motor.setDirection(...)`. Repeating the same `setTarget` value is a no-op, so `Travel.wrapped` doesn't re-choose and flip between equivalent angles.
- `SmartMotor` behaves exactly like the SDK `DcMotorEx` (hub counts and motor direction everywhere, cached per loop), so `getCurrentPosition`, `setTargetPosition`, `getVelocity` and `setVelocity` always agree. `SmartMotor.getEncoder()` is the separate adjustable view (software zero, independent direction, overflow correction); don't route `SmartMotor`'s own methods through it again.
- `utilities/Pose` stores inches and degrees. `Pose.from(Pose2D/Pose3D)`, `toPose2D()`/`toPose3D()` and `Pose.of(units...)` convert faithfully (no yaw offset). `Pose.fromPedro(...)`/`toPedro()` keep Pedro's axes and origin and only convert heading radians/degrees; they assume Pedro's distance unit is inches, which `Constants.createPinpointConfig()` sets, so update them if that changes. The webcam `vision/Detection` adds its 180-degree turn itself. `withOffset`/`plus*` add along the parent axes; `transformBy`/`relativeTo` change frames (offset turns with the pose) using the SDK `YawPitchRollAngles` convention (intrinsic yaw about z, pitch about x, roll about y). The frame maths was checked on the JVM against that convention, including pitch -90 cameras.
- Framework hooks require no `super.on...()` call. `OpModeCore` and `TeleOpCore` perform their own setup before invoking the hooks. Keep new framework setup in the pre-init plumbing where possible.
- `Hardware` is now per-opmode, not global static state. Do not reintroduce the old `Hardware.init(...)` mental model.
- `Hardware` hands out devices two ways: by robot-config name (`hardware.motor("x")`, throws `DeviceNotFoundException` naming what *is* configured) and by hub port (`hardware.controlHub().motor(2)`, works on unconfigured ports). Methods that hand out a device or hub are plain nouns with no `get` (`motor`, `servo`, `crServo`, `analog`, `digital`, `touchSensor`, `colorSensor`, `motors`/`crServos` for groups, `camera`, `limelight`, `raw`, `controlHub`/`expansionHub`/`hubs`); getters for an object's own properties keep `get` (`getName`, `getModule`, `getRaw()`, `getEncoder`). A port lookup on a configured port returns the same object as the name lookup. That depends on `ConfiguredPorts` re-reading the active robot config XML at init; if the read fails it logs a warning and every port looks unconfigured, so a name and a port can then yield two separate objects for one device. The first request for a device creates it; the external-encoder flag on later `motor(...)` requests is ignored. `Hardware` and `Hub` only hand out general device types (motor, servo, CR servo, analog, digital, touch, color sensor). Sensor- or vendor-specific wrappers are built on one of those and read through its cache, so they are never registered with `Hardware` as devices. Vendor parts come only from their vendor class (`GoBilda`, `Rev`, `Melonbotics`, `AndyMark`, each in its own package): a method that takes a hardware handle builds a device on it (`GoBilda.ledIndicator(servo)`, `Rev.potentiometer(analog[, offset])`, `Melonbotics.analogEncoder(analog)`, `AndyMark.hexBoreAnalogEncoder(analog)`; the device classes' constructors are package-private), and one without a handle returns a `Gearing` starting point (`GoBilda.yellowJacket(312)`, `Rev.throughBore()`, `Melonbotics.encoder()`). Yellow Jacket speeds and UltraPlanetary cartridges are `@IntDef` options (`@GoBilda.YellowJacketRpm`, `@Rev.UltraPlanetaryCartridge`): Android Studio and lint reject other literals, a team constant passed in needs the same annotation or lint flags it, and values only known at run time still get the runtime `IllegalArgumentException`. The general `AnalogEncoder` is built with `new`. `AnalogEncoder` (linear 0-360° absolute encoders: Axon feedback, analog magnetic encoders) is the general one, with `setVoltageRange`, offset/`reset()`, `Direction`, `getAngle()` in [0, 360) and `getTotalAngle()`, always in the encoder's own degrees (sensors never carry a scale; whatever uses them is told it, e.g. `.unitsPerTick(Gearing.encoder(360).stage(...).degreesPerTick())`), which counts turns by spotting seam jumps; it registers an update with its input's `Hardware` so turns are counted every loop even unread, needs less than half an encoder turn per loop, and reads the unfiltered voltage because a filter would average across the seam. The vendor factories set the right range: `Melonbotics.analogEncoder` (0-3.2 V) and `AndyMark.hexBoreAnalogEncoder` (0-1.056 V), with `Melonbotics.encoder()` / `AndyMark.hexBore()` (4096 counts) for their quadrature sides; combine an absolute sensor with the one a `PositionControl` steers by through `PositionControl.Builder.absolute(encoder, unitsPerDegree[, timeConstantSeconds])` (or `absolute(pot::getAngle, unitsPerUnit[, tau])`) plus `startNear(middleOfTravel)`: the control starts from the absolute reading (matched in encoder degrees, so the seam never matters) and, with a time constant, keeps correcting slips through the package-private `FusedPosition` complementary filter. `resetPosition` throws on such a control (calibrate the sensor's offset instead); `getAbsoluteDisagreement()` shows a steady gap for a scale error and jumps for slips. It's only absolute within one encoder turn: geared down, power-on position is ambiguous once the mechanism can move further than one encoder turn covers. Don't add vendor-specific getters back to `Hardware` or `Hub`.
- Panels `@Configurable` classes must stay scalar-only: Sloth recursively serializes their public static fields when it loads, so objects, enums, arrays, collections and hardware fields belong elsewhere. Don't put `@Configurable` on mechanisms, subsystems, autos, or classes with object fields; feed tuned numbers into controls through `DoubleSupplier` gains instead.

## Persistence

- `utilities/PersistentStorage.java`
  Static store over Android `SharedPreferences` (primitives, strings, sets, and Gson objects) that survives opmode switches and app restarts. `OpModeCore.initialize()` calls `PersistentStorage.init`. Forks use it to carry match state (alliance, pose, mechanism positions) from auto into teleop, so treat existing keys there as a cross-opmode contract. Any old `ColorMatchConfig` color keys are no longer read.

## Hardware And Sensor Notes

- `hardware/Hardware.java`
  Per-opmode device registry and cache owner.
- `hardware/Hub.java`
  Port-based access to one Control/Expansion Hub. Unconfigured motor ports start as the SDK's unspecified motor type, and unconfigured I2C buses default to `RevColorSensorV3`. I2C drivers it builds itself are closed by `Hardware.close()`, which `OpModeCore.runOpMode` calls in a `finally`.
- Smart wrappers in `hardware/`
  Often expose both cached state and raw-device access patterns. Read the wrapper before assuming raw FTC device semantics still apply.
- `SmartLimelight3A` and `hardware/limelight/`
  General Limelight access only. `getResult()` returns a cached `hardware.limelight.LimelightResult` (validity, age, primary tx/ty/ta, MegaTag1/2 `BotPose`) with typed results per pipeline: `Fiducial`, `ColorTarget`, `NeuralDetection`, `Barcode` (all `LimelightTarget`s, also returned together by `getTargets()`), `NeuralClassification`, and Python output. Decode tag IDs and turret aiming maths were removed on purpose; game-specific logic belongs in a separate class that reads `LimelightResult`.
  Get one by config name with `hardware.limelight(name)`, or without config: `hardware.limelight()` finds the one plugged in over USB the way the SDK's config scan does (an `eth*` interface's IPv4 address with the last number set to 1), and `hardware.limelightAt("172.29.0.1")` takes an address. None of them wait: a Limelight that hasn't booted, isn't plugged in, or (for `limelight()`) hasn't been found yet reports no results with `isConnected()` false and starts working when it answers, so a missing camera never stops the opmode. `limelight()` keeps searching on a background thread until it finds one; until then `getRaw()` is null, network calls return failure, and polling settings are applied when it connects. `switchPipeline(n)` never blocks: a background thread sends it whenever the Limelight is answering with a different pipeline (resending after 500 ms if results don't show it), so it works from init before boot and survives a Limelight reboot. `waitUntilConnected(timeout, unit)` blocks on purpose (stop throws `CancellationException`, which the SDK treats as a normal stop). A configured Limelight at the found address comes back as the same object or SDK device (via `ConfiguredPorts`); one HWW creates itself is stopped by `Hardware.close()`, since the SDK never closes it. Polling starts when `Hardware` creates the wrapper. Methods marked "network call" (`reloadPipeline`, `fetchStatus`, uploads, snapshots) block on HTTP, so keep them out of the loop; never cache or poll `fetchStatus()` per loop. The per-loop inputs `setRobotYaw` (MegaTag2) and `setPythonInputs` never block: they post from a background thread that `Hardware.close()` stops.
  Poses (bot pose, per-tag and color-target poses) come back as `utilities.Pose` in inches and degrees; `getRaw()` still gives the SDK objects. Only position and yaw are trusted on Limelight poses until the pitch/roll convention is checked on the robot (the SDK copies Limelight angle arrays into `YawPitchRollAngles` by index).
  The SDK repeats its last result forever if the Limelight stops answering, so a `LimelightResult` older than its age limit (`DEFAULT_MAX_AGE_MS` = 250, set with `SmartLimelight3A.setMaxResultAgeMs`) reports nothing: `isValid()` false, lists and bot poses empty. Don't remove that gate. `SmartLimelight3A.isNewFrame()` tells whether this loop's frame is new (by the Limelight's frame timestamp).

## How To Read This Code Effectively

- Start from how a user reaches the code: an opmode hook, a `Hardware`/`Hub` getter, a vendor factory, or a command.
- When behaviour is surprising, inspect in order:
  1. the opmode lifecycle (`OpModeCore.tick()` order)
  2. the command scheduler (what holds which requirement)
  3. the control (`PositionControl`/`VelocityControl`: units, travel, absolute sensor, voltage)
  4. the smart hardware wrapper and its per-loop cache
- Class docs carry the usage rules and examples; keep them in step with behaviour, along with this file and the README.
- Prefer caller-driven truth over helper classes that look authoritative but are no longer the main path.

## Repo-Specific Failure Patterns

Failure modes attested by this codebase's commit history. Listed for use as a pre-flight checklist on reviews and edits. Add a new pattern only when the git log supports it; otherwise it's general judgment, not a documented pattern.

- **State-machine cleanup omissions.** The Decode robot's coordinators (now in the forks) needed repeated fixes for transitions that didn't clear the active task, didn't reset state after an action, missed a `break`, missed an `else` for an empty case, or chose a state without its required side effect. The same audit applies to commands and the scheduler: every path out of a command (finished, interrupted, never started) must leave requirements released and side effects symmetric, and `end()` must only run after `start()`. Witnessed: `f1062cf`, `990855a`.
- **Hardware cache correctness.** Recent fixes around the per-loop cache flow have addressed: ordering between Lynx bulk cache clear and per-device cache invalidation, treating `null` as "uncached" (it's a valid cached value, not a sentinel for empty), HSV/distance recomputed per call so two same-loop reads disagreed, and caches not being invalidated when their inputs (filter config) changed. When editing `Hardware`, `HardwareCache`, or any `Smart*` sensor wrapper, verify all four. Witnessed: `1b568fe`, `1225776`.
- **Refactors that silently drop real-world calibration.** A hotfix was needed to re-add a potentiometer offset that a refactor had removed from the device-construction signature. The compiler does not catch this; only the robot does. When changing constructors, factory methods, or builders for hardware wrappers, audit every call site for parameters that carry calibration values. Witnessed: `a667b9a`.
- **Hooks that need `super`.** An auto base class once ran essential setup inside `onInitialize`, so six subclasses that overrode it without `super.onInitialize()` silently lost it (`ff42101`). The lesson is that framework hooks must never require `super`: keep framework setup in the pre-init plumbing (`initialize()`, `frameworkInitialize()`, `frameworkTick()`), as `OpModeCore` and `TeleOpCore` do, and don't add super-requiring hooks.

Framework conventions worth preserving even though no fix commit attests them:

- **State belongs to one opmode run.** `Hardware`, the command scheduler, and everything they create are instance fields of the opmode, so nothing leaks between runs. Static fields (in forks' opmodes, or the static `PersistentStorage`) survive between runs and must be reset or treated as deliberate cross-run state.

## Editing Guidance

- Preserve Callam's control of architecture unless the requested task clearly requires structural change.
- Keep edits localized, and when an API that forks call changes, say what they need to update on the next sync.
- If you change initialization order, the tick order, cached hardware behavior, persisted keys, or command scheduling rules, explain the behavioral impact explicitly.
- Do not "clean up" implicit persistence or control-handoff behavior unless you can describe what user-visible behavior replaces it.

## Toolchain And Dependencies

- Gradle modules are `:FtcRobotController` (Android library, vendored upstream) and `:TeamCode` (Android application, depends on `:FtcRobotController`). Package root is `org.firstinspires.ftc.teamcode`; app id is `com.qualcomm.ftcrobotcontroller`.
- Android Gradle Plugin 8.7.0, `compileSdk` 35 (TeamCode) / 34 (FtcRobotController), `minSdk` 24, Java 8 source/target, NDK 21.3.6528147, ABIs `armeabi-v7a` + `arm64-v8a`.
- `targetSdk` is intentionally pinned to 28 with `//noinspection ExpiredTargetSdkVersion` in `build.common.gradle`. Do not "fix" it — it is a deliberate FTC SDK requirement.
- `versionCode` and `versionName` are scraped at configure time from `FtcRobotController/src/main/AndroidManifest.xml` by a regex in `build.common.gradle`. Bump version fields there, not in TeamCode.
- FTC SDK pinned to `org.firstinspires.ftc:* @ 11.2.0` across RobotCore, Hardware, FtcCommon, Vision, Inspection, Blocks, OnBotJava, RobotServer.
- Pedro Pathing pinned to `com.pedropathing:revhub:3.0.2` with `com.pedropathing:tuning:1.0.0` for the Pedro tuning opmode. Pedro 3.x is a major API redesign; use its current quickstart and docs when changing paths or drivetrain code.
- Hot reload comes from Sloth: `dev.frozenmilk.sinister:Sloth:0.2.4` plus the `dev.frozenmilk:Load:0.2.4` Gradle plugin, applied in `TeamCode/build.gradle` as `dev.frozenmilk.sinister.sloth.load` (after `build.common.gradle`). It adds the `deploySloth` and `removeSlothRemote` tasks.
- Shared IntelliJ run configs live in `.run/` and are committed: `Deploy Sloth` runs `:TeamCode:deploySloth`, and `TeamCode` runs `removeSlothRemote` before the normal install. `settings.gradle` pins `rootProject.name = 'HWW'` so the `TeamCode` config's module reference (`HWW.TeamCode`) resolves in any clone directory; do not rename it without updating `.run/TeamCode.run.xml`.
- `@Configurable` runtime tuning and dashboard telemetry come from the Sloth build of Panels: `com.bylazar.sloth:fullpanels:0.2.4+1.0.12`. `OpModeCore` mirrors `PrettyTelemetry` to Panels.
- Non-default Maven sources: `https://maven.brott.dev/` (Road Runner) and `https://repo.dairy.foundation/releases` + `/snapshots` (Sloth and the Sloth build of Panels). Pedro 3.x artifacts publish to Maven Central.
- The `sugar` branch carries the alternative Sugar Snap/Glaze toolchain (`io.github.callamj.sugar`) in place of Sloth + Panels. It still has the old swerve tester opmodes, which now live in the `hww-swerve` fork on master.
- TeamCode-only Java deps worth noticing while reading utilities/persistence code: `commons-math3:3.6.1`, `jackson-databind:2.13.4.2`.

## Validation Guidance

- Useful local commands:
  - `.\gradlew.bat :TeamCode:assembleDebug` — TeamCode debug APK only
  - `.\gradlew.bat assembleDebug` — both modules
  - `.\gradlew.bat lint`
  - `.\gradlew.bat clean`
- There is no JUnit or instrumentation test suite. `gradlew test` is effectively a no-op; do not invent test commands.
- A compile is necessary but not sufficient for robot-facing changes.
- For subsystem or opmode edits, call out what still needs driver-station or on-robot validation.

## Cross-Tool Notes

- A Codex-side skill at `.codex/skills/review-recent-commits/SKILL.md` follows the same reading order this file teaches. Useful as a cross-reference, but `AGENTS.md` remains the canonical agent guide.

## Keeping This File Current

- Update this file whenever any of the following change:
  - the opmode lifecycle or tick order
  - the command system's scheduling rules
  - how devices are handed out (getters, naming, vendor factories)
  - control, units, or sensor conventions (`unitsPerTick`, `Travel`, absolute sensors, voltage compensation)
  - persistent-storage keys or cross-opmode state behavior
  - the toolchain or dependency pins
- If you discover this file is stale during a task, fix `AGENTS.md` as part of that task rather than leaving a note for later.
