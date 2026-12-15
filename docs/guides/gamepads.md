# Read gamepad input

[TeleOpCore](../reference/tele-op-core.md) and [RobotTeleOp](../reference/robot-tele-op.md) supply `gamepad1` and `gamepad2` during INIT and active loops. A `RobotAuto` has no gamepad access.

## Check a button or axis

```java
double forward = -gamepad1.leftStickY;      // Up is negative in the SDK.
double power = gamepad1.rightTrigger;       // triggers are 0 to 1
boolean held = gamepad1.rightBumper;        // buttons are true while held

if (gamepad1.aPressed()) { }                // true for the one loop the button goes down
if (gamepad1.aReleased()) { }               // true for the one loop it comes back up
if (!gamepad1.leftStickAtRest()) { }        // the stick is off center

gamepad1.rumble(200);                       // milliseconds
```

- Use a field such as `gamepad1.a` for an action that continues while held.
- Use `aPressed()` to start an action once and `aReleased()` to detect release. A held button generates no additional press at START.
- `options` uses `optionPressed()` and `optionReleased()`. The `share` field has only `sharePressed()`. The [button table](../reference/smart-gamepad.md#all-buttons) lists every supported transition.
- Axis rest checks require exactly zero. Apply a deadband in your code if a stick drifts near center.

## Read the current loop in a callback

HWW replaces each [SmartGamepad](../reference/smart-gamepad.md) at the start of a loop. All reads of the same button in that loop agree. A saved gamepad retains the old values. Register these entries in `onInitialize()` and move the trigger to compare the two readings.

```java
SmartGamepad saved = gamepad1;
display.show("Frozen", () -> saved.rightTrigger);    // always the value from the loop it was saved in
display.show("Live", () -> gamepad1.rightTrigger);   // reads this loop's gamepad every time
```

Use the same pattern for [driver control](driver-control.md) and manual power commands. Read `gamepad1` inside the supplier.

## Send feedback

`rumble(milliseconds)`, `rumble(left, right, milliseconds)`, `rumbleBlips(count)`, `stopRumble()` and `setLedColor(red, green, blue, milliseconds)` write to the live gamepad. `getRaw()` exposes the SDK object.
