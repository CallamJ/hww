# Builder for HubVelocityControl

`dev.cjomaa.hww.hardware.HubVelocityControl.Builder`

Configures a [HubVelocityControl](hub-velocity-control.md) on a single motor. Gains use the hub's native units. Omitted gains retain the SDK motor type defaults. A supplier supports live tuning. HWW sends changed gains to the hub during updates.

## Mechanism settings

### tolerance

`Builder tolerance(double tolerance)`

Required. Sets the maximum absolute speed error for arrival in mechanism units. Negative values and `NaN` throw `IllegalArgumentException`.

The speed reading moves in steps of [getResolution](hub-velocity-control.md#getresolution), so a target can be half a step from the nearest reading. `build()` rejects a tolerance below half a step. With a tolerance of one step or more, both readings next to the target count as reached.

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

Claims the motor and registers the control for updates. Throws `IllegalStateException` if tolerance is missing or the motor already has a control. Throws `IllegalArgumentException` if the tolerance is below half of [getResolution](hub-velocity-control.md#getresolution). The message gives the smallest tolerance that works.

## Related pages

[Use the REV hub control loops](../guides/hub-controls.md) · [Class index](README.md) · [Method index](methods.md)
