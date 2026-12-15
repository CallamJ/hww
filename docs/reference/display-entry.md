# Entry for Display

`org.firstinspires.ftc.teamcode.core.Display.Entry`

Configures one line returned by `show`, `put` or `debug`. Methods that add another line use the same section.

## Methods

### whenever

`Entry whenever(BooleanSupplier condition)`

Sets the condition for displaying this entry. A hidden section also hides its entries.

### decimals

`Entry decimals(int places)`

Sets the displayed precision for decimal values. The default is one decimal place. Negative precision throws `IllegalArgumentException`.

### remove

`void remove()`

Removes this entry from its section.

### show

`Entry show(String key, Supplier<?> value)`

`Entry show(String key, Supplier<?> value, String unit)`

Registers another live entry in this section and returns that entry. The optional unit follows the value.

### put

`Entry put(String key, Object value)`

Adds or replaces a fixed value in this section and returns its entry.

## Related pages

[Sections and options](../display.md#sections-and-options) · [Class index](README.md) · [Method index](methods.md)
