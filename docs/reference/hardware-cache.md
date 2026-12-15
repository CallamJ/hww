# HardwareCache

`org.firstinspires.ftc.teamcode.hardware.HardwareCache`

Stores one supplier result. Registered device caches participate in the opmode's loop refresh. Independent instances require their own invalidation.

## Construction and methods

### Constructor

`HardwareCache(Supplier<T> valueSupplier)`

Creates an initially invalid cache with the default [Caching.Strategy](caching-strategy.md).

### invalidateCache

`void invalidateCache()`

Refreshes immediately for `UPDATE_WHEN_INVALIDATED`. Otherwise marks the current sample invalid.

### updateCache

`void updateCache()`

Calls the supplier and stores the result as valid.

### read

`T read()`

Returns the sample, refreshing first when invalid or configured for every read. `INVALID_AFTER_FIRST_READ` invalidates it afterward.

### isCacheValid

`boolean isCacheValid()`

Returns whether a valid sample is stored.

### setStrategy

`void setStrategy(Strategy strategy)`

Changes the strategy and marks the cached sample invalid.

### getStrategy

`Strategy getStrategy()`

Returns the selected refresh strategy.

### updateAndGet

`T updateAndGet()`

Forces one refresh and returns the stored result.

## Related pages

[Readings are taken once per loop](../hardware.md#readings-are-taken-once-per-loop) · [Class index](README.md) · [Method index](methods.md)
