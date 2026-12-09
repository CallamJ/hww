# Display

`display` is what the robot shows on the Driver Station. It takes the place of the SDK's `telemetry`. It's a field in an opmode, and a method, `display()`, in a robot class.

There are three kinds of entry.

## Values that keep themselves current: `show`

```java
display.show("Lift", lift::getPosition, "in");          // read from the lambda every loop
display.show("Samples", () -> samples);
```

Give it a lambda once, usually in `onInitialize()` or the robot's constructor, and it's read every loop. The optional third argument is a unit, shown after the value.

## Values you set: `put`

```java
display.put("Intake", "jammed");                        // stays until you put the same key again
display.put("Intake", "clear");                         // replaces it, in the same place
```

Call it from anywhere, at any time. The value stays on screen until you put the same key again.

## Things that happened: `log`

```java
display.log.info("Picked up sample %d", samples);       // also warn(...) and error(...)
display.log.debug("Lift error %.2f", lift.getError());  // hub log only, not the Driver Station
```

Log lines pile up instead of replacing each other. The newest 5 show at the bottom of the Driver Station, newest first, with the time since INIT. Every line also goes to the Control Hub's log, tagged `HWW`, where you can read it after a match. `debug` lines go only to the log.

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

- Entries appear in the order they were first added, inside their section.
- Decimal numbers show 1 decimal place unless an entry says otherwise with `decimals(n)`. Whole numbers show as they are.
- `whenever(condition)` hides an entry, or a whole section, while the condition is false.
- `debug(key, lambda)` sends a value to Panels without putting it on the Driver Station.
- `display.remove(key)` takes a top-level entry away. For one inside a section, use the section's `remove(key)` or the entry's own `remove()`.

## Good to know

- If a lambda throws, its entry shows a warning in place of the value, and the error is logged once each time it starts failing. The opmode keeps running.
- Everything on the display is mirrored to Panels, where numbers can be graphed. See [Build, deploy and tune](tools.md).
- The Driver Station screen refreshes a few times a second, however fast the loop runs, because the SDK limits how often it's sent. Panels gets every loop.
- `display` is safe to use from any thread.
- A robot opmode adds an `Alliance` line itself, and an autonomous adds an `Auto` line showing how long its routine has run.
- The SDK's `telemetry` isn't available in an HWW opmode, because `display` drives it.

Code that is neither an opmode nor a robot class can reach the display of whichever opmode is running:

```java
Display.current().log.warn("Turret limit reached");     // from code that isn't an opmode or a robot
```

When no opmode is running, that display shows nothing.
