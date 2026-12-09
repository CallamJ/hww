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
| The hub's own encoder counts | The hub loses power, or you call `resetHubCount()` |
| `static` fields in your classes | The Robot Controller app restarts, or new code is hot-reloaded |
| Values in `PersistentStorage` | You remove them. They survive restarts and power cycles |
| What a sensor keeps inside itself, such as a Pinpoint's position | That sensor loses power or is reset |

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

HWW doesn't save the robot's pose or carry it from autonomous into teleop. What the pose is when an opmode starts depends on your localizer. With the Pinpoint settings in `Constants.java`, Pedro recalibrates the Pinpoint's IMU at INIT and doesn't ask it to reset its position.

Don't leave it to chance. Give an opmode a `startPose()`, or give the drivers a button that calls `robot.setPose(...)` or `robot.drive.resetHeading()` with the robot in a known place.

If you build your own handoff with `PersistentStorage`, decide what should happen when:

- teleop is started without running autonomous first, as in practice
- the robot was moved by hand between the two
- the wrong alliance's teleop is chosen
- the Control Hub restarted, or another opmode ran in between
