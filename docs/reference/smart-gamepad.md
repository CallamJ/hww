# SmartGamepad

`org.firstinspires.ftc.teamcode.core.SmartGamepad`

Immutable input snapshot for one teleop loop. Read `gamepad1` or `gamepad2` each time a callback runs. Button fields report held state. Multiple reads of the same edge method in one loop return the same value.

## Button transitions

A press is a change from released to held. A release is the reverse. At INIT the previous state starts equal to the current state. A button held through START generates no additional press.

### aPressed and aReleased

`gamepad1.aPressed()` returns `true` on the first loop that detects A down. `gamepad1.aReleased()` returns `true` on the first loop that detects A up after it was held. Reading either method twice during a loop produces the same result.

| Driver action | `a` | `aPressed()` | `aReleased()` |
| --- | --- | --- | --- |
| Press A | true | true | false |
| Continue holding A | true | false | false |
| Release A | false | false | true |
| Leave A released | false | false | false |

### All buttons

Every button follows the same timing. The `options` field uses singular method names. Only a press method is available for `share`.

| Held | Pressed this loop | Released this loop |
| --- | --- | --- |
| `a` | `boolean aPressed()` | `boolean aReleased()` |
| `b` | `boolean bPressed()` | `boolean bReleased()` |
| `x` | `boolean xPressed()` | `boolean xReleased()` |
| `y` | `boolean yPressed()` | `boolean yReleased()` |
| `cross` | `boolean crossPressed()` | `boolean crossReleased()` |
| `triangle` | `boolean trianglePressed()` | `boolean triangleReleased()` |
| `circle` | `boolean circlePressed()` | `boolean circleReleased()` |
| `square` | `boolean squarePressed()` | `boolean squareReleased()` |
| `leftBumper` | `boolean leftBumperPressed()` | `boolean leftBumperReleased()` |
| `rightBumper` | `boolean rightBumperPressed()` | `boolean rightBumperReleased()` |
| `dpadLeft` | `boolean dpadLeftPressed()` | `boolean dpadLeftReleased()` |
| `dpadRight` | `boolean dpadRightPressed()` | `boolean dpadRightReleased()` |
| `dpadUp` | `boolean dpadUpPressed()` | `boolean dpadUpReleased()` |
| `dpadDown` | `boolean dpadDownPressed()` | `boolean dpadDownReleased()` |
| `leftStickButton` | `boolean leftStickButtonPressed()` | `boolean leftStickButtonReleased()` |
| `rightStickButton` | `boolean rightStickButtonPressed()` | `boolean rightStickButtonReleased()` |
| `start` | `boolean startPressed()` | `boolean startReleased()` |
| `options` | `boolean optionPressed()` | `boolean optionReleased()` |
| `guide` | `boolean guidePressed()` | `boolean guideReleased()` |
| `back` | `boolean backPressed()` | `boolean backReleased()` |
| `share` | `boolean sharePressed()` | — |
| `touchpad` | `boolean touchpadPressed()` | `boolean touchpadReleased()` |
| `touchpadFinger1` | `boolean touchpadFinger1Pressed()` | `boolean touchpadFinger1Released()` |
| `touchpadFinger2` | `boolean touchpadFinger2Pressed()` | `boolean touchpadFinger2Released()` |

## Sticks and triggers

The `leftStickX`, `leftStickY`, `rightStickX` and `rightStickY` fields range from −1 to 1. The `leftTrigger` and `rightTrigger` fields range from 0 to 1. Rest checks use exact zero without a deadband.

### leftTriggerAtRest

`boolean leftTriggerAtRest()`

Returns whether `leftTrigger` is zero.

### rightTriggerAtRest

`boolean rightTriggerAtRest()`

Returns whether `rightTrigger` is zero.

### leftStickAtRest

`boolean leftStickAtRest()`

Returns whether both left stick axes are zero.

### rightStickAtRest

`boolean rightStickAtRest()`

Returns whether both right stick axes are zero.

## Touchpad movement

Current contact coordinates are `touchpadFinger1X`, `touchpadFinger1Y`, `touchpadFinger2X` and `touchpadFinger2Y`. Each delta is zero unless the same contact was active in both samples.

### touchpadFinger1DeltaX

`double touchpadFinger1DeltaX()`

Returns the change in the first contact's x coordinate since the previous loop.

### touchpadFinger1DeltaY

`double touchpadFinger1DeltaY()`

Returns the change in the first contact's y coordinate since the previous loop.

### touchpadFinger2DeltaX

`double touchpadFinger2DeltaX()`

Returns the change in the second contact's x coordinate since the previous loop.

### touchpadFinger2DeltaY

`double touchpadFinger2DeltaY()`

Returns the change in the second contact's y coordinate since the previous loop.

## Feedback and SDK access

### rumble

`void rumble(int milliseconds)`

`void rumble(double left, double right, int milliseconds)`

Starts vibration on the live gamepad for the specified duration in milliseconds. The longer overload sets left and right strength separately.

### rumbleBlips

`void rumbleBlips(int count)`

Sends the specified number of short vibrations to the live gamepad.

### stopRumble

`void stopRumble()`

Cancels the current rumble effect.

### isRumbling

`boolean isRumbling()`

Returns the SDK's estimate of whether an effect is active.

### setLedColor

`void setLedColor(double red, double green, double blue, int milliseconds)`

Sets the light bar on supported gamepads. Red, green and blue range from 0 to 1. Duration is in milliseconds.

### getRaw

`Gamepad getRaw()`

Returns the live SDK gamepad for custom effects and other SDK operations. Its inputs can change during a loop.

## Related pages

[Read gamepad input](../guides/gamepads.md) · [Class index](README.md) · [Method index](methods.md)
