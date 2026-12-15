# Build errors

Match the compiler message to the field or method on the reported line.

| The error mentions | Why | What to do |
| --- | --- | --- |
| `UseDisplayInstead`, on a line using `telemetry` | HWW routes telemetry through `display` | Use `display.show(...)`, `display.put(...)` or `display.log`. See [Display](../display.md) |
| `UseHardwareInstead`, on a line using `hardwareMap` | Devices come from `hardware` | Use [device lookup](../hardware.md#two-ways-to-get-a-device). For an SDK library, pass `hardware.getHardwareMap()` |
| `UseTeleOpCoreForGamepads`, on a line using `gamepad1` | Only a teleop has gamepads | Extend `TeleOpCore` or `RobotTeleOp` |
| `NoGamepadsInAuto`, on a line using `gamepad1` | `RobotAuto` has no gamepad input | Move driver input to a teleop |
| `is null until INIT`, on a line using `robot`, `hardware`, `display` or a gamepad | The opmode constructor runs before HWW initializes its fields | Declare the field with no value, and set it in `onInitialize()`. See [Fields that need hardware or the robot](../opmodes.md#fields-that-need-hardware-or-the-robot) |

An unsupported rating such as `GoBilda.yellowJacket(300)` can compile and then fail at INIT with `No Yellow Jacket is rated 300 RPM`. Select a [supported RPM label](../reference/go-bilda.md#yellowjacket).

[All troubleshooting topics](../troubleshooting.md)
