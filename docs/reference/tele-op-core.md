# TeleOpCore

`org.firstinspires.ftc.teamcode.core.TeleOpCore`

Extends [OpModeCore](op-mode-core.md) with two protected [SmartGamepad](smart-gamepad.md) fields, `gamepad1` and `gamepad2`. Use [RobotTeleOp](robot-tele-op.md) to add a shared robot class.

HWW initializes both fields before `onInitialize()` and replaces them with fresh snapshots before each `onInitLoop()` and `onTick()`. A held button does not generate a second press at START.

Read the field inside a lambda for a live command input. A saved gamepad object keeps the readings from its original loop. The opmode hooks and scheduling methods are inherited from [OpModeCore](op-mode-core.md).

## Related pages

[Read gamepad input](../guides/gamepads.md) · [Write your first teleop](../getting-started.md) · [Class index](README.md) · [Method index](methods.md)
