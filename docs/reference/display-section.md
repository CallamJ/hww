# Section for Display

`org.firstinspires.ftc.teamcode.core.Display.Section`

Groups [Display.Entry](display-entry.md) values under a heading. Each section has its own set of keys. Obtain one with `display.section(title)`.

## Methods

### show

`Entry show(String key, Supplier<?> value)`

`Entry show(String key, Supplier<?> value, String unit)`

Registers a live value in this section with an optional unit. Returns the corresponding entry.

### put

`Entry put(String key, Object value)`

`Entry put(String key, Object value, String unit)`

Stores a fixed value in this section. Omit the unit to preserve any existing unit.

### debug

`Entry debug(String key, Supplier<?> value)`

Streams the supplied value to Panels only.

### remove

`void remove(String key)`

Removes the entry with this key from this section.

### whenever

`Section whenever(BooleanSupplier condition)`

Evaluates a visibility condition on each display update. A false result hides the whole section. Returns this section.

## Related pages

[Sections and options](../display.md#sections-and-options) · [Class index](README.md) · [Method index](methods.md)
