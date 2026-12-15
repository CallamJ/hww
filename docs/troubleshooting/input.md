# Input, display and deployment

## A gamepad value never changes

A saved gamepad object retains a single loop's values. Read `gamepad1` inside the lambda. See [Gamepads](../guides/gamepads.md).

## A value on the display shows a warning

The entry's supplier threw an exception. Filter Logcat for `HWW` to find the error.

## The Limelight reports nothing

Check `isConnected()`, `getPipelineIndex()` and `getAgeMs()`. Compare [freshness and validity](../vision.md#results).

## A change doesn't show up after Deploy Sloth

Sloth reloads `org.firstinspires.ftc.teamcode` and its subpackages. Changes to the `Hww` library, SDK or dependencies require a full install with **TeamCode**. See [Build, deploy and tune](../tools.md).

[All troubleshooting topics](../troubleshooting.md)
