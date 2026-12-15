# SmartAnalogInput

`org.firstinspires.ftc.teamcode.hardware.SmartAnalogInput`

Analog port with one raw voltage cache and an optional filter. Use `hardware.analog(name)` or `hub.analog(port)`.

## Methods

### getVoltage

`double getVoltage()`

Returns the sampled voltage after filtering.

### getRawVoltage

`double getRawVoltage()`

Returns the voltage before filtering.

### getMaxVoltage

`double getMaxVoltage()`

Returns the SDK maximum input voltage in volts.

### setFilter

`void setFilter(DataFilter filter)`

Installs a [DataFilter](data-filter.md) and invalidates the filtered sample. Pass `null` or `DataFilter.NONE` to disable filtering.

### getRaw

`AnalogInput getRaw()`

Returns the underlying SDK analog input.

## Related pages

[Sensors](../hardware.md#sensors) · [Class index](README.md) · [Method index](methods.md)
