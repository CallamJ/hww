# Log for Display

`org.firstinspires.ftc.teamcode.core.Display.Log`

Writes messages to the Control Hub log under `HWW`. The Driver Station also shows the latest five non-debug messages with elapsed time since INIT. Format overloads use `Locale.US`.

## Methods

### debug

`void debug(String message)`

`void debug(String format, Object... args)`

Writes a debug line to the hub log only.

### info

`void info(String message)`

`void info(String format, Object... args)`

Writes an informational message to the hub log and the Driver Station.

### warn

`void warn(String message)`

`void warn(String format, Object... args)`

Writes a warning to the hub log and the Driver Station. The opmode continues.

### error

`void error(String message)`

`void error(String format, Object... args)`

Writes an error to the hub log and the Driver Station. Logging an error does not stop the opmode.

## Related pages

[Record events with log](../display.md#record-events-with-log) · [Class index](README.md) · [Method index](methods.md)
