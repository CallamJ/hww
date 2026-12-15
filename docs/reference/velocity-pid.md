# VelocityPID

`org.firstinspires.ftc.teamcode.hardware.controllers.VelocityPID`

Speed controller implementing [VelocityControlAlgorithm](velocity-control-algorithm.md). The individual terms are available through [BasePIDController](base-pid-controller.md). The velocity and static gains contribute to `fResult()`.

## Construction and methods

### builder

`static Builder builder()`

Creates a [VelocityPID.Builder](velocity-pid-builder.md) with zero gains.

### calculate

`double calculate(double targetVelocity, double measuredVelocity)`

Computes output from the target and measured velocity and stores the measured velocity for `getCurrentVelocity()`.

### calculateFromPosition

`double calculateFromPosition(double targetVelocity, double position)`

Estimates velocity from consecutive positions divided by elapsed seconds. The first sample after construction or reset uses zero velocity.

### getCurrentVelocity

`double getCurrentVelocity()`

Returns the most recent supplied or estimated speed.

### reset

`void reset()`

Clears PID and position history and sets the reported velocity to zero.

### Constructor

`protected VelocityPID(DoubleSupplier kP, DoubleSupplier kI, DoubleSupplier kD, Feedforward feedforward, double integralLimit, DataFilter derivativeFilter)`

Protected constructor for subclasses. Use `builder()` for a configured instance.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
