# Display and log values

[Display](reference/display.md) publishes telemetry to the Driver Station and [Panels](tools.md#panels). Use `display` in an opmode and `display()` in a robot class. HWW owns SDK telemetry updates.

| Goal | Method |
| --- | --- |
| Monitor a changing value | [show](reference/display.md#show) |
| Retain a value until explicitly changed | [put](reference/display.md#put) |
| Graph a value only in Panels | [debug](reference/display.md#debug) |
| Record timestamped events | [log](reference/display-log.md) |

## Monitor a value with show

```java
display.show("Lift", lift::getPosition, "in");          // read from the lambda every loop
display.show("Samples", () -> samples);
```

Register the supplier once in `onInitialize()` or the robot constructor. HWW reads it every loop. The optional unit appears after the value.

## Set a value with put

```java
display.put("Intake", "jammed");                        // stays until you put the same key again
display.put("Intake", "clear");                         // replaces it, in the same place
```

A value persists until the key is replaced or removed. Reusing the key updates it in place. The two-argument overload preserves the unit. The three-argument overload sets the unit explicitly.

## Record events with log

```java
display.log.info("Picked up sample %d", samples);       // also warn(...) and error(...)
display.log.debug("Lift error %.2f", lift.getError());  // hub log only, not the Driver Station
```

[Display.Log](reference/display-log.md) appends each message to the Control Hub log under the tag `HWW`. The Driver Station shows the newest five non-debug messages, most recent first, with elapsed time since INIT. `display.log.debug` writes only to the hub log. `display.debug` publishes a live value only to Panels.

## Sections and options

```java
display.section("Shooter")
        .show("Speed", flywheel::getVelocity, "rpm")
        .show("Ready", () -> !flywheel.isBusy());
```

```java
display.show("Lift error", lift::getError, "in").decimals(2);               // 2 decimal places instead of 1
display.show("Flywheel", flywheel::getVelocity, "rpm")
        .whenever(() -> flywheel.getTarget() > 0);                          // only shown while spinning
display.debug("Intake ticks", intake::getPosition);                         // Panels only
display.remove("Samples");
```

Entries retain insertion order within their section. Each [section](reference/display-section.md) has independent keys. Decimal values default to one decimal place. Integers appear without a decimal point.

- [decimals](reference/display-entry.md#decimals) sets precision for one entry.
- `whenever(condition)` hides an entry or section while the condition is false.
- `display.remove(key)` removes a top-level entry. Use `section.remove(key)` or `entry.remove()` for a section entry.

## Refresh and errors

Panels receives visible values every loop and preserves numeric types for graphs. The SDK limits Driver Station refreshes. Robot opmodes include the alliance, and autonomous opmodes also show routine timing.

If a supplier throws, HWW shows a warning for the entry and logs the first failure. A later success resets the warning. The opmode continues.

## Access from another class

Display methods are thread-safe. [Display.current](reference/display.md#current) returns the active display, or an inactive display that ignores calls between runs.

```java
Display.current().log.warn("Turret limit reached");     // from code that isn't an opmode or a robot
```
