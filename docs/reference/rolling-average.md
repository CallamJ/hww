# RollingAverage

`org.firstinspires.ftc.teamcode.hardware.filters.RollingAverage`

A [DataFilter](data-filter.md) that weights each retained sample equally. The time span depends on the sampling rate.

## Construction and methods

### Constructor

`RollingAverage(int maxSize)`

Creates a window for the specified number of samples. Use a positive capacity.

### add

`void add(double value)`

Inserts a value and drops the oldest sample if the window was full.

### getAverage

`double getAverage()`

Returns the mean of available samples, or zero for an empty window.

### compute

`double compute(double newValue)`

Adds one sample and returns the updated mean.

### size

`int size()`

Returns the number of retained samples.

### setMaxSize

`void setMaxSize(int newMaxSize)`

Changes the capacity and discards the oldest excess samples. Requires a positive size.

### getMaxSize

`int getMaxSize()`

Returns the capacity.

### reset

`void reset()`

Removes all samples.

### toString

`String toString()`

Lists the retained samples.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
