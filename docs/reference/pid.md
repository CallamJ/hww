# PID

`dev.cjomaa.hww.hardware.controllers.PID`

Position controller implementing [PositionControlAlgorithm](position-control-algorithm.md). Inspect the most recent output and individual terms with the inherited [BasePIDController](base-pid-controller.md) methods.

## Construction and methods

### builder

`static Builder builder()`

Creates a [PID.Builder](pid-builder.md) with zero gains and linear error.

### calculate

`double calculate(double target, double measured)`

Computes power from target minus measurement, with optional continuous error. Inside the deadband only feedforward contributes. Output limiting belongs to the control.

### isContinuous

`boolean isContinuous()`

Returns whether the controller wraps its error, set with [continuous](pid-builder.md#continuous).

### reset

`void reset()`

Clears PID history, the derivative filter and the previous wrap direction.

### Constructor

`protected PID(DoubleSupplier kP, DoubleSupplier kI, DoubleSupplier kD, DoubleSupplier kS, Feedforward feedforward, double integralLimit, DataFilter derivativeFilter, double deadband, double period, double wrapHysteresis)`

Protected constructor for subclasses. Use `builder()` for a configured instance.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
