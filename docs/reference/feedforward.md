# Feedforward

`org.firstinspires.ftc.teamcode.hardware.controllers.Feedforward`

Adds a power term to a controller. `Feedforward.NONE` contributes zero. Fixed coefficients and `DoubleSupplier` coefficients use the same equations.

## Methods

### calculate

`double calculate(double target, double measured)`

Returns the additional power for the current setpoint and measurement.

### plus

`Feedforward plus(Feedforward other)`

Returns a feedforward that adds the two outputs for the same inputs.

### constant

`static Feedforward constant(double kG)`

`static Feedforward constant(DoubleSupplier kG)`

Adds `kG` at every step, including inside the position deadband. Use for a vertical lift with a constant gravity load.

### arm

`static Feedforward arm(double kG)`

`static Feedforward arm(DoubleSupplier kG)`

Adds `kG × cos(measured angle)`. The measurement must be in degrees with zero at horizontal.

### velocity

`static Feedforward velocity(double kV, double kS)`

`static Feedforward velocity(DoubleSupplier kV, DoubleSupplier kS)`

Adds `kV × target + kS × sign(target)`. Both contributions are zero at a target of zero.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
