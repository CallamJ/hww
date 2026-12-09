# Poses and the field

A `Pose` is a position and a heading. HWW uses it wherever a place on the field is needed: paths, start poses, the robot's own position, camera results.

## The basics

```java
Pose scoring = new Pose(-24, 24, 45);    // x and y in inches, heading in degrees
Pose point = new Pose(12, -36);          // heading 0

double x = scoring.x();                  // -24
double heading = scoring.heading();      // 45
double meters = scoring.x(DistanceUnit.METER);
double radians = scoring.heading(AngleUnit.RADIANS);
```

- Distances are in inches and angles are in degrees.
- Headings are kept from -180 up to 180: a heading of 270 reads back as -90, and 180 as -180.
- A pose never changes. Methods such as `plusX` return a new one.
- `DistanceUnit` and `AngleUnit` here are the SDK's, from `org.firstinspires.ftc.robotcore.external.navigation`.

A pose can also carry a height and tilt (`z()`, `pitch()`, `roll()`), which cameras use. `yaw()` is another name for `heading()`. `flatten()` drops a 3D pose onto the field: the same x, y and heading, with everything else 0.

## Field coordinates

HWW uses FTC's field coordinate system:

- The origin is the center of the field, on the floor.
- x and y are in inches, and z is up.
- Heading 0 points along +x. Headings increase counter-clockwise seen from above, so 90 points along +y.

The alliance mapping below uses this frame, and so do the SDK's AprilTag field positions and the standard Limelight field maps. Pedro reports positions in whatever frame your start pose is in, so write start poses in field coordinates and everything agrees.

## Moving a pose

```java
Pose robot = new Pose(10, 20, 90);
Pose alongFieldX = robot.plusX(12);                        // (22, 20), heading 90: along the field's x axis
Pose alongRobotX = robot.transformBy(new Pose(12, 0));     // (10, 32), heading 90: 12 inches ahead of the robot
Pose turned = robot.plusYaw(45);                           // (10, 20), heading 135
```

`plusX`, `plusY` and `plusYaw` move along the field's axes. `transformBy` treats its argument as an offset in the pose's own frame: x is the way the pose faces and y is to its left.

## Measuring

```java
Pose robot = new Pose(0, 0, 90);
Pose goal = new Pose(24, 24);

double inches = robot.distanceTo2D(goal);              // 33.9: straight-line distance on the field
double fieldAngle = robot.angleTo(goal);               // 45: the field heading that points at the goal
double turn = robot.bearingTo(goal);                   // -45: how far the robot must turn to face it
double headingGap = robot.headingDifferenceTo(goal);   // -90: how far to turn to match its heading
```

| Method | Gives |
| --- | --- |
| `distanceTo2D(other)` | The distance on the field, ignoring height |
| `distanceTo(other)` | The distance including height |
| `angleTo(other)` | The field heading that points from this pose at the other |
| `bearingTo(other)` | How far this pose must turn to face the other. Positive is counter-clockwise |
| `headingDifferenceTo(other)` | How far this pose must turn to match the other's heading |

## On the robot, and on the field

```java
Pose robot = new Pose(10, 20, 90);
Pose intakeOnRobot = new Pose(6, 0, 0);                    // 6 inches ahead of the robot's center
Pose intakeOnField = robot.transformBy(intakeOnRobot);     // (10, 26), heading 90

Pose tagOnField = new Pose(10, 60, -90);
Pose tagFromRobot = tagOnField.relativeTo(robot);          // (40, 0), heading -180: 40 inches straight ahead, facing back
```

`robot.transformBy(offset)` answers "something sits at `offset` on the robot, so where is it on the field?". `thing.relativeTo(robot)` answers the reverse: "where is it from the robot's point of view?".

## Converting

```java
Pose pose = new Pose(-24, 24, 45);
com.pedropathing.math.Pose pedro = pose.toPedro();         // inches, heading in radians
Pose back = Pose.fromPedro(pedro);
Pose fromMeters = Pose.of(DistanceUnit.METER, 1.2, 0.5, AngleUnit.RADIANS, Math.PI / 2);
```

`toPedro()` and `fromPedro(...)` only convert the heading between degrees and radians. x and y stay the same numbers. For the SDK's own types there are `Pose.from(Pose2D)`, `Pose.from(Pose3D)`, `toPose2D()` and `toPose3D()`.

## Mapping between alliances

A `FieldSymmetry` turns a pose on one alliance's side of the field into the matching pose on the other's:

| Symmetry | (x, y, heading) becomes | The field |
| --- | --- | --- |
| `ROTATIONAL` | (-x, -y, heading + 180) | Looks the same after half a turn about its center |
| `MIRROR_X` | (-x, y, 180 - heading) | Is mirrored across the line x = 0 |
| `MIRROR_Y` | (x, -y, -heading) | Is mirrored across the line y = 0 |

```java
Pose red = new Pose(-24, 24, 45);
Pose rotated = FieldSymmetry.ROTATIONAL.apply(red);     // (24, -24), heading -135
Pose mirroredX = FieldSymmetry.MIRROR_X.apply(red);     // (24, 24), heading 135
Pose mirroredY = FieldSymmetry.MIRROR_Y.apply(red);     // (-24, -24), heading -45
```

To find yours, take one spot on red's side of this season's field, such as a scoring position, and find blue's matching spot. The symmetry that turns one into the other is the one to use.

Return it from `fieldSymmetry()` in your robot class. Then `robot.fromRed(pose)` and `robot.drive.fromRed()` let you write every pose once, for red. See [The robot class](robot.md) and [Driving](driving.md).

## On the display

`display.show("Pose", robot::getPose)` shows a pose as `(x=12.0, y=-34.5, heading=90.0)`.
