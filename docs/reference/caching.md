# Caching

`org.firstinspires.ftc.teamcode.hardware.Caching`

Cache operations implemented by [HardwareCache](hardware-cache.md). Use `device.setCachingStrategy(...)` for normal device configuration.

## Methods

### invalidateCache

`void invalidateCache()`

Marks the sample invalid or refreshes it immediately according to the selected strategy.

### updateCache

`void updateCache()`

Refreshes the sample from its source.

### setStrategy

`void setStrategy(Strategy strategy)`

Selects the refresh policy for the cache.

### getStrategy

`Strategy getStrategy()`

Returns the current [Caching.Strategy](caching-strategy.md).

## Related pages

[Readings are taken once per loop](../hardware.md#readings-are-taken-once-per-loop) · [Class index](README.md) · [Method index](methods.md)
