# RollingPercentileWindow

`org.firstinspires.ftc.teamcode.utilities.RollingPercentileWindow`

Tracks percentiles over recent samples. Percentiles use a 0–100 scale and interpolate between adjacent sorted samples.

## Construction and methods

### Constructor

`RollingPercentileWindow(int maxSize)`

`RollingPercentileWindow(int maxSize, double trackedPercentile)`

Creates a window with a positive capacity and an optional tracked percentile. The default is 50, the median.

### add

`void add(double value)`

Inserts a sample and evicts the oldest when full.

### size

`int size()`

Returns the number of retained samples.

### getMaxSize

`int getMaxSize()`

Returns the capacity.

### getTrackedPercentile

`double getTrackedPercentile()`

Returns the percentile used by `compute`.

### setTrackedPercentile

`void setTrackedPercentile(double trackedPercentile)`

Changes the percentile used by subsequent calls to `compute`.

### setMaxSize

`void setMaxSize(int newMaxSize)`

Changes the positive capacity and discards excess samples starting with the oldest.

### compute

`double compute(double newValue)`

Adds one value and returns the tracked percentile.

### getPercentile

`double getPercentile(double percentile)`

Returns the requested percentile, or zero with no samples. Values outside 0–100 select the nearest endpoint.

### getPercentiles

`double[] getPercentiles(double... percentiles)`

Returns results in request order from one sorted snapshot. An empty window yields zeros.

### getMax

`double getMax()`

Returns the largest retained value, or zero for an empty window.

## Related pages

[Controllers and filters](../concepts/controllers.md) · [Class index](README.md) · [Method index](methods.md)
