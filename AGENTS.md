# AGENTS.md

## Repo Context

- This is Team 18650's FTC SDK fork for Decode, built on top of work that started during Into the Deep.
- Callam is the primary owner and lead student programmer. Most agent help should assume his normal use case: iterating on real robot code, tuning behavior, and fixing integration problems without losing local context.
- Eben and Peter may contribute, but `TeamCode/` is fundamentally a student-owned codebase and changes should respect that style and intent.
- The code is hand-written and heavily evolved over roughly two seasons. Some abstractions are solid, some are mid-refactor, and some are only "real" because the current opmodes use them.

## Default Agent Stance

- Optimize first for helping Callam move the robot code forward safely and quickly.
- Prefer understanding the active opmode and its live wiring over making assumptions from class names alone.
- Start with the opmode you're working on in `core/implementations/`.
- Make small, behavior-aware edits unless a larger refactor is explicitly requested.
- Do not remove or "simplify" state bridges until you confirm what cross-opmode behavior they preserve.

## Project Map

- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/`
  Lifecycle and opmode framework.
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/implementations/`
  Real opmodes. This is where current robot behavior is easiest to understand.
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/hardware/`
  Smart FTC hardware wrappers, cache management, sensor configuration, and mechanism control. `PositionControl` / `VelocityControl` (built from `motor.positionControl()` / `velocityControl()`, `crServo.positionControl(sensor)`, or a `MotorGroup` / `CRServoGroup` for several motors turning one mechanism (`hardware.motors(names...)`, `hub.motors(ports...)`, or `MotorGroup.of(motors...)` across hubs): same power to all, measured by the first motor's encoder unless `.averaged()`, direction still set per motor) drive a mechanism in its own units (work out `unitsPerTick` with `Gearing`: `GoBilda.yellowJacket(312).stage(20, 60).degreesPerTick()`, `Rev.hdHex(4, 3)`, `Rev.throughBore()`, or `Gearing.encoder(n).gearbox(r)` for anything else; `.spool(d, unit).inchesPerTick()` for linear. The vendor helpers in `hardware/gobilda/GoBilda` and `hardware/rev/Rev` use the exact stage ratios, not the rounded labels. Never take counts from the SDK motor type, whose goBILDA entry assumes the 60 RPM gearbox) with a controller, a required `tolerance` for `isBusy()`, a `Travel` (`free`, `continuous`, `wrapped`, `clamped`; chosen once per new target; `continuous` and `wrapped` keep their previous choice unless another way is better by a margin, default 1/36 of the period (10°), set with `hysteresis(margin)`. This stops sensor jitter or a wobbling target near half a turn, or a sub-360° `wrapped` dead zone, from flipping direction. `continuous` corrects with the plain error to its stored target and only re-picks the short way, statefully, past half a turn plus the margin, which also handles sensors that wrap at ±180; don't go back to re-wrapping the error every loop), and optionally a trapezoidal `profile(maxVel, maxAccel)` with `kV`/`kA`, or a velocity `maxAcceleration` ramp. Controls always limit their output to ±1, and `referenceVoltage(volts)` scales the whole output (PID, feedforward, profile terms) by volts / `hardware.getBatteryVoltage()` before that limit (turned on before tuning, any fixed value works; added to already-tuned gains, it must be the voltage they were tuned at); it lives on the control, not `SmartMotor` (which stays SDK-faithful) or the controllers (which stay pure maths). `BatteryMonitor` reads the Control Hub's input voltage only once something has asked, then at the start of a loop every 100 ms (`setBatteryReadIntervalMs`), smoothed, ignoring readings outside 7-20 V; with no valid reading the output is left unscaled. Includes `hardware/controllers/` (`PID`, `VelocityPID`, `Feedforward`, `TrapezoidProfile`; controllers implement just `calculate(target, measured)` + `reset()`) and `hardware/filters/` (`DataFilter` with an optional `reset()`, `RollingAverage`, time-based `LowPassFilter`, `SlewRateLimiter`). The PID maths (`BasePIDController`) times steps in seconds between calls, skips integral/derivative on the first call after construction or `reset()`, clamps the integral (default ±1), and applies kS toward the target. Position `PID` applies only feedforward inside its `deadband`; `VelocityPID` always runs the full loop. Arrival (`tolerance`/`isBusy`) belongs to the control, not the controller. Gravity, directional, hybrid and bang-bang controllers and the old `components/` axis classes were removed; add gravity as a `Feedforward`. Build controllers with `PID.builder().kP(..).kD(..).kS(..).feedforward(..).deadband(..).build()` (each gain also takes a `DoubleSupplier` for live tuning; `feedforward` calls add up); `VelocityPID.builder()` adds `kV`/`kS`. `PID.builder().continuous()` (for direct use such as drivetrain heading; `continuous(period)` for other units) keeps its direction near ±180° by the same default margin, set with `.hysteresis(margin)` exactly as on `Travel`. `derivativeFilter(new LowPassFilter(..))` smooths kD and is reset with the controller, so give each controller its own filter instance.
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/drive/`
  Drive configuration and Pedro Pathing constants.
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/vision/`
  AprilTag readers (`AprilTagReader`, `MultiAprilTagReader`) and `Detection` types used by aiming/localization.
- `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/utilities/`
  Persistent storage, telemetry helpers, and small support types.
- `FtcRobotController/`
  Mostly upstream FTC SDK app code. Avoid edits unless the reason is explicit.

## Primary Entry Points

- `core/OpModeCore.java`
  The base lifecycle. It owns `Hardware`, `PersistentStorage`, telemetry setup, and the per-loop cache invalidation flow.
- `core/TeleOpCore.java`
  Adds stable edge-detected gamepad handling on top of `OpModeCore`.

## Key Non-Obvious Contracts

- `OpModeCore.frameworkTick()` invalidates hardware caches every loop through `hardware.invalidateCaches()`. Hardware wrappers depend on that refresh cycle. Devices create their caches with `Device.cache(...)` (refreshed in creation order, so create a cache before any cache that reads it) and fold in sub-devices with `Device.include(...)`; `Hardware` collects them on registration. Devices don't implement `Caching` and don't expose invalidate/update methods.
- `Hardware.updateControls()` runs every `PositionControl`/`VelocityControl` at the end of `OpModeCore.tick()`, after `onTick()`, so targets set anywhere in a loop apply in that loop; nothing runs during init. Building a control claims its device, or every device in a group, all or none (a second control on any of them throws), switches a motor to `RUN_WITHOUT_ENCODER`, and sets its power every loop, so don't also call `setPower` on it. Direction comes only from `motor.setDirection(...)`. Repeating the same `setTarget` value is a no-op, so `Travel.wrapped` doesn't re-choose and flip between equivalent angles.
- `SmartMotor` behaves exactly like the SDK `DcMotorEx` (hub counts and motor direction everywhere, cached per loop), so `getCurrentPosition`, `setTargetPosition`, `getVelocity` and `setVelocity` always agree. `SmartMotor.getEncoder()` is the separate adjustable view (software zero, independent direction, overflow correction); don't route `SmartMotor`'s own methods through it again.
- `utilities/Pose` stores inches and degrees. `Pose.from(Pose2D/Pose3D)`, `toPose2D()`/`toPose3D()` and `Pose.of(units...)` convert faithfully (no yaw offset). `Pose.fromPedro(...)`/`toPedro()` keep Pedro's axes and origin and only convert heading radians/degrees; they assume Pedro's distance unit is inches, which `Constants.createPinpointConfig()` sets, so update them if that changes. The webcam `vision/Detection` adds its 180-degree turn itself. `withOffset`/`plus*` add along the parent axes; `transformBy`/`relativeTo` change frames (offset turns with the pose) using the SDK `YawPitchRollAngles` convention (intrinsic yaw about z, pitch about x, roll about y). The frame maths was checked on the JVM against that convention, including pitch -90 cameras.
- Framework hooks require no `super.on...()` call. `OpModeCore` and `TeleOpCore` perform their own setup before invoking the hooks. Keep new framework setup in the pre-init plumbing where possible.
- `Hardware` is now per-opmode, not global static state. Do not reintroduce the old `Hardware.init(...)` mental model.
- `Hardware` hands out devices two ways: by robot-config name (`hardware.motor("x")`, throws `DeviceNotFoundException` naming what *is* configured) and by hub port (`hardware.controlHub().motor(2)`, works on unconfigured ports). Methods that hand out a device or hub are plain nouns with no `get` (`motor`, `servo`, `crServo`, `analog`, `digital`, `touchSensor`, `colorSensor`, `motors`/`crServos` for groups, `camera`, `limelight`, `raw`, `controlHub`/`expansionHub`/`hubs`); getters for an object's own properties keep `get` (`getName`, `getModule`, `getRaw()`, `getEncoder`). A port lookup on a configured port returns the same object as the name lookup. That depends on `ConfiguredPorts` re-reading the active robot config XML at init; if the read fails it logs a warning and every port looks unconfigured, so a name and a port can then yield two separate objects for one device. The first request for a device creates it; the external-encoder flag on later `motor(...)` requests is ignored. `Hardware` and `Hub` only hand out general device types (motor, servo, CR servo, analog, digital, touch, color sensor). Sensor- or vendor-specific wrappers are built on one of those and read through its cache, so they are never registered with `Hardware` as devices. Vendor parts come only from their vendor class (`GoBilda`, `Rev`, `Melonbotics`, `AndyMark`, each in its own package): a method that takes a hardware handle builds a device on it (`GoBilda.ledIndicator(servo)`, `Rev.potentiometer(analog[, offset])`, `Melonbotics.analogEncoder(analog)`, `AndyMark.hexBoreAnalogEncoder(analog)`; the device classes' constructors are package-private), and one without a handle returns a `Gearing` starting point (`GoBilda.yellowJacket(312)`, `Rev.throughBore()`, `Melonbotics.encoder()`). Yellow Jacket speeds and UltraPlanetary cartridges are `@IntDef` options (`@GoBilda.YellowJacketRpm`, `@Rev.UltraPlanetaryCartridge`): Android Studio and lint reject other literals, a team constant passed in needs the same annotation or lint flags it, and values only known at run time still get the runtime `IllegalArgumentException`. The general `AnalogEncoder` is built with `new`. `AnalogEncoder` (linear 0-360° absolute encoders: Axon feedback, analog magnetic encoders) is the general one, with `setVoltageRange`, offset/`reset()`, `Direction`, `getAngle()` in [0, 360) and `getTotalAngle()`, always in the encoder's own degrees (sensors never carry a scale; whatever uses them is told it, e.g. `.unitsPerTick(Gearing.encoder(360).stage(...).degreesPerTick())`), which counts turns by spotting seam jumps; it registers an update with its input's `Hardware` so turns are counted every loop even unread, needs less than half an encoder turn per loop, and reads the unfiltered voltage because a filter would average across the seam. The vendor factories set the right range: `Melonbotics.analogEncoder` (0-3.2 V) and `AndyMark.hexBoreAnalogEncoder` (0-1.056 V), with `Melonbotics.encoder()` / `AndyMark.hexBore()` (4096 counts) for their quadrature sides; combine an absolute sensor with the one a `PositionControl` steers by through `PositionControl.Builder.absolute(encoder, unitsPerDegree[, timeConstantSeconds])` (or `absolute(pot::getAngle, unitsPerUnit[, tau])`) plus `startNear(middleOfTravel)`: the control starts from the absolute reading (matched in encoder degrees, so the seam never matters) and, with a time constant, keeps correcting slips through the package-private `FusedPosition` complementary filter. `resetPosition` throws on such a control (calibrate the sensor's offset instead); `getAbsoluteDisagreement()` shows a steady gap for a scale error and jumps for slips. It's only absolute within one encoder turn: geared down, power-on position is ambiguous once the mechanism can move further than one encoder turn covers. Don't add vendor-specific getters back to `Hardware` or `Hub`.
- Several opmodes keep subsystem references in static fields and explicitly reset them on init. That is intentional protection against stale state across FTC opmode reruns.
- `utilities/LiveMatchTuning.java` is the only intended match-facing `@Configurable` surface. Keep it scalar-only; do not add `@Configurable` back to mechanisms, subsystems, autos, or classes with complex object fields unless the Sloth patch-application cost has been reconsidered.

## Active Control Surfaces

- `core/implementations/MainTeleOp.java`
  Source of truth for the current match control map, teleop task behavior, and how subsystems are actually wired together.
- `core/implementations/AutoOpBase.java`
  Source of truth for how autonomous initialization, firing readiness, obelisk acquisition assist, and path-step execution currently work.
- `drive/pedroPathing/Constants.java`
  Shared follower and drivetrain tuning that affects both teleop follower-assisted behavior and autonomous.
- `utilities/LiveMatchTuning.java`
  Runtime Control Hub tuning for current match-facing scalar values. Autonomous path and plan constants are code-patched rather than exposed as live configurables.

## State Machines And Coordinators

- `components/subsystems/FireControlSystem.java`
  Firing/aiming coordinator. Key fields: `runLauncher`, `fallbackVelocity`, `allianceColor`, `depotAutoAimEnabled`, `firing`, and static `bearingToDepot`.
  State enum: `SEEKING`, `READYING`, `READY`.
  Hidden behavior: it falls back to depot-pose aiming when tags are not visible if configured to do so.
- `components/subsystems/VolleyFireStorageManager.java`
  Queue-driven storage/fire coordinator used by current teleop and auto flow.
  State enum: `RESTING`, `BUMPING`, `PREPARING_TO_FIRE`, `ENGAGING_FEEDER`, `FIRING`, `ENDING_FIRING`.
  Task enum: `READY_FOR_COLLECTION`, bump tasks, and fire-pattern tasks.
  Hidden behavior: it owns jam-correction timing and coordinates `Indexer`, `FeedSystem`, `IndexerStorage`, and `FireControlSystem`.
- `components/subsystems/IndexerStorage.java`
  Logical model of the three storage slots.
  Important fields/concepts: slot content, front-slot freshness, front sensor distance gating, and color classification.
  Hidden behavior: slot identity is tied to the physical indexer position through `Indexer.getNormalizedCurrentIndex()`, so content appears to "move" as the indexer rotates.
- `core/teleoptasks/tasks/FarFiringTask.java`
  Teleop automation state machine for driving to base, waiting for storage fill, returning, and draining shots.
  It depends on `TeleOpTaskContext` suppliers rather than concrete subsystem ownership.
- `core/implementations/AutoOpBase.java`
  Autonomous plan runner. `StepSpec`, `TimeoutAction`, `PlanResult`, and `AutoContext` together form a mini state-machine framework for autos.

## Implicit Bridges Between Systems

- `utilities/MatchStateStore.java`
  Persists alliance, pose, indexer slot content, index targets, turret state, and the latest seen obelisk metadata across opmodes.
  This is a real bridge between runs, not just debugging support.
- `utilities/PersistentStorage.java`
  Backing store for `MatchStateStore`. Data survives opmode switches and app restarts through Android `SharedPreferences`. (It also used to hold `ColorMatchConfig` color tuning; that class is deleted and any saved color keys are no longer read.)
- `core/teleoptasks/TeleOpTaskContext.java`
  Bridges `MainTeleOp` to task automation through suppliers for drive, storage, FCS, alliance, and runtime.
  Tasks may start successfully even when some suppliers later return `null`, so check both the context and the consumer task logic.
- `components/mechanisms/DriveBase.java`
  Has two operating modes: follower-backed when `startFollower` is `true`, and simpler mecanum/localizer mode when `false`.
  That changes which Pedro objects exist and which movement APIs are meaningful.

## Hardware And Sensor Notes

- `hardware/Hardware.java`
  Per-opmode device registry and cache owner.
- `hardware/Hub.java`
  Port-based access to one Control/Expansion Hub. Unconfigured motor ports start as the SDK's unspecified motor type, and unconfigured I2C buses default to `RevColorSensorV3`. I2C drivers it builds itself are closed by `Hardware.close()`, which `OpModeCore.runOpMode` calls in a `finally`.
- Smart wrappers in `hardware/`
  Often expose both cached state and raw-device access patterns. Read the wrapper before assuming raw FTC device semantics still apply.
- `hardware/ColorMatchConfig.java`
  Treat as legacy/obsolete unless the task is specifically about maintaining or removing old color-tuning paths.
- `frontColorSensor`
  Current storage logic expects distance sensing, not just color sensing.
- `SmartLimelight3A` and `hardware/limelight/`
  General Limelight access only. `getResult()` returns a cached `hardware.limelight.LimelightResult` (validity, age, primary tx/ty/ta, MegaTag1/2 `BotPose`) with typed results per pipeline: `Fiducial`, `ColorTarget`, `NeuralDetection`, `Barcode` (all `LimelightTarget`s, also returned together by `getTargets()`), `NeuralClassification`, and Python output. Decode tag IDs and turret aiming maths were removed on purpose; game-specific logic belongs in a separate class that reads `LimelightResult`.
  Get one by config name with `hardware.limelight(name)`, or without config: `hardware.limelight()` finds the one plugged in over USB the way the SDK's config scan does (an `eth*` interface's IPv4 address with the last number set to 1), and `hardware.limelightAt("172.29.0.1")` takes an address. None of them wait: a Limelight that hasn't booted, isn't plugged in, or (for `limelight()`) hasn't been found yet reports no results with `isConnected()` false and starts working when it answers, so a missing camera never stops the opmode. `limelight()` keeps searching on a background thread until it finds one; until then `getRaw()` is null, network calls return failure, and polling settings are applied when it connects. `switchPipeline(n)` never blocks: a background thread sends it whenever the Limelight is answering with a different pipeline (resending after 500 ms if results don't show it), so it works from init before boot and survives a Limelight reboot. `waitUntilConnected(timeout, unit)` blocks on purpose (stop throws `CancellationException`, which the SDK treats as a normal stop). A configured Limelight at the found address comes back as the same object or SDK device (via `ConfiguredPorts`); one HWW creates itself is stopped by `Hardware.close()`, since the SDK never closes it. Polling starts when `Hardware` creates the wrapper. Methods marked "network call" (`reloadPipeline`, `fetchStatus`, uploads, snapshots) block on HTTP, so keep them out of the loop; never cache or poll `fetchStatus()` per loop. The per-loop inputs `setRobotYaw` (MegaTag2) and `setPythonInputs` never block: they post from a background thread that `Hardware.close()` stops.
  Poses (bot pose, per-tag and color-target poses) come back as `utilities.Pose` in inches and degrees; `getRaw()` still gives the SDK objects. Only position and yaw are trusted on Limelight poses until the pitch/roll convention is checked on the robot (the SDK copies Limelight angle arrays into `YawPitchRollAngles` by index).
  The SDK repeats its last result forever if the Limelight stops answering, so a `LimelightResult` older than its age limit (`DEFAULT_MAX_AGE_MS` = 250, set with `SmartLimelight3A.setMaxResultAgeMs`) reports nothing: `isValid()` false, lists and bot poses empty. Don't remove that gate. `SmartLimelight3A.isNewFrame()` tells whether this loop's frame is new (by the Limelight's frame timestamp).

## How To Read This Code Effectively

- Start from the active opmode, then follow concrete subsystem construction from there.
- When behavior is surprising, inspect:
  1. opmode wiring
  2. subsystem coordinator
  3. mechanism
  4. smart hardware wrapper
- Be careful with stale abstractions and renamed classes. Some files represent older patterns that have been partially replaced.
- Do not assume a file is current just because it is widely referenced. Some legacy files remain in support of older wrappers, tuning tools, or unfinished migrations.
- Prefer caller-driven truth over old helper classes that look authoritative but are no longer the main path.

## Repo-Specific Failure Patterns

Failure modes attested by this codebase's commit history. Listed for use as a pre-flight checklist on reviews and edits. Add a new pattern only when the git log supports it; otherwise it's general judgment, not a documented pattern.

- **State-machine cleanup omissions.** Multiple historical fixes have addressed transitions that didn't clear `activeTask`, didn't reset slot content after firing, missed a `break` in a switch arm, missed an `else` for a load-task with nothing to load, or chose a state without triggering its required side effect (e.g., `feeder.trigger()` skipped on a direct-load path). When editing `VolleyFireStorageManager`, `FireControlSystem`, or the auto plan runner, audit each transition for cleanup completeness and side-effect symmetry. Witnessed: `f1062cf`, `990855a`.
- **Hardware cache correctness.** Recent fixes around the per-loop cache flow have addressed: ordering between Lynx bulk cache clear and per-device cache invalidation, treating `null` as "uncached" (it's a valid cached value, not a sentinel for empty), HSV/distance recomputed per call so two same-loop reads disagreed, and caches not being invalidated when their inputs (filter config) changed. When editing `Hardware`, `HardwareCache`, or any `Smart*` sensor wrapper, verify all four. Witnessed: `1b568fe`, `1225776`.
- **Refactors that silently drop real-world calibration.** A hotfix was needed to re-add a potentiometer offset that a refactor had removed from the device-construction signature. The compiler does not catch this; only the robot does. When changing constructors, factory methods, or builders for hardware wrappers, audit every call site for parameters that carry calibration values. Witnessed: `a667b9a`.
- **Auto subclasses overriding `onInitialize` without `super`.** `AutoOpBase.onInitialize` runs substantive setup (alliance, drive config, limelight, telemetry, obelisk state) directly in the hook, so an auto subclass that overrides it without chaining `super.onInitialize()` silently strips that setup. Six subclasses had this bug; a fix added `super.onInitialize()` to all of them (`ff42101`). The lesson is **not** "remember to call super" — it's that this hook shouldn't require super at all (it's the lone deviation from the repo's hook convention; see *Key Non-Obvious Contracts*). Apply the same check to the current hierarchy and don't add new super-requiring hooks.

A separate framework convention worth preserving even though no historical fix attests it directly:

- **Per-opmode reset of static subsystem fields.** Several opmodes hold subsystem references as `static` and explicitly reset them on init. The convention is the design — the absence of fix commits in this category suggests it's working. Removing the resets would reintroduce stale-state-across-opmode-reruns as a real failure mode.

## Editing Guidance

- Preserve Callam's control of architecture unless the requested task clearly requires structural change.
- Keep edits localized when working near teleop bindings, autonomous plans, or subsystem state transitions.
- If you change initialization order, cached hardware behavior, persisted keys, or supplier-based task wiring, explain the behavioral impact explicitly.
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

- A Codex-side skill at `.codex/skills/review-recent-commits/SKILL.md` encodes the same opmode-first reading order this file teaches. Useful as a cross-reference, but `AGENTS.md` remains the canonical agent guide.

## Keeping This File Current

- Update this file whenever any of the following change:
  - the primary match teleop opmode
  - the autonomous framework shape
  - subsystem ownership boundaries
  - persistent-storage keys or cross-opmode state behavior
  - teleop task bridges
  - major state machines
  - the expected source of truth for driver bindings
- When adding a new subsystem or coordinator, add:
  - where it is constructed
  - which opmodes actually use it
  - its main state enum or queue model, if any
  - any hidden dependencies on other systems
- When removing or replacing a state machine, delete or rewrite the corresponding section here in the same change.
- If a refactor changes which file is the real control surface, update the "Primary Entry Points" and "Active Control Surfaces" sections immediately.
- If you discover this file is stale during a task, fix `AGENTS.md` as part of that task rather than leaving a note for later.
