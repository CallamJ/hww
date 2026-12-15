# LowPassFilter

`org.firstinspires.ftc.teamcode.hardware.filters.LowPassFilter`

A first-order, time-based [DataFilter](data-filter.md). Longer time constants give more smoothing and introduce more delay.

## Construction and methods

### Constructor

`LowPassFilter(double timeConstantSeconds)`

Sets the time constant in seconds. Negative values and `NaN` throw `IllegalArgumentException`.

### compute

`double compute(double value)`

Returns the first input directly. Later steps move the output toward the input by `dt / (timeConstant + dt)`. Calls less than 0.1 ms apart retain the previous output.

### reset

`void reset()`

Makes the next input the new initial reading.

### nanoTime

`protected long nanoTime()`

Supplies monotonic time in nanoseconds.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
