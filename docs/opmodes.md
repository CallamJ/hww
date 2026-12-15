# Opmode lifecycle

HWW manages initialization, loop order and cleanup. Override the hooks for the phases that need robot code. Each hook returns control to HWW so commands, mechanisms and telemetry can update.

For a complete opmode, see [Write your first teleop](getting-started.md) or [Follow an autonomous path](quickstarts/autonomous.md).

## Which class to extend

| Base class | Use | Available fields |
| --- | --- | --- |
| [OpModeCore](reference/op-mode-core.md) | A standalone opmode without gamepads | `hardware`, `display` |
| [TeleOpCore](reference/tele-op-core.md) | A standalone teleop | Also `gamepad1` and `gamepad2` |
| [RobotAuto<R>](reference/robot-auto.md) | Autonomous with a shared robot | `hardware`, `display`, `robot` |
| [RobotTeleOp<R>](reference/robot-tele-op.md) | Teleop with a shared robot | All five fields |

Register a public concrete class with the SDK's `@TeleOp` or `@Autonomous` annotation. A nested opmode class must also be `static`.

## Hooks

```java
@Override protected void onInitialize() { }   // once, when INIT is pressed
@Override protected void onInitLoop() { }     // every loop between INIT and START
@Override protected void onRun() { }          // once, when START is pressed
@Override protected void beforeTick() { }     // every loop after START, before readings refresh
@Override protected void onTick() { }         // every loop after START, with fresh readings
```

No hook requires `super`. Use `onInitialize()` for configuration and `onTick()` for active input handling. In `beforeTick()`, gamepads and cached sensors still contain the previous loop's values.

A standalone autonomous can schedule a command in `onRun()`. This example assumes the two motors are configured to drive forward with positive power and uses the [command factories](reference/commands.md).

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

The SDK creates the opmode before HWW initializes `hardware`, `display`, `robot` or the teleop gamepads. These fields are null during opmode construction. Declare device fields in the class and assign them in `onInitialize()`.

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

A field initializer such as `private SmartMotor intake = hardware.motor("intake");` fails the build. Direct access from an opmode constructor or initializer block also fails.

- `() -> gamepad1.leftStickY` reads the field when the lambda runs. Use it in callbacks that run after initialization.
- `robot::getPose` evaluates `robot` immediately. Create that method reference in `onInitialize()` or later.
- A [robot class](robot.md) is constructed after hardware setup. Its field initializers can use `hardware()`.

## What runs when

### INIT

1. HWW initializes the hardware registry, persistent storage and display.
2. Robot opmodes select the alliance and construct the robot. HWW applies the start pose and any accepted [handoff](between-opmodes.md). A restored pose takes precedence over a teleop start pose.
3. HWW calls `onInitialize()`.

### Init loop

1. HWW refreshes cached readings and teleop gamepads.
2. A Pedro robot updates its follower.
3. `onInitLoop()` runs.
4. The scheduler updates explicitly scheduled commands.
5. Hardware updates mechanism controls.
6. The display updates.

Commands, servo writes and control targets **can move hardware during INIT**. Default commands and `Robot.update()` begin after START.

### START

HWW calls `onRun()`. A `RobotAuto` then builds and schedules `routine()`. Commands still running from INIT continue.

### Active loop

1. `beforeTick()` runs.
2. HWW refreshes teleop gamepads and cached readings, then updates telemetry.
3. A Pedro robot updates its follower. The robot then runs `update()`.
4. `onTick()` runs.
5. The scheduler updates commands, including defaults.
6. Hardware updates mechanism controls. A target set earlier in the loop takes effect here.
7. An autonomous with a handoff samples the selected values.

### STOP

HWW cancels commands, calls `end(true)` on those that started and closes hardware. STOP during INIT skips `onRun()` and the autonomous routine.

### When does update run?

| Method | During INIT | After START |
| --- | --- | --- |
| `follower.update()` on a [PedroRobot](reference/pedro-robot.md) | Before `onInitLoop()` | Before `Robot.update()` |
| [Robot.update()](reference/robot.md#update) | Never | Before `onTick()` |
| [Command.update()](reference/command.md#update) | After `onInitLoop()` for explicitly scheduled commands | After `onTick()` for scheduled and default commands |
| [PositionControl.update()](reference/position-control.md#update) | After commands | After commands |

HWW calls each registered update automatically. A second call in a hook executes an extra step using the same loop's sensor readings.

## Keep hooks short

A blocking wait prevents the next sensor refresh and control update. A loop such as `while (lift.isBusy()) { }` can therefore wait indefinitely. Schedule the dependent actions and return from the hook.

```java
// The scheduler advances the sequence once per loop.
schedule(sequence(
        lift.moveTo(28),
        instant(() -> claw.setPosition(1))));
```

The Driver Station reports a warning after one second in a hook or scheduler update. The threshold for `onInitialize()` is ten seconds. A hook warning names the hook. A scheduler warning identifies a command stall without naming the command.

## Gamepads

Teleop input is available during INIT and active loops. See [Read gamepad input](guides/gamepads.md) for held buttons, presses and callbacks, and [SmartGamepad](reference/smart-gamepad.md) for the full list.

## Coming from plain SDK opmodes

| SDK operation | HWW equivalent |
| --- | --- |
| `telemetry.addData(...)` and `telemetry.update()` | [Display](display.md) sends registered values automatically |
| `hardwareMap.get(DcMotor.class, "lift")` | [hardware.motor("lift")](reference/hardware.md#motor) |
| Store and compare button state | `gamepad1.aPressed()` |
| `waitForStart()` | Put START code in `onRun()` |
| `while (opModeIsActive())` | Put loop code in `onTick()` |
| `sleep(500)` | [waitSeconds(0.5)](reference/commands.md#waitseconds) in a command sequence |

HWW hides SDK telemetry, the hardware map and gamepads outside teleop. Compile errors name the replacement, such as `UseDisplayInstead`. Calling `waitForStart()` throws `IllegalStateException`. Libraries can access the SDK map through `hardware.getHardwareMap()`.
