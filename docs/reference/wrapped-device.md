# WrappedDevice

`org.firstinspires.ftc.teamcode.hardware.WrappedDevice`

Interface for a wrapper that exposes an underlying SDK object. Some derived readings such as [SmartEncoder](smart-encoder.md) have no separate SDK device.

## Methods

### getRaw

`T getRaw()`

Returns the underlying SDK device. Reads through it bypass HWW's wrapper cache.

## Related pages

[Anything else](../hardware.md#anything-else) · [Class index](README.md) · [Method index](methods.md)
