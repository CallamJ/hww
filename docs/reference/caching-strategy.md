# Strategy for Caching

`org.firstinspires.ftc.teamcode.hardware.Caching.Strategy`

Controls when a [HardwareCache](hardware-cache.md) runs its supplier. These settings affect the wrapper's sample. A hub may still reuse its bulk read for the rest of the loop.

| Value | Sample timing |
| --- | --- |
| `UPDATE_WHEN_INVALIDATED` | Refresh immediately on invalidation. This is the default. |
| `VALID_UNTIL_INVALIDATED` | Refresh on the first read after invalidation, then reuse the result. |
| `INVALID_AFTER_FIRST_READ` | Invalidate after each read so the next read refreshes the sample. |
| `ALWAYS_UPDATE` | Refresh before every read. |

## Related pages

[Readings are taken once per loop](../hardware.md#readings-are-taken-once-per-loop) · [Class index](README.md) · [Method index](methods.md)
