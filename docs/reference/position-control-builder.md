# Builder for PositionControl

`dev.cjomaa.hww.hardware.PositionControl.Builder`

Configures the sensor, controller and limits for a [position control](position-control.md). Start with [a motor](smart-motor.md#positioncontrol), a [motor group](../guides/multiple-motors.md), or a continuous rotation servo with a position sensor.

## Configure a position control in inches

```java
PositionControl lift = hardware.motor("lift").positionControl()
        .unitsPerTick(GoBilda.yellowJacket(312).spool(1.5, DistanceUnit.INCH).inchesPerTick())
        .controller(PID.builder().kP(0.12).build())
        .travel(Travel.clamped(0, 30))
        .tolerance(0.25)
        .build();
```

This example assumes a 1.5 inch spool and a lift calibrated in inches. Replace the dimensions, limits and gain with values for your mechanism. The control starts idle. [Establish zero](../concepts/encoder-zeros.md) before setting a target. See the [position control quickstart](../quickstarts/position-control.md) for the complete opmode.

## Required settings

### controller

`Builder controller(PositionControlAlgorithm controller)`

Sets the algorithm that converts the setpoint and measured position to power. Use a separate instance for each control because algorithms can retain state between updates. See [Controllers](../concepts/controllers.md).

### tolerance

`Builder tolerance(double tolerance)`

Sets the maximum absolute error for arrival in mechanism units. [isBusy](position-control.md#isbusy) also waits for the motion profile to finish. Tolerance does not change the PID deadband or turn off holding power.

The position reading moves in steps of [getResolution](position-control.md#getresolution), so a target can be half a step from the nearest reading. `build()` rejects a tolerance below half a step. The check is skipped when the step is unknown.

Throws `IllegalArgumentException` for a negative value or `NaN`.

## Units and limits

### unitsPerTick

`Builder unitsPerTick(double unitsPerTick)`

Multiplies the position input by this scale. The default is 1. For a motor encoder, use [Gearing](../concepts/units.md) to convert ticks into inches, degrees or another mechanism unit. For an external supplier, specify mechanism units per supplied unit.

Throws `IllegalArgumentException` for zero or `NaN`.

### travel

`Builder travel(Travel travel)`

Selects how the control resolves targets. The default is `Travel.free()`. Use `clamped` for linear limits, `continuous` for unrestricted rotation, or `wrapped` for rotation with limits. [Limits and wrapping](../concepts/travel.md) explains equivalent angles and hysteresis.

## Motion profiles

### profile

`Builder profile(double maxVelocity, double maxAcceleration)`

Enables a trapezoidal motion profile. Velocity is in mechanism units per second and acceleration is in units per second squared. The limits apply to the planned setpoint. Without a profile the setpoint changes directly to the target.

Throws `IllegalArgumentException` unless both values are positive. See [Smooth motion](../concepts/motion-profiles.md).

### kV

`Builder kV(double kV)`

`Builder kV(DoubleSupplier kV)`

Adds power proportional to planned velocity. The gain is power per unit of speed. The default is zero. The supplier overload supports [live tuning](../tools.md#live-tuning). Requires [profile](#profile).

### kA

`Builder kA(double kA)`

`Builder kA(DoubleSupplier kA)`

Adds power proportional to planned acceleration. The gain is power per unit of acceleration. The default is zero. The supplier overload supports live tuning. Requires [profile](#profile).

## Absolute sensors

### absolute

`Builder absolute(AnalogEncoder encoder, double unitsPerDegree)`

`Builder absolute(AnalogEncoder encoder, double unitsPerDegree, double timeConstantSeconds)`

`Builder absolute(DoubleSupplier source, double unitsPerUnit)`

`Builder absolute(DoubleSupplier source, double unitsPerUnit, double timeConstantSeconds)`

Adds a second sensor. The first reading sets the position. Subsequent movement is measured by the main sensor. The two-argument overloads use the absolute reading for initial alignment only.

- For a wrapping analog encoder, specify mechanism units per encoder degree. Use [startNear](#startnear) to select the initial revolution.
- For a non-wrapping source such as a potentiometer, specify mechanism units per supplied unit.
- A finite time constant enables ongoing correction. Shorter times correct discrepancies faster and admit more sensor noise. Corrections can be smaller than an encoder tick, so [getResolution](position-control.md#getresolution) returns `NaN` and the half-step tolerance check is skipped.

Throws `IllegalArgumentException` for a zero or nonfinite scale, or if the time constant is not positive. Positive infinity selects initial alignment only. [resetPosition](position-control.md#resetposition) is unavailable with this setting. See [Absolute sensors](../concepts/absolute-sensors.md).

### startNear

`Builder startNear(double reference)`

Sets the reference for the first wrapping encoder reading, in mechanism units. The default is zero. The initial reading is the equivalent position nearest the reference. The true starting position must be within half an encoder turn of this value after gearing. Requires [absolute](#absolute).

## Voltage compensation

### referenceVoltage

`Builder referenceVoltage(double referenceVolts)`

Scales the combined controller and profile output by the reference voltage divided by the measured battery voltage, then limits power to ±1. Scaling is off by default. It is skipped during manual control and while the battery reading is unavailable.

Use the voltage at which the gains were tuned. Throws `IllegalArgumentException` outside 6–20 V or for `NaN`. See [Battery compensation](../concepts/readings.md#battery-compensation).

## Construction

### build

`PositionControl build()`

Claims the devices, switches motors to `RUN_WITHOUT_ENCODER` and registers the control for automatic updates with the owning `Hardware`. Returns an enabled control without a target. A tolerance below half of [getResolution](position-control.md#getresolution) causes `IllegalArgumentException`, and the message gives the smallest tolerance that works.

Throws `IllegalStateException` if any of these conditions apply.

- The controller or tolerance is missing.
- The controller is a [continuous](pid-builder.md#continuous) PID. Set the travel to `continuous` or `wrapped` instead.
- A device already has a control.
- `kV` or `kA` is set without a profile.
- `startNear` is set without an absolute sensor.
- Voltage compensation is enabled without a hardware source for the battery reading.
