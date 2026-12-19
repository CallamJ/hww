# Builder for HubPositionControl

`dev.cjomaa.hww.hardware.HubPositionControl.Builder`

Configures a [HubPositionControl](hub-position-control.md) on a single motor. Gains use the hub's native units. Omitted gains retain the SDK motor type defaults. A supplier supports live tuning. HWW sends changed gains to the hub during updates.

## Mechanism settings

### tolerance

`Builder tolerance(double tolerance)`

Required. Sets the maximum absolute position error for arrival in mechanism units. HWW also converts the tolerance to ticks for the hub. Negative values and `NaN` throw `IllegalArgumentException`.

The position reading moves one encoder tick at a time, so a target can be half a tick from the nearest reading. `build()` rejects a tolerance below half of [getResolution](hub-position-control.md#getresolution).

### unitsPerTick

`Builder unitsPerTick(double unitsPerTick)`

Scales encoder ticks to position. Defaults to 1. Requires a finite nonzero value.

### maxPower

`Builder maxPower(double maxPower)`

Sets the position and manual power limit, greater than zero and at most 1. Defaults to 1.

## Hub coefficients

### positionKP

`Builder positionKP(double kP)`

`Builder positionKP(DoubleSupplier kP)`

Sets the position loop's proportional gain.

### velocityKP

`Builder velocityKP(double kP)`

`Builder velocityKP(DoubleSupplier kP)`

Sets the inner velocity loop's proportional gain.

### velocityKI

`Builder velocityKI(double kI)`

`Builder velocityKI(DoubleSupplier kI)`

Sets the inner velocity loop's integral gain.

### velocityKD

`Builder velocityKD(double kD)`

`Builder velocityKD(DoubleSupplier kD)`

Sets the inner velocity loop's derivative gain.

### velocityKF

`Builder velocityKF(double kF)`

`Builder velocityKF(DoubleSupplier kF)`

Sets the inner velocity loop's feedforward gain.

## Construction

### build

`HubPositionControl build()`

Claims the motor and registers the control for updates. Throws `IllegalStateException` if tolerance is missing or the motor already has a control. Throws `IllegalArgumentException` if the tolerance is below half of [getResolution](hub-position-control.md#getresolution). The message gives the smallest tolerance that works.

## Related pages

[Use the REV hub control loops](../guides/hub-controls.md) · [Class index](README.md) · [Method index](methods.md)
