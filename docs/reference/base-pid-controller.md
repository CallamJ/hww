# BasePIDController

`org.firstinspires.ftc.teamcode.hardware.controllers.BasePIDController`

Common PID implementation for [PID](pid.md) and [VelocityPID](velocity-pid.md). Time is in seconds. The first calculation after construction or reset skips integration and differentiation.

## Output from the most recent calculation

### result

`double result()`

Returns the sum of controller terms before the enclosing control applies scaling and output limits.

### pResult

`double pResult()`

Returns the proportional contribution.

### iResult

`double iResult()`

Returns the integral contribution.

### dResult

`double dResult()`

Returns the derivative contribution.

### sResult

`double sResult()`

Returns the position static term. This value is zero for `VelocityPID`.

### fResult

`double fResult()`

Returns the combined feedforward contribution.

### reset

`void reset()`

Clears the accumulated integral, previous sample and derivative filter.

## Subclass hooks

### Constructor

`protected BasePIDController(DoubleSupplier kP, DoubleSupplier kI, DoubleSupplier kD, Feedforward feedforward, double integralLimit, DataFilter derivativeFilter)`

Configures shared gain suppliers, feedforward, integral limit and derivative filter.

### step

`protected double step(double target, double measured, double error, double staticTerm, double deadband)`

Computes and stores one controller result using the supplied error, static term and deadband.

### nanoTime

`protected long nanoTime()`

Supplies monotonic time in nanoseconds for elapsed time calculations.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
