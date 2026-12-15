# Opmode update order

HWW refreshes input before `onTick()`, then updates commands and controls. A target set in that hook takes effect in the same active loop.

## INIT

1. HWW initializes the hardware registry, persistent storage and display.
2. Robot opmodes select the alliance and construct the robot. HWW applies the start pose and any accepted [handoff](../between-opmodes.md). A restored pose takes precedence over a teleop start pose.
3. HWW calls `onInitialize()`.

## Init loop

1. HWW refreshes cached readings and teleop gamepads.
2. A Pedro robot updates its follower.
3. `onInitLoop()` runs.
4. The scheduler updates explicitly scheduled commands.
5. Hardware updates mechanism controls.
6. The display updates.

Commands, servo writes and control targets **can move hardware during INIT**. Default commands and `Robot.update()` begin after START.

## START

HWW calls `onRun()`. A `RobotAuto` then builds and schedules `routine()`. Commands still running from INIT continue.

## Active loop

1. `beforeTick()` runs.
2. HWW refreshes teleop gamepads and cached readings, then updates telemetry.
3. A Pedro robot updates its follower. The robot then runs `update()`.
4. `onTick()` runs.
5. The scheduler updates commands, including defaults.
6. Hardware updates mechanism controls. A target set earlier in the loop takes effect here.
7. An autonomous with a handoff samples the selected values.

## STOP

HWW cancels commands, calls `end(true)` on those that started and closes hardware. STOP during INIT skips `onRun()` and the autonomous routine.

## When does update run?

| Method | During INIT | After START |
| --- | --- | --- |
| `follower.update()` on a [PedroRobot](../reference/pedro-robot.md) | Before `onInitLoop()` | Before `Robot.update()` |
| [Robot.update()](../reference/robot.md#update) | Never | Before `onTick()` |
| [Command.update()](../reference/command.md#update) | After `onInitLoop()` for explicitly scheduled commands | After `onTick()` for scheduled and default commands |
| [PositionControl.update()](../reference/position-control.md#update) | After commands | After commands |

HWW calls each registered update automatically. A second call in a hook executes an extra step using the same loop's sensor readings.

[Opmode hooks](../opmodes.md#hooks) · [Command scheduling](../commands.md#when-commands-run)
