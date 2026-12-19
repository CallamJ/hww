# Mechanism control

A control regulates position or speed in mechanism units. HWW updates controls after commands in every INIT and active loop. New controls start enabled with no target.

| Goal | Software loop | REV hub loop |
| --- | --- | --- |
| Hold a position | [PositionControl](reference/position-control.md) | [HubPositionControl](reference/hub-position-control.md) |
| Maintain speed | [VelocityControl](reference/velocity-control.md) | [HubVelocityControl](reference/hub-velocity-control.md) |

## Position control

The [position control quickstart](quickstarts/position-control.md) includes a complete teleop with two presets and live feedback.

Declare `private PositionControl arm;` in the opmode. Configure the control once in `onInitialize()`.

```java
arm = hardware.motor("arm").positionControl()
        .unitsPerTick(GoBilda.yellowJacket(312).stage(20, 60).degreesPerTick())
        .controller(PID.builder().kP(0.02).kD(0.001).build())
        .tolerance(2)
        .build();
```

- [unitsPerTick](concepts/units.md) converts encoder ticks to mechanism units. The default scale is 1.
- [controller](concepts/controllers.md) is required. It calculates power from the setpoint and measured position.
- [tolerance](reference/position-control-builder.md#tolerance) is required. It sets the maximum position error for arrival.

A relative control initially uses the motor's zero. Calibrate it at a known position before moving. In this example the arm starts at zero degrees.

```java
arm.resetPosition(0);
```

[resetPosition](reference/position-control.md#resetposition) changes this control's offset for one run. A motor reset changes the measurement while preserving the control's numeric target. Use the control's calibration method for a running mechanism. See [Home a mechanism with a limit switch](guides/homing.md) and [Encoder zeros](concepts/encoder-zeros.md).

In `onTick()`, select a preset and report the measured angle.

```java
if (gamepad2.aPressed()) arm.setTarget(90);
if (gamepad2.bPressed()) arm.setTarget(45);
display.put("Arm", arm.getPosition(), "deg");
```

[setTarget](reference/position-control.md#settarget) returns immediately. The control holds the target after arrival. [isBusy](reference/position-control.md#isbusy) is true during a profile or while an enabled target is outside tolerance. It is false when idle, disabled or manual.

For a [command sequence](guides/compose-commands.md), use [moveTo](reference/position-control.md#moveto) to set the target and wait for completion. Disabling completes a move. Cancellation leaves the target active.

## Rules for every control

- Build one control per device. Building another control for a claimed device throws, even while the original control is disabled.
- Use the control for all output once it owns a device. Direct `motor.setPower(...)` writes conflict with control updates.
- Set motor direction on the motor. This reverses power and the encoder together.
- A target set in a hook or command applies later in that loop. This includes INIT.
- `disable()` cuts power while retaining an existing automatic target. `enable()` resumes control. Disabling drops manual power.

## Adjust the control

- [Switch between manual power and holding](guides/manual-power.md)
- [Set position limits and angle wrapping](concepts/travel.md)
- [Compensate for battery voltage](concepts/readings.md#battery-compensation)

<details markdown="1">
<summary>More configuration guides</summary>

| Task | Guide |
| --- | --- |
| Convert ticks into inches, degrees or RPM | [Gearing and units](concepts/units.md) |
| Find how precisely a control can measure | [Resolution](concepts/units.md#resolution) |
| Choose gains, filters or a custom algorithm | [Controllers](concepts/controllers.md) · [Live tuning](tools.md#live-tuning) |
| Limit speed and acceleration | [Motion profiles](concepts/motion-profiles.md) |
| Maintain a target speed | [Use velocity control](quickstarts/velocity-control.md) |
| Measure position at power-on | [Absolute sensors](concepts/absolute-sensors.md) |
| Drive a shared shaft | [Multiple motors](guides/multiple-motors.md) |
| Run a loop on the REV hub | [Hub controls](guides/hub-controls.md) |

</details>
