# Build errors

Match the compiler message to the field or method on the reported line.

| The error mentions | Why | What to do |
| --- | --- | --- |
| `UseDisplayInstead`, on a line using `telemetry` | HWW routes telemetry through `display` | Use `display.show(...)`, `display.put(...)` or `display.log`. See [Display](../display.md) |
| `UseHardwareInstead`, on a line using `hardwareMap` | Devices come from `hardware` | Use [device lookup](../hardware.md#two-ways-to-get-a-device). For an SDK library, pass `hardware.getHardwareMap()` |
| `UseTeleOpCoreForGamepads`, on a line using `gamepad1` | Only a teleop has gamepads | Extend `TeleOpCore` or `RobotTeleOp` |
| `NoGamepadsInAuto`, on a line using `gamepad1` | `RobotAuto` has no gamepad input | Move driver input to a teleop |
| `is null until INIT`, on a line using `robot`, `hardware`, `display` or a gamepad | The opmode constructor runs before HWW initializes its fields | Declare the field with no value, and set it in `onInitialize()`. See [Fields that need hardware or the robot](../opmodes.md#fields-that-need-hardware-or-the-robot) |
| `makes a command, but nothing runs it` | A lambda or method reference creates a command and discards it | Pass the command directly, as in `sequence(lift.moveTo(28), claw::open)`. For a `Supplier<Command>` named `score`, use `score.get()` or [defer](../reference/commands.md#defer). See [Code as a command](../commands.md#code-as-a-command) |
| `Command is not a functional interface`, on a line with a lambda | That place needs a real command, and a lambda is only an action | Wrap the code: `run(code)`, or `repeat(code).requires(mechanism)` for a default |
| `cannot find symbol`, on a line calling `instant(...)` | `instant` was renamed | Use `run(code)`. Inside a `sequence` or another group, the code can go in by itself |
| `cannot find symbol`, on a line calling `forever(...)` | `forever` was renamed | Use `repeat(...)` with no count |

An unsupported rating such as `GoBilda.yellowJacket(300)` can compile and then fail at INIT with `No Yellow Jacket is rated 300 RPM`. Select a [supported RPM label](../reference/go-bilda.md#yellowjacket).

[All troubleshooting topics](../troubleshooting.md)
