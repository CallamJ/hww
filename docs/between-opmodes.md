# Transfer state from autonomous to teleop

[MatchHandoff](reference/match-handoff.md) transfers a recent set of measurements to a matching teleop at INIT. Both opmodes opt in. A practice teleop can omit `handoff()` to start fresh.

## What starts fresh

Each INIT creates a new robot, mechanisms, controls, display and scheduler. Commands end at STOP. Software zeros set by `motor.resetEncoder()`, `encoder.reset()` and `control.resetPosition(...)` belong to one run.

## What carries over

| State | Lifetime |
| --- | --- |
| Match snapshot | By default, until the next user INIT or 30 seconds after the last sample, whichever comes first |
| Hub encoder count | Until hub power loss or a hub count reset |
| Sensor state, such as Pinpoint position | Depends on the sensor, its power and the initialization settings |
| Static fields | Can survive until the app restarts or code reloads |
| [PersistentStorage](guides/persistent-storage.md) | Across opmodes, app restarts and power cycles until removed or app data is cleared |

## Passing values from autonomous to teleop

### Declare the measurements

Import `org.firstinspires.ftc.teamcode.core.MatchHandoff` in the robot class. This field records the field pose, the lift's measured height and a team-defined count. Each lambda receives the robot for the current run.

```java
private int collected;

public static final MatchHandoff<Chip> MATCH = MatchHandoff.builder(Chip.class)
        .pose()
        .position("Lift (in)", r -> r.lift)
        .value("Collected", r -> r.collected, (r, n) -> r.collected = n)
        .maxAgeSeconds(30)
        .build();
```

### Opt in on both sides

Add this override to both `RobotAuto<Chip>` and `RobotTeleOp<Chip>`. They must return **the same object**. Calling `build()` separately creates incompatible configurations.

```java
@Override
protected MatchHandoff<Chip> handoff() {
    return Chip.MATCH;
}
```

### Verify the restore at INIT

Teleop applies an accepted snapshot before `onInitialize()`. Check the Driver Station for the source, age and restored values, or the reason the handoff was skipped.

```text
Alliance: RED
Handoff: restored from RedFarAuto (4.2 s old)
Restored at INIT
  Pose: (x=-48.0, y=50.0, heading=90.0)
  Lift (in): 6.5
  Collected: 2
```

The restored values disappear from the display at START. Register `display.show(...)` for live readings. [restoredFromAuto](reference/robot-tele-op.md#restoredfromauto) reports success during `onInitialize()`.

### What the settings do

| [Builder setting](reference/match-handoff-builder.md) | Effect |
| --- | --- |
| `pose()` | Reads `getPose()` and calls `setPose(...)` on the new robot. A restored pose skips teleop's `startPose()`. Other handoffs preserve the usual fallback. |
| `position(name, control)` | Copies a relative `PositionControl` measurement through `resetPosition(...)`. A new control remains idle. Omit controls that use absolute sensors. |
| `value(name, getter, setter)` | Reads a value every active auto loop and invokes the setter once on the new robot at INIT. |
| `maxAgeSeconds(seconds)` | Sets the maximum time from the sample to the next INIT. The default is 30 seconds. Waiting for START after acceptance does not invalidate the restore. |

Choose unique names. Use supported numeric values, booleans, characters, strings, enum constants or HWW poses. For a hub position control, use `.value("Arm (deg)", r -> r.arm.getPosition(), (r, angle) -> r.arm.resetPosition(angle))`. Keep getters quick. Limit setters to restoring data because motor or servo writes at INIT can move hardware.

### When it starts fresh

HWW samples after commands and controls in each active auto loop. **STOP before routine completion can still produce a handoff.** At least one active loop must have completed successfully. An interrupted loop leaves the previous completed sample available. STOP in INIT, no active loops or an auto crash leaves no usable sample.

By default, the next user opmode to reach INIT consumes the opportunity. A different alliance, robot class or handoff instance, an intervening test, or a second teleop INIT starts fresh. The snapshot exists in memory and disappears on app restart.

A throwing getter, `null`, a nonfinite number or an unsupported value invalidates that whole sample. A later good loop can replace it. If the latest sample is invalid, teleop starts fresh. A failed setter stops INIT with the value's name to prevent driving with a partial restore.

Manual movement between runs can invalidate saved readings. HWW cannot detect it. Set a known pose and recalibrate moved mechanisms at INIT. Reinitialization alone can leave hardware counts unchanged.

### Keeping or discarding a snapshot

A sender can install a [HandoffPolicy](reference/handoff-policy.md) on the shared configuration. The following alternative to `MATCH` discards runs shorter than five seconds and retains a snapshot through a team's `SensorCheck` diagnostic. Add `import static org.firstinspires.ftc.teamcode.core.HandoffPolicy.Decision.*;` to the robot file.

```java
public static final MatchHandoff<Chip> MATCH = MatchHandoff.builder(Chip.class)
        .pose()
        .position("Lift (in)", r -> r.lift)
        .policy((snapshot, next) -> {
            if (snapshot.autoRunSeconds() < 5) return DISCARD.because("short test run");
            if (next.is(SensorCheck.class)) return KEEP.because("checking sensors");
            return DEFAULT;
        })
        .build();
```

| [Decision](reference/handoff-policy-decision.md) | Effect at this INIT |
| --- | --- |
| `DEFAULT` | Restore for an eligible teleop. Otherwise discard. |
| `KEEP` | Start this run fresh and offer the original snapshot at the next user INIT. |
| `DISCARD` | Start fresh and remove the snapshot. |
| `RESTORE` | Restore once if eligible. An incompatible opmode still discards the snapshot. |

[next.canRestore()](reference/handoff-policy-next-op-mode.md#canrestore) requires a teleop with the same robot class, alliance and handoff object. `next.is(...)` includes subclasses. Use `next.opModeClass()` for exact class comparisons.

The [snapshot](reference/handoff-policy-snapshot.md) supplies the auto class, alliance, age, elapsed auto time and number of intervening opmodes. `routineCompleted()` is true only after normal completion by the sampled loop. `autoRunSeconds()` includes time after completion up to that sample.

Only valid, unexpired snapshots reach the policy. **KEEP preserves the original age.** A new published auto handoff replaces the old one. Restoration consumes it.

HWW logs the decision and any `because(...)` message and displays them at INIT. For a non-HWW opmode the policy runs on the SDK event loop and reports to the hub log only. Use the supplied metadata and return immediately without hardware or gamepad access.

## Encoder zeros

A new motor starts with the hub's count. [Encoder zeros](concepts/encoder-zeros.md) compares software calibration and hub resets. A known starting position at power-on can provide a shared zero as long as nothing resets the count.

To zero the hub in autonomous, retain the motor alongside its control. Place these members in `LiftBot`.

```java
public final SmartMotor liftMotor;     // kept, so an opmode can zero the hub's count
public final PositionControl lift;

public LiftBot(RobotContext context) {
    super(context);
    liftMotor = hardware().motor("lift");
    lift = liftMotor.positionControl()
            .unitsPerTick(GoBilda.yellowJacket(312).spool(1.5, DistanceUnit.INCH).inchesPerTick())
            .controller(PID.builder().kP(0.12).build())
            .tolerance(0.25)
            .build();
}
```

In the autonomous only, reset at a known position before assigning a target.

```java
@Override
protected void onInitialize() {
    robot.liftMotor.resetHubCount();   // Reset in autonomous with the lift fully lowered.
}
```

A reset in the robot constructor runs in every opmode. A motor reset changes the measurement while retaining the control's numeric target. For an active control, calibrate with [resetPosition](reference/position-control.md#resetposition). A control with an [absolute sensor](concepts/absolute-sensors.md) aligns from its first reading.

## Nothing is held at first

Restoring a measurement leaves a new control idle. To hold a raised lift, select the hold after restoration in teleop.

```java
@Override
protected void onInitialize() {
    robot.lift.holdCurrentPosition();
}
```

## The robot's position

Without a restored pose or `startPose()`, initialization depends on the localizer. The supplied Pinpoint settings recalibrate the IMU and preserve position. Set a known pose with `startPose()` or `robot.setPose(...)`. To correct heading alone, face the driver-forward direction and call [resetHeading](reference/pedro-drive.md#resetheading).

## Static fields

A static field can retain a previous run's data. Prefer instance fields for per-run state. See [Persistent settings](guides/persistent-storage.md) for long-lived data.

## Saving values

Use [PersistentStorage](guides/persistent-storage.md) for settings that must survive a restart. It has no automatic match, alliance or freshness checks.
