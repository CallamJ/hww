# Cached readings

Repeated reads of a cached value normally return the same sample throughout a loop. Some device calls require a separate hub request.

## Bulk and individual requests

By default, HWW refreshes cached readings at the start of each loop, except for I2C devices. Motor positions, velocities, analog inputs and digital channels are available in the hub's bulk reading.

[SmartMotor.getCurrent](../reference/smart-motor.md#getcurrent) sends a separate hub request on every call. For a threshold check, [isOverCurrent](../reference/smart-motor.md#isovercurrent) uses the bulk reading and requires no additional request.

Bulk readings don't include I2C devices, so reading them takes a separate hub request. They default to `VALID_UNTIL_INVALIDATED`, which reads them only on first access each loop. If you want to read them at the start of each loop, use `UPDATE_WHEN_INVALIDATED`.

```java
SmartColorSensor color = hardware.colorSensor("color");
color.setCachingStrategy(Caching.Strategy.UPDATE_WHEN_INVALIDATED);   // read at the start of every loop
```

The [cache strategy](../reference/caching-strategy.md) controls when the wrapper reads its input. The hub's bulk cache can still return the same underlying sample throughout a loop.

## Battery voltage

```java
double battery = hardware.getBatteryVoltage();
```

The first call starts monitoring. HWW samples and smooths the Control Hub input voltage every 100 ms by default. [getBatteryVoltage](../reference/hardware.md#getbatteryvoltage) returns `NaN` until the first valid reading. See [Battery compensation](readings.md#battery-compensation).

## Battery compensation

`referenceVoltage(volts)` on software controls multiplies the combined controller, feedforward and profile output by the reference voltage divided by the measured battery voltage. HWW then clips power to ±1. Manual power and output without a valid battery reading bypass scaling.

Before tuning, choose a fixed reference between 6 and 20 V. For existing gains, use the voltage at which they were tuned. A discharged battery still limits the maximum available output.
