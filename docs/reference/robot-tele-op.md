# RobotTeleOp

`org.firstinspires.ftc.teamcode.core.RobotTeleOp`

Extends [TeleOpCore](tele-op-core.md). Supply the concrete robot type as `RobotTeleOp<R>`. The protected field `robot` is available in `onInitialize()` after any accepted restore. See [gamepad input](smart-gamepad.md), [lifecycle hooks](op-mode-core.md#lifecycle-hooks) and [scheduling methods](op-mode-core.md#commands).

## Methods

### alliance

`protected Alliance alliance()`

Resolves [RedAlliance](red-alliance.md) or [BlueAlliance](blue-alliance.md) before constructing the robot. Override to return a fixed alliance. The default requires exactly one marker.

### getAlliance

`protected Alliance getAlliance()`

Returns the alliance selected for this run.

### startPose

`protected Pose startPose()`

Returns the initial field pose, or `null` to retain the localizer's position. A restored pose takes precedence and skips this method.

### matchStateConfig

`protected MatchStateConfig<R> matchStateConfig()`

Returns the shared [MatchStateConfig](match-state-config.md) used by the sending autonomous. The default `null` opts out. An eligible snapshot is restored once at INIT.

### restoredFromAuto

`protected boolean restoredFromAuto()`

Returns whether HWW applied a handoff in this run. You can [display the result](../between-opmodes.md#verify-the-restore-at-init) from `onInitialize()` onward. A handoff can succeed without including a pose.

## Related pages

[Using it in opmodes](../robot.md#using-it-in-opmodes) · [Share a robot between opmodes](../quickstarts/robot.md) · [Class index](README.md) · [Method index](methods.md)
