# Connect Pedro Pathing to HWW

Extend [PedroRobot](../reference/pedro-robot.md) to get `robot.drive` and automatic follower updates.

## Configure the follower

1. Set motor names, directions and odometry in `drive/pedroPathing/Constants.java`. The default configuration uses four mecanum motors named `LFront`, `RFront`, `LRear` and `RRear` and a goBILDA Pinpoint named `pinpoint`.
2. Follow [Pedro Pathing's tuning guide](https://pedropathing.com/docs/pathing/tuning). Save the results in [HWW's `Constants.java`](../tools.md#tuning-the-drive) and keep `globalDistanceUnit` in inches.
3. Keep the robot still during INIT. The supplied Pinpoint setup recalibrates the IMU, which takes about half a second.

## Build the robot

```java
public class Chip extends PedroRobot {
    public Chip(RobotContext context) {
        super(context, Constants::create);
    }
}
```

`Constants::create` constructs the follower. HWW calls `follower.update()` each loop, including during INIT. A second call in user code duplicates the update. `robot.getPose()` returns the current estimate. `robot.setPose(...)` changes the estimate. HWW applies an autonomous `startPose()` automatically.

Add [alliance mapping](alliances.md#writing-poses-once) for `fromRed()`, `fromBlue()` and field-centric driving.

## Your own drive commands

Use `.requires(robot.drive)` on every command that directly operates the follower. This allows the scheduler to resolve conflicts with path, turn and driver commands.

## Follow a native Pedro path

Use `START` and `SCORE` poses written for red. Import `com.pedropathing.paths.Path` and `com.pedropathing.api.Paths`.

```java
Pose from = robot.fromRed(START), to = robot.fromRed(SCORE);
Path path = Paths.line(from.toPedro(), to.toPedro()).tangent();
Command followIt = robot.drive.follow(path);
```

[follow](../reference/pedro-drive.md#follow) accepts a path built with Pedro's API. Convert headings to radians with `toPedro()`. A path without a heading rule fails when it starts. `robot.drive.follower` exposes the underlying follower.

[Follow a path](../driving.md) · [Drive with the gamepads](driver-control.md)
