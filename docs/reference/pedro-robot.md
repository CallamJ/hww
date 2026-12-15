# PedroRobot

`org.firstinspires.ftc.teamcode.core.PedroRobot`

Extends [Robot](robot.md) with the public `drive` field of type [PedroDrive](pedro-drive.md). HWW updates `drive.follower` in INIT and active loops. A custom `update()` runs after the follower update, only after START.

## Construction and methods

### Constructor

`protected PedroRobot(RobotContext context, Function<HardwareMap, Follower> createFollower)`

Creates the follower with the supplied hardware map factory. Use `super(context, Constants::create)` with the team's [Constants](constants.md).

### getPose

`Pose getPose()`

Returns the follower pose in inches and degrees. The field frame is unchanged.

### setPose

`void setPose(Pose pose)`

Applies an HWW [Pose](pose.md) to the follower with the heading converted to radians.

## Related pages

[Drive and follow paths](../driving.md) · [Set up field-centric driving](../quickstarts/driving.md) · [Follow an autonomous path](../quickstarts/autonomous.md) · [Class index](README.md) · [Method index](methods.md)
