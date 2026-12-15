# RobotAuto

`org.firstinspires.ftc.teamcode.core.RobotAuto`

Extends [OpModeCore](op-mode-core.md). Supply the concrete robot type as `RobotAuto<R>`. The protected field `robot` is ready before `startPose()`. Gamepad access is unavailable in this class. See [lifecycle hooks](op-mode-core.md#lifecycle-hooks) and [scheduling methods](op-mode-core.md#commands) for inherited behavior.

## Methods

### alliance

`protected Alliance alliance()`

Resolves the alliance before robot construction. Implement exactly one of [RedAlliance](red-alliance.md) or [BlueAlliance](blue-alliance.md), or override this method.

### getAlliance

`protected Alliance getAlliance()`

Returns the alliance selected for this run.

### startPose

`protected Pose startPose()`

Required override. Returns the initial field pose at INIT, before `onInitialize()`. Return `null` to leave the pose unchanged.

### routine

`protected Command routine()`

Required override. Returns the [Command](command.md) scheduled once at START after `onRun()`. The active loop continues after normal completion.

### matchStateConfig

`protected MatchStateConfig<R> matchStateConfig()`

Returns the shared [MatchStateConfig](match-state-config.md) to sample after controls in each active loop. The default is `null`. STOP before the first complete active loop produces no usable sample.

## Related pages

[Using it in opmodes](../robot.md#using-it-in-opmodes) · [Follow an autonomous path](../quickstarts/autonomous.md) · [Class index](README.md) · [Method index](methods.md)
