# Builder for VelocityPID

`org.firstinspires.ftc.teamcode.hardware.controllers.VelocityPID.Builder`

Builds a [VelocityPID](velocity-pid.md) with the shared [kP, kI, kD, feedforward, integral limit and derivative filter settings](coefficient-builder-base.md).

## Methods

### kV

`Builder kV(double kV)`

`Builder kV(DoubleSupplier kV)`

Adds power proportional to target speed. Defaults to zero.

### kS

`Builder kS(double kS)`

`Builder kS(DoubleSupplier kS)`

Adds signed static power in the direction of the requested speed. At zero target this term is zero.

### build

`VelocityPID build()`

Combines the velocity and static terms with additional feedforward and returns a new controller.

### self

`protected Builder self()`

Returns this builder for inherited configuration calls.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
