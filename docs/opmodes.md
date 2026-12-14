# Opmodes and the loop

An HWW opmode is a class with a few hooks. HWW runs the loop around them: it refreshes the sensor readings, steps your commands, runs the mechanism controls and updates the display.

## Which class to extend

| Extend | Use it for | It gives you |
| --- | --- | --- |
| `TeleOpCore` | A teleop | `hardware`, `display`, commands, and `gamepad1` / `gamepad2` |
| `OpModeCore` | Anything without gamepads, such as a simple autonomous | `hardware`, `display` and commands |
| `RobotTeleOp<YourRobot>` | A teleop for a [robot class](robot.md) | Everything in `TeleOpCore`, plus `robot` |
| `RobotAuto<YourRobot>` | An autonomous for a robot class | Everything in `OpModeCore`, plus `robot`, a start pose and a routine |

Register the class with the SDK's `@TeleOp(name = "...")` or `@Autonomous(name = "...")`, as usual. The SDK only runs opmode classes that are public and, if they sit inside another class, `static`.

## Hooks

```java
@Override protected void onInitialize() { }   // once, when INIT is pressed
@Override protected void onInitLoop() { }     // every loop between INIT and START
@Override protected void onRun() { }          // once, when START is pressed
@Override protected void beforeTick() { }     // every loop after START, before readings refresh
@Override protected void onTick() { }         // every loop after START, with fresh readings
```

Override the ones you need. None of them call `super`. Most code goes in `onInitialize()` and `onTick()`. `beforeTick()` is only for the rare thing that must happen before the loop's readings are taken, and in it the gamepads still hold the previous loop's values.

A simple autonomous needs nothing more than a command scheduled at START:

```java
@Autonomous(name = "Drive Forward")
public class SimpleAuto extends OpModeCore {
    private SmartMotor left, right;

    @Override
    protected void onInitialize() {
        left = hardware.motor("left");
        right = hardware.motor("right");
    }

    @Override
    protected void onRun() {
        schedule(sequence(
                instant(() -> { left.setPower(0.4); right.setPower(0.4); }),
                waitSeconds(1.5),
                instant(() -> { left.setPower(0); right.setPower(0); })));
    }
}
```

## Fields that need hardware or the robot

`hardware`, `display`, `robot` and the gamepads don't exist until INIT is pressed. An opmode's fields are filled in before that, when the opmode is created. So declare the field without a value, and give it one in `onInitialize()`:

```java
public class FieldsTeleOp extends TeleOpCore {
    private SmartMotor intake;                   // declared here, with no value yet

    @Override
    protected void onInitialize() {
        intake = hardware.motor("intake");       // given its value at INIT, now that hardware exists
    }

    @Override
    protected void onTick() {
        intake.setPower(gamepad1.rightTrigger);
    }
}
```

Writing it on one line, `private SmartMotor intake = hardware.motor("intake");`, stops the build with an error at that line. So does using one of them in an opmode's constructor.

Two places are fine:

- Inside a lambda, because a lambda runs later: `() -> gamepad1.leftStickY`.
- In a robot class. A robot is built at INIT, so its fields can use `hardware()` straight away.

## What runs when

**When INIT is pressed**

1. HWW creates `hardware` and `display`.
2. In a robot opmode, HWW builds the robot. It applies the start pose unless a teleop restores a pose through a [MatchHandoff](between-opmodes.md#passing-values-from-autonomous-to-teleop). Any other handoff values are also restored here.
3. `onInitialize()` runs.

**Every loop until START**

1. Readings refresh, and in a teleop so do the gamepads.
2. A `PedroRobot`'s position updates.
3. `onInitLoop()` runs.
4. Commands you've scheduled run.
5. Mechanism controls run.
6. The display updates.

Nothing moves during INIT unless your code tells it to, with a motor power, a servo position, a control's target or a scheduled command. Default commands and a robot's `update()` don't run yet.

**When START is pressed**

1. `onRun()` runs.
2. A `RobotAuto` builds its routine and schedules it.

A command that's still running from INIT carries on.

**Every loop after START**

1. `beforeTick()` runs.
2. Readings refresh, and in a teleop so do the gamepads. The display updates.
3. The robot updates: a `PedroRobot`'s position, then your robot's `update()`.
4. `onTick()` runs.
5. Commands run, including default commands.
6. Mechanism controls run.

Targets set by your code or by a command take effect in the same loop. An auto with a `MatchHandoff` samples its values after the controls run.

**When the opmode stops**, running commands are cancelled (their `end` code runs) and the hardware is closed. If STOP is pressed during INIT, `onRun()` never runs.

## Keep hooks short

A hook that waits stops the whole loop: no fresh readings, no commands, no controls.

```java
// Don't: the loop stops while this waits, so nothing else on the robot updates
lift.setTarget(28);
while (lift.isBusy()) { }
claw.setPosition(1);
```

```java
// Do: schedule it and return; the loop keeps running while it happens
schedule(sequence(
        lift.moveTo(28),
        instant(() -> claw.setPosition(1))));
```

If a hook is still running after 1 second (10 seconds for `onInitialize()`), a warning naming it appears on the Driver Station. A command that doesn't return gets the same warning, though it can't say which command. [Commands](commands.md) covers the ways to wait.

## Gamepads

In a teleop, `gamepad1` and `gamepad2` are `SmartGamepad`s:

```java
double forward = -gamepad1.leftStickY;      // sticks are -1 to 1; the SDK reads stick-up as negative
double power = gamepad1.rightTrigger;       // triggers are 0 to 1
boolean held = gamepad1.rightBumper;        // buttons are true while held

if (gamepad1.aPressed()) { }                // true for the one loop the button goes down
if (gamepad1.aReleased()) { }               // true for the one loop it comes back up
if (!gamepad1.leftStickAtRest()) { }        // the stick is off center

gamepad1.rumble(200);                       // milliseconds
```

- **Buttons** are fields: `a`, `b`, `x`, `y`, `cross`, `circle`, `square`, `triangle`, `leftBumper`, `rightBumper`, `dpadUp`, `dpadDown`, `dpadLeft`, `dpadRight`, `leftStickButton`, `rightStickButton`, `start`, `options`, `back`, `share`, `guide` and `touchpad`.
- **Presses and releases** are methods named after the button: `aPressed()`, `aReleased()`, `leftBumperPressed()`, `dpadUpReleased()` and so on. For `options` they're `optionPressed()` and `optionReleased()`, and `share` has only `sharePressed()`.
- **Sticks and triggers** are numbers: `leftStickX`, `leftStickY`, `rightStickX`, `rightStickY`, `leftTrigger` and `rightTrigger`. `leftStickAtRest()`, `rightStickAtRest()`, `leftTriggerAtRest()` and `rightTriggerAtRest()` say whether they're untouched.
- **Rumble and lights**: `rumble(milliseconds)`, `rumble(left, right, milliseconds)`, `rumbleBlips(count)`, `stopRumble()` and `setLedColor(red, green, blue, milliseconds)`.
- `getRaw()` is the SDK gamepad, for anything else.

They work in `onInitLoop()` too. A button that's already held when START is pressed doesn't count as a press.

**Each loop gets new gamepad objects.** Their values never change partway through a loop, which is what keeps presses reliable. It also means code that runs later, such as a command or a display line, must read `gamepad1` inside a lambda instead of from a saved object:

```java
SmartGamepad saved = gamepad1;
display.show("Frozen", () -> saved.rightTrigger);    // always the value from the loop it was saved in
display.show("Live", () -> gamepad1.rightTrigger);   // reads this loop's gamepad every time
```

An autonomous has no gamepads. Competition rules don't allow gamepad input during autonomous, so using `gamepad1` or `gamepad2` in a `RobotAuto` doesn't compile.

## Coming from plain SDK opmodes

| In an SDK opmode | In HWW |
| --- | --- |
| `telemetry.addData(...)` and `telemetry.update()` | `display.show(...)`, `display.put(...)` and `display.log`. See [Display](display.md) |
| `hardwareMap.get(DcMotor.class, "lift")` | `hardware.motor("lift")`. See [Hardware](hardware.md) |
| Remembering last loop's button state to spot a press | `gamepad1.aPressed()` |
| `waitForStart()` | Not needed. Code for START goes in `onRun()` |
| `while (opModeIsActive()) { ... }` | `onTick()` |
| `sleep(500)` | `waitSeconds(0.5)` in a [command](commands.md) |

`telemetry`, `hardwareMap` and, outside a teleop, the gamepads are deliberately unavailable. Using one doesn't compile, and the error names what to use instead, such as `UseDisplayInstead`. `waitForStart()` throws if it's called. A library that needs the SDK's hardware map can get it from `hardware.getHardwareMap()`.
