# Builder for VelocityControl

`org.firstinspires.ftc.teamcode.hardware.VelocityControl.Builder`

Configures a [VelocityControl](velocity-control.md). Each mechanism requires its own controller instance.

## Required settings

### controller

`Builder controller(VelocityControlAlgorithm controller)`

Sets the algorithm that computes power from the setpoint and measured speed. [VelocityPID](velocity-pid.md) implements this interface.

### tolerance

`Builder tolerance(double tolerance)`

Sets the maximum absolute speed error for arrival. A negative value or `NaN` throws `IllegalArgumentException`.

## Units and output

### unitsPerTick

`Builder unitsPerTick(double unitsPerTick)`

Multiplies the speed input by this factor. Defaults to 1. Use `Gearing.rpmPerTick()` to convert ticks per second to RPM. Zero and `NaN` are invalid.

### maxAcceleration

`Builder maxAcceleration(double maxAcceleration)`

Limits setpoint change in speed units per second. The same limit applies during deceleration. A reversal passes through zero. Omit this setting for an immediate step. Requires a positive value.

### referenceVoltage

`Builder referenceVoltage(double referenceVolts)`

Scales the controller output by reference voltage divided by battery voltage before limiting it to ±1. Scaling is off by default and skipped when voltage is unavailable. Valid settings are 6–20 V.

### build

`VelocityControl build()`

Claims the devices and registers the control for loop updates. Missing controller or tolerance, or a device already under control, causes `IllegalStateException`.

## Related pages

[Velocity control quickstart](../quickstarts/velocity-control.md) · [Class index](README.md) · [Method index](methods.md)
