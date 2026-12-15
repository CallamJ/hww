# SlewRateLimiter

`org.firstinspires.ftc.teamcode.hardware.filters.SlewRateLimiter`

Limits how quickly a signal changes. [VelocityControl.Builder](velocity-control-builder.md) uses this behavior for speed ramps.

## Construction and methods

### Constructor

`SlewRateLimiter(double ratePerSecond)`

`SlewRateLimiter(double speedUpPerSecond, double slowDownPerSecond)`

Sets a common rate or separate rates for increasing and decreasing magnitude. Rates must be positive and use output units per second. Initial output is zero.

### compute

`double compute(double target)`

Moves toward the target by at most the applicable rate times elapsed seconds. The first call establishes the clock. Reversals stop at zero for one sample.

### getOutput

`double getOutput()`

Returns the most recent limited value.

### reset

`void reset()`

`void reset(double value)`

Sets the output to zero or the specified value and clears the time history.

### nanoTime

`protected long nanoTime()`

Supplies monotonic time in nanoseconds.

## Related pages

[Motion profiles](../concepts/motion-profiles.md) · [Class index](README.md) · [Method index](methods.md)
