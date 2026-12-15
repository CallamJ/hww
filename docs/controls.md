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

## Manual power and holding

`PositionControl` and `HubPositionControl` support manual power. The following alternative `onTick()` body uses stick input above a 0.1 deadband, selects a 90° preset on A and holds the measured position on stick release.

```java
double power = -gamepad2.leftStickY;
if (Math.abs(power) > 0.1) {
    arm.setManualPower(power);
} else if (gamepad2.aPressed()) {
    arm.setTarget(90);
} else if (arm.isManual()) {
    arm.holdCurrentPosition();
}
```

- [setManualPower](reference/position-control.md#setmanualpower) clears the target. Manual output persists even at zero power. PID, feedforward, motion profiling and voltage compensation are bypassed. Power is limited to ±1 or the hub control's `maxPower`.
- Call [holdCurrentPosition](reference/position-control.md#holdcurrentposition) once on release. Repeated calls move the hold target with the mechanism. A preset ends manual mode.
- With `Travel.clamped` or `Travel.wrapped`, manual output toward a limit is blocked at that limit. Momentum can carry the mechanism past the limit. A hold then targets the nearest endpoint.
- In manual mode, `getTarget()` returns `NaN`. Disabling immediately clears manual power. Disabled controls ignore manual requests.

When commands also use the mechanism, [schedule manual power](commands.md#taking-over-a-position-control) to interrupt the running move.

## Limits and wrapping

```java
PositionControl turret = motor.positionControl()
        .unitsPerTick(Rev.throughBore().degreesPerTick())
        .controller(PID.builder().kP(0.01).build())
        .travel(Travel.wrapped(-270, 270))   // 350° resolves to −10° within these limits
        .tolerance(1)
        .build();
```

| [Travel](reference/travel.md) | Target selection |
| --- | --- |
| `free()` | Accept the requested position. This is the default. |
| `clamped(min, max)` | Clip to the endpoints of a linear range. |
| `continuous()` | Choose a nearby equivalent angle for unrestricted rotation. |
| `wrapped(min, max)` | Choose a reachable equivalent angle or the nearest limit by angular distance. |

The default period is 360°. Specify a full turn in other units, for example `Travel.continuous(2 * Math.PI)` for radians. For new targets, the two rotating rules retain their previous route unless an alternative is shorter by more than the [hysteresis margin](reference/travel.md#hysteresis). The default is 1/36 turn, or 10°. This prevents direction changes caused by sensor noise near a tie.

Limits constrain targets and outward manual power. A moving mechanism can overshoot. Choose limits with room to decelerate.

## Rules for every control

- Build one control per device. Building another control for a claimed device throws, even while the original control is disabled.
- Use the control for all output once it owns a device. Direct `motor.setPower(...)` writes conflict with control updates.
- Set motor direction on the motor. This reverses power and the encoder together.
- A target set in a hook or command applies later in that loop. This includes INIT.
- `disable()` cuts power while retaining an existing automatic target. `enable()` resumes control. Disabling drops manual power.

## Battery compensation

`referenceVoltage(volts)` on software controls multiplies the combined controller, feedforward and profile output by the reference voltage divided by the measured battery voltage. HWW then clips power to ±1. Manual power and output without a valid battery reading bypass scaling.

Before tuning, choose a fixed reference between 6 and 20 V. For existing gains, use the voltage at which they were tuned. A discharged battery still limits the maximum available output.

## Configuration guides

| Task | Guide |
| --- | --- |
| Convert ticks into inches, degrees or RPM | [Gearing and units](concepts/units.md) |
| Choose gains, filters or a custom algorithm | [Controllers](concepts/controllers.md) · [Live tuning](tools.md#live-tuning) |
| Limit speed and acceleration | [Motion profiles](concepts/motion-profiles.md) |
| Maintain a target speed | [Use velocity control](quickstarts/velocity-control.md) |
| Measure position at power-on | [Absolute sensors](concepts/absolute-sensors.md) |
| Drive a shared shaft | [Multiple motors](guides/multiple-motors.md) |
| Run a loop on the REV hub | [Hub controls](guides/hub-controls.md) |
