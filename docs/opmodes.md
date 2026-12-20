# Opmode lifecycle

Configure hardware in `onInitialize()`. Read gamepads and update targets in `onTick()`. HWW runs the loop and updates the controls for you.

## Hooks

```java
@Override protected void onInitialize() { }   // once, when INIT is pressed
@Override protected void onInitLoop() { }     // every loop between INIT and START
@Override protected void onRun() { }          // once, when START is pressed
@Override protected void beforeTick() { }     // every loop after START, before readings refresh
@Override protected void onTick() { }         // every loop after START, with fresh readings
```

No hook requires `super`. Use `onInitialize()` for configuration and `onTick()` for active input handling. In `beforeTick()`, gamepads and cached sensors still contain the previous loop's values.

> **Hardware can move during INIT.** Servo writes, targets and explicitly scheduled commands take effect before START. Default commands and `Robot.update()` begin after START.

[Exact loop order](concepts/loop-order.md) · [Read gamepad input](guides/gamepads.md) · [Complete teleop](getting-started.md)

## Which class to extend

| Base class | Use | Available fields |
| --- | --- | --- |
| [OpModeCore](reference/op-mode-core.md) | A standalone opmode without gamepads | `hardware`, `display` |
| [TeleOpCore](reference/tele-op-core.md) | A standalone teleop | Also `gamepad1` and `gamepad2` |
| [RobotAuto<R>](reference/robot-auto.md) | Autonomous with a shared robot | `hardware`, `display`, `robot` |
| [RobotTeleOp<R>](reference/robot-tele-op.md) | Teleop with a shared robot | All five fields |

Register a public concrete class with the SDK's `@TeleOp` or `@Autonomous` annotation. A nested opmode class must also be `static`.

## Fields that need hardware or the robot

The SDK creates the opmode before HWW initializes `hardware`, `display`, `robot` or the teleop gamepads. These fields are null during opmode construction. Declare device fields in the class and assign them in `onInitialize()`.

```java
private SmartMotor intake;

@Override
protected void onInitialize() {
    intake = hardware.motor("intake");
}
```

Direct access to these fields from an opmode field initializer, constructor or initializer block fails the build.

<details markdown="1">
<summary>Lambdas and method references</summary>

- `() -> gamepad1.leftStickY` reads the field when the lambda runs. Use it in callbacks that run after initialization.
- `robot::getPose` evaluates `robot` immediately. Create that method reference in `onInitialize()` or later.
- A method reference used as an [action](commands.md#code-as-a-command) discards its return value. If `score` is a `Supplier<Command>`, use `schedule(score.get())`. The build rejects `schedule(score::get)` because the command would never run.
- A [robot class](robot.md) is constructed after hardware setup. Its field initializers can use `hardware()`.

</details>

## Keep hooks short

A blocking wait prevents the next sensor refresh and control update. A loop such as `while (lift.isBusy()) { }` can therefore wait indefinitely. Schedule the dependent actions and return from the hook.

```java
// The scheduler advances the sequence once per loop.
schedule(sequence(
        lift.moveTo(28),
        run(() -> claw.setPosition(1))));
```

The Driver Station reports a warning after one second in a hook or scheduler update. The threshold for `onInitialize()` is ten seconds. A hook warning names the hook. A scheduler warning identifies a command stall without naming the command.

<details markdown="1">
<summary>Moving from SDK opmodes</summary>

| SDK operation | HWW equivalent |
| --- | --- |
| `telemetry.addData(...)` and `telemetry.update()` | [Display](display.md) sends registered values automatically |
| `hardwareMap.get(DcMotor.class, "lift")` | [hardware.motor("lift")](reference/hardware.md#motor) |
| Store and compare button state | `gamepad1.aPressed()` |
| `waitForStart()` | Put START code in `onRun()` |
| `while (opModeIsActive())` | Put loop code in `onTick()` |
| `sleep(500)` | [waitSeconds(0.5)](reference/commands.md#waitseconds) in a command sequence |

HWW hides SDK telemetry, the hardware map and gamepads outside teleop. Compile errors name the replacement, such as `UseDisplayInstead`. Calling `waitForStart()` throws `IllegalStateException`. Libraries can access the SDK map through `hardware.getHardwareMap()`.

</details>
