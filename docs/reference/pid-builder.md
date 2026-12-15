# Builder for PID

`org.firstinspires.ftc.teamcode.hardware.controllers.PID.Builder`

Builds a [PID](pid.md) with the shared [kP, kI, kD, feedforward, integral limit and derivative filter settings](coefficient-builder-base.md).

## Methods

### kS

`Builder kS(double kS)`

`Builder kS(DoubleSupplier kS)`

Adds a static friction term in the direction of position error outside the deadband. Defaults to zero.

### deadband

`Builder deadband(double deadband)`

Suppresses proportional, integral, derivative and static terms when absolute error is at most this value. Feedforward still applies. Set arrival tolerance on the control separately.

### continuous

`Builder continuous()`

`Builder continuous(double period)`

Enables wrapped error for a positive period, default 360. Use for standalone heading control. For a position control, configure [Travel](travel.md) on the control.

### hysteresis

`Builder hysteresis(double margin)`

Sets the nonnegative margin required to switch directions near half a turn. Defaults to one thirty-sixth of the period.

### build

`PID build()`

Returns a new controller. A margin without `continuous()` throws `IllegalStateException`.

### self

`protected Builder self()`

Returns this builder for inherited configuration calls.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
