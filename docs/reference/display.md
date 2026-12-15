# Display

`org.firstinspires.ftc.teamcode.core.Display`

Thread-safe telemetry for one opmode. Each key identifies one entry within its section. Entries retain their insertion order. Use `display.log` for [Display.Log](display-log.md) messages.

## Methods

### current

`static Display current()`

Returns the active display, or an inactive display that sends no telemetry when no opmode is running.

### show

`Entry show(String key, Supplier<?> value)`

`Entry show(String key, Supplier<?> value, String unit)`

Registers a supplier evaluated on each visible update. Reusing the key replaces the supplier and unit. A failed read displays a warning and logs the exception once per failure period.

### put

`Entry put(String key, Object value)`

`Entry put(String key, Object value, String unit)`

Stores a fixed value and replaces any live supplier for that key. The two-argument form preserves the existing unit. The third argument sets a new unit.

### debug

`Entry debug(String key, Supplier<?> value)`

Registers a supplier for Panels only. Use `display.log.debug` for a line in the hub log.

### remove

`void remove(String key)`

Removes a top-level entry by key. For a named section, call `remove` on the section or entry.

### section

`Section section(String title)`

Returns the named [Display.Section](display-section.md). Its first use creates the section after the existing entries.

## Related pages

[Display and log values](../display.md) · [Class index](README.md) · [Method index](methods.md)
