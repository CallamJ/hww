# Device

`dev.cjomaa.hww.hardware.Device`

Base class for HWW devices. The registry manages the caches of registered wrappers. A vendor wrapper can also operate on another device's cached input.

## Construction and methods

### Constructor

`protected Device(String name)`

Initializes the device with a configuration name or port description.

### getName

`String getName()`

Returns the configuration name or port description. The SDK product name is separate.

### setCachingStrategy

`void setCachingStrategy(Caching.Strategy strategy)`

Changes the strategy of the caches owned by this device. The default is [Caching.Strategy](caching-strategy.md) `UPDATE_WHEN_INVALIDATED`, or `VALID_UNTIL_INVALIDATED` for I2C devices.

### cache

`protected <T> HardwareCache<T> cache(Supplier<T> supplier)`

Creates a [HardwareCache](hardware-cache.md) from a supplier. Create dependent caches after their inputs so refreshes occur in the correct order.

### include

`protected void include(Device part)`

Includes a child device's existing caches in the parent's list. Register the child caches before including it.

## Related pages

[Hardware lookup and readings](../hardware.md) · [Class index](README.md) · [Method index](methods.md)
