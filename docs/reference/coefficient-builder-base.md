# CoefficientBuilderBase

`org.firstinspires.ftc.teamcode.hardware.controllers.CoefficientBuilderBase`

Shared settings inherited by [PID.Builder](pid-builder.md) and [VelocityPID.Builder](velocity-pid-builder.md). `T` is the concrete builder type. Gains default to zero. Supplier overloads read the current tuning value during calculation.

## Methods

### kP

`T kP(double kP)`

`T kP(DoubleSupplier kP)`

Sets power per unit of error.

### kI

`T kI(double kI)`

`T kI(DoubleSupplier kI)`

Sets the contribution per unit of error integrated over seconds.

### kD

`T kD(double kD)`

`T kD(DoubleSupplier kD)`

Sets the gain on the change in error per second.

### integralLimit

`T integralLimit(double integralLimit)`

Limits the absolute integral contribution in output units. The default is 1.

### feedforward

`T feedforward(Feedforward feedforward)`

Adds a [Feedforward](feedforward.md) term. Multiple calls add their outputs.

### derivativeFilter

`T derivativeFilter(DataFilter derivativeFilter)`

Filters the error derivative. Use a separate [DataFilter](data-filter.md) for each controller. Resetting the controller resets its filter.

### self

`protected T self()`

Subclasses return their own builder instance to preserve the concrete type during chaining.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
