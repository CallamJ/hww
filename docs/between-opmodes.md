# Between opmodes

Every time an opmode is initialized, HWW starts fresh. Knowing what carries over, and what doesn't, saves a lot of confusion between autonomous and teleop.

## What starts fresh

- The robot. A new robot object is built, with new mechanisms and controls.
- Commands. The scheduler starts empty, and stopping an opmode cancels whatever was running.
- Zeros set in software: `motor.resetEncoder()`, an encoder's `reset()`, and a control's `resetPosition(...)`.
- The display.

## What carries over

| What | Until |
| --- | --- |
| Values you choose in a [MatchHandoff](#passing-values-from-autonomous-to-teleop) | By default, the next user INIT or 30 seconds, whichever comes first |
| The hub's own encoder counts | The hub loses power, or you call `resetHubCount()` |
| `static` fields in your classes | The Robot Controller app restarts, or new code is hot-reloaded |
| Values in `PersistentStorage` | You remove them. They survive restarts and power cycles |
| What a sensor keeps inside itself, such as a Pinpoint's position | That sensor loses power or is reset |

## Passing values from autonomous to teleop

Use `MatchHandoff` when one teleop should pick up where autonomous stopped. Both opmodes opt in. A practice teleop can start fresh by leaving it out.

**Choose the values once in your robot class.** This example carries the robot's field pose, a lift's measured height and a count you keep yourself. Leave out any lines you don't need.

```java
private int collected;

public static final MatchHandoff<Chip> MATCH = MatchHandoff.builder(Chip.class)
        .pose()
        .position("Lift (in)", r -> r.lift)
        .value("Collected", r -> r.collected, (r, n) -> r.collected = n)
        .maxAgeSeconds(30)
        .build();
```

Import `org.firstinspires.ftc.teamcode.core.MatchHandoff`. The shared field describes what to save. The `r` in each lambda is the robot for that run.

**Return the same object in both opmodes.** Put this method in your `RobotAuto<Chip>` and your `RobotTeleOp<Chip>`. You can put it in a shared base class for several routines.

```java
@Override
protected MatchHandoff<Chip> handoff() {
    return Chip.MATCH;
}
```

**Check the Driver Station at teleop INIT.** You'll see the source, the age of the sample and the values that were applied, or the reason HWW skipped it.

```text
Alliance: RED
Handoff: restored from RedFarAuto (4.2 s old)
Restored at INIT
  Pose: (x=-48.0, y=50.0, heading=90.0)
  Lift (in): 6.5
  Collected: 2
```

The saved readings disappear from the display at START. Use `display.show(...)` for live readings. In teleop, `restoredFromAuto()` tells you whether the handoff succeeded, starting in `onInitialize()`.

### What the settings do

- `pose()` reads `getPose()` and calls `setPose(...)` on the new robot. If the pose is restored, teleop skips `startPose()`. Otherwise it uses `startPose()` as usual, including when you only carry mechanism values.
- `position(name, control)` reads a relative `PositionControl` with `getPosition()` and restores it with `resetPosition(...)`. A new control stays idle. Set any targets or holds in `onInitialize()`, after the restore. Leave out controls that have an absolute sensor.
- `value(name, getter, setter)` reads from the auto robot and calls the setter once on the teleop robot. Each name must be unique. Use primitive values, strings, enum constants or HWW poses. For a hub position control you can write `.value("Arm (deg)", r -> r.arm.getPosition(), (r, angle) -> r.arm.resetPosition(angle))`. Keep getters quick and setters limited to restoring data. Setters run during INIT, when a motor or servo command could move the robot.
- `maxAgeSeconds(...)` sets the limit from the last sample to the next INIT. The default is 30 seconds. The drivers can take their time before pressing START once a handoff has been accepted.

### When it starts fresh

HWW samples after commands and controls each active auto loop. STOP can come before the routine finishes. HWW uses the last completed loop, even if the next loop was interrupted. Stopping during INIT, running no active loops or crashing the auto leaves no usable sample.

By default, only the **next user opmode to reach INIT** gets a chance to use it. An intervening test opmode, stopping and reinitializing teleop, choosing the wrong alliance, or using a different robot class or handoff all discard it. The sample stays in memory and disappears on an app restart. HWW leaves `PersistentStorage` alone.

If a getter throws or returns null, a non-finite reading or an unsupported object, that whole loop's sample is invalid. A later good loop can replace it. If the last sample is invalid, teleop starts fresh. If a setter fails, INIT stops and names the value so you don't start driving with a partial restore.

**If you moved the robot by hand**, the saved readings may be wrong. HWW can't detect that. Team code can set a known pose and re-zero any moved mechanisms during INIT. Reinitializing alone can't reset what a sensor or hub remembers.

### Keeping or discarding a snapshot

Suppose you sometimes run a sensor check between autonomous and teleop. You want that check to leave the snapshot available for teleop. You also want to discard short test runs.

Add `import static org.firstinspires.ftc.teamcode.core.HandoffPolicy.Decision.*;` to the robot file. Here the team chose five seconds as its cutoff and `SensorCheck` is its diagnostic opmode.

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

| Decision | What happens at this INIT |
| --- | --- |
| `DEFAULT` | Restore if the teleop matches. Otherwise discard. This is what happens without a policy. |
| `KEEP` | Start fresh. Offer the original snapshot again at the next user INIT. |
| `DISCARD` | Start fresh and forget the snapshot. |
| `RESTORE` | Apply the snapshot once if eligible. An incompatible opmode still discards it. |

Use `next.canRestore()` to check eligibility. Only a teleop with the same robot class, alliance and handoff object qualifies. `next.is(...)` includes subclasses. For an exact class check use `next.opModeClass()`.

The snapshot gives you `autoClass()`, `alliance()`, `ageSeconds()`, `autoRunSeconds()` and `interveningOpModes()` (zero at the first decision). `routineCompleted()` tells you whether the auto routine finished normally by the sampled loop. An interrupted or cancelled routine returns false. The run time counts from scheduling the routine through the sampled loop, even if the routine finished earlier.

Only valid snapshots within `maxAgeSeconds` reach the policy. **Keeping a snapshot never resets its age.** A new auto that publishes a handoff replaces the old one. Once a teleop restores a snapshot, it's gone.

HWW shows the decision and any `.because(...)` message at INIT and logs it. For an opmode outside HWW, the policy runs on the SDK event loop and the decision goes to the hub log only. Use only the supplied facts, return immediately and keep hardware and gamepads out of the policy.

## Encoder zeros

```java
lift.resetEncoder();      // zero for this opmode run only
lift.resetHubCount();     // zero on the hub itself: later opmodes read from here, until the hub loses power
```

At INIT, a motor's position is the hub's count: how far it has turned since the hub powered on, or since the last `resetHubCount()`. That gives two simple ways to keep a mechanism's position from autonomous into teleop:

- **Start the robot in a known position.** If the lift is fully down when the robot is switched on and nothing resets the count, every opmode reads the true height with no extra code.
- **Zero it once.** Zero the hub's count in the autonomous, when you know where the mechanism is, and don't reset it in teleop. The reset is on the motor, so keep the motor in the robot class as well as its control:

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

```java
@Override
protected void onInitialize() {
    robot.liftMotor.resetHubCount();   // autonomous only: the lift is fully down when it's set on the field
}
```

Two cautions:

- A reset in the robot's constructor runs in every opmode. `resetPosition(0)` there tells teleop that the lift is at 0, wherever autonomous left it.
- Reset a motor before its control has a target. A motor reset moves the reading but not the control's target, so a control that already has one drives off to the old target measured from the new zero. Once a control is running, use the control's own `resetPosition(...)`.

A control built with an [absolute sensor](controls.md#absolute-sensors) doesn't need any of this. It takes its position from the absolute sensor the first time it's read.

## Nothing is held at first

A new opmode's controls have no target, so they apply no power until you give them one. A lift that autonomous left raised isn't held when teleop starts. To hold it where it is:

```java
@Override
protected void onInitialize() {
    robot.lift.setTarget(robot.lift.getPosition());   // hold the lift wherever autonomous left it
}
```

## Static fields

```java
private static int runs;        // static: keeps its value from one run to the next, until the app restarts or reloads your code
private int cycles;             // not static: starts at 0 every run
```

A `static` field belongs to the class, not to the opmode run, so it keeps its value from one run to the next. Either avoid them for robot state, or set them at INIT.

## Saving values

`PersistentStorage` stores values by key on the Control Hub:

```java
PersistentStorage.saveDouble("liftHeight", 12.5);                    // kept across opmodes and app restarts
double liftHeight = PersistentStorage.getDouble("liftHeight", 0);    // 0 if it was never saved

PersistentStorage.saveBoolean("autoFinished", true);
boolean finished = PersistentStorage.getBoolean("autoFinished", false);

PersistentStorage.remove("liftHeight");
```

```java
Settings settings = new Settings();
PersistentStorage.saveObject("settings", settings);                           // any simple object, stored as JSON
Settings loaded = PersistentStorage.getObject("settings", Settings.class);    // null if it was never saved
```

- There are `save` and `get` methods for `Int`, `Double`, `Boolean`, `String`, `StringSet` and `Object`.
- A saved value can be read back straight away. It's written to the Control Hub's storage in the background.
- Read a value with the same type you saved it with. `getDouble` on a key that was saved with `saveInt` throws.
- Use it from a hook or later. It's set up when the opmode initializes, so a field initializer is too early.
- Keys are shared by every opmode, so choose names that say what they are.
- `remove(key)` deletes one value and `clear()` deletes them all.

## The robot's position

Without a restored pose or a `startPose()`, the starting pose depends on your localizer. With the Pinpoint settings in `Constants.java`, Pedro recalibrates the Pinpoint's IMU at INIT and doesn't ask it to reset its position.

Don't leave it to chance. Give an opmode a `startPose()`, or give the drivers a button that calls `robot.setPose(...)` or `robot.drive.resetHeading()` with the robot in a known place.
