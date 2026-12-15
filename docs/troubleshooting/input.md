# Input, display and deployment

## A gamepad value never changes

A saved gamepad object retains a single loop's values. Read `gamepad1` inside the lambda. See [Gamepads](../guides/gamepads.md).

## A value on the display shows a warning

The entry's supplier threw an exception. Filter Logcat for `HWW` to find the error.

## The Limelight reports nothing

Check `isConnected()`, `getPipelineIndex()` and `getAgeMs()`. Compare [freshness and validity](../vision.md#results).

## A change doesn't show up after Deploy Sloth

Hot reload covers the teamcode package and its subpackages. For dependency or SDK changes, use a full install. Install with the **TeamCode** configuration. See [Build, deploy and tune](../tools.md).

[All troubleshooting topics](../troubleshooting.md)
