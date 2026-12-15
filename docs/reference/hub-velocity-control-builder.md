# Builder for HubVelocityControl

`org.firstinspires.ftc.teamcode.hardware.HubVelocityControl.Builder`

Configures a [HubVelocityControl](hub-velocity-control.md) on a single motor. Gains use the hub's native units. Omitted gains retain the SDK motor type defaults. A supplier supports live tuning. HWW sends changed gains to the hub during updates.

## Mechanism settings

### tolerance

`Builder tolerance(double tolerance)`

Required. Sets the maximum absolute speed error for arrival in mechanism units. Negative values and `NaN` throw `IllegalArgumentException`.

### unitsPerTick

`Builder unitsPerTick(double unitsPerTick)`

Scales ticks per second to speed units. Defaults to 1. Requires a finite nonzero value.

## Hub coefficients

### kP

`Builder kP(double kP)`

`Builder kP(DoubleSupplier kP)`

Sets the velocity loop's proportional gain.

### kI

`Builder kI(double kI)`

`Builder kI(DoubleSupplier kI)`

Sets the velocity loop's integral gain.

### kD

`Builder kD(double kD)`

`Builder kD(DoubleSupplier kD)`

Sets the velocity loop's derivative gain.

### kF

`Builder kF(double kF)`

`Builder kF(DoubleSupplier kF)`

Sets the velocity loop's feedforward gain.

## Construction

### build

`HubVelocityControl build()`

Claims the motor and registers the control for updates. Throws `IllegalStateException` if tolerance is missing or the motor already has a control.

## Related pages

[Use the REV hub control loops](../guides/hub-controls.md) · [Class index](README.md) · [Method index](methods.md)
