# Poses and field coordinates

A [Pose](reference/pose.md) stores position and orientation. Standard HWW distances use inches and angles use degrees. A pose is immutable. Operations return new poses.

## The basics

```java
Pose scoring = new Pose(-24, 24, 45);    // x and y in inches, heading in degrees
Pose point = new Pose(12, -36);          // heading 0

double x = scoring.x();                  // -24
double heading = scoring.heading();      // 45
double meters = scoring.x(DistanceUnit.METER);
double radians = scoring.heading(AngleUnit.RADIANS);
```

Headings use the range −180° inclusive to 180° exclusive. A heading of 270° reads as −90°, and 180° reads as −180°. `heading()` and `yaw()` return the same angle. A 3D pose also stores z, pitch and roll. `flatten()` sets those three components to zero.

For unit conversions, import `DistanceUnit` and `AngleUnit` from `org.firstinspires.ftc.robotcore.external.navigation`.

## Field coordinates

The origin is on the floor at field center. Positive z points up. Heading zero points along positive x. Heading increases counter-clockwise from above, so 90° points along positive y.

Set the Pedro start pose in the same field frame used by your AprilTag map and alliance transformation. Pedro tracks motion relative to the supplied starting pose.

## Moving a pose

```java
Pose robot = new Pose(10, 20, 90);
Pose alongFieldX = robot.plusX(12);                        // (22, 20), heading 90: along the field's x axis
Pose alongRobotX = robot.transformBy(new Pose(12, 0));     // (10, 32), heading 90: 12 inches ahead of the robot
Pose turned = robot.plusYaw(45);                           // (10, 20), heading 135
```

`plusX` and `plusY` add distances along the parent axes. `plusYaw` adds a heading offset. [transformBy](reference/pose.md#transformby) rotates a local offset with the pose. In robot coordinates, positive x points forward and positive y points left. A [webcam mounting pose](guides/webcam.md) uses the SDK's camera axes.

## Measuring

```java
Pose robot = new Pose(0, 0, 90);
Pose goal = new Pose(24, 24);

double inches = robot.distanceTo2D(goal);              // 33.9: straight-line distance on the field
double fieldAngle = robot.angleTo(goal);               // 45: the field heading that points at the goal
double turn = robot.bearingTo(goal);                   // -45: how far the robot must turn to face it
double headingGap = robot.headingDifferenceTo(goal);   // -90: how far to turn to match its heading
```

| Method | Result |
| --- | --- |
| `distanceTo2D(other)` | Planar distance in inches |
| `distanceTo(other)` | Three-dimensional distance in inches |
| `angleTo(other)` | Absolute field heading toward the other position |
| `bearingTo(other)` | Signed turn to face the other position, positive counter-clockwise |
| `headingDifferenceTo(other)` | Signed turn to match the other heading |

## On the robot and on the field

```java
Pose robot = new Pose(10, 20, 90);
Pose intakeOnRobot = new Pose(6, 0, 0);                    // 6 inches ahead of the robot's center
Pose intakeOnField = robot.transformBy(intakeOnRobot);     // (10, 26), heading 90

Pose tagOnField = new Pose(10, 60, -90);
Pose tagFromRobot = tagOnField.relativeTo(robot);          // (40, 0), heading -180: 40 inches straight ahead, facing back
```

`robot.transformBy(offset)` converts a robot-relative mounting pose to field coordinates. [relativeTo](reference/pose.md#relativeto) performs the inverse conversion. Rotation uses the SDK yaw, pitch and roll convention in three dimensions.

## Converting

```java
Pose pose = new Pose(-24, 24, 45);
com.pedropathing.math.Pose pedro = pose.toPedro();         // inches, heading in radians
Pose back = Pose.fromPedro(pedro);
Pose fromMeters = Pose.of(DistanceUnit.METER, 1.2, 0.5, AngleUnit.RADIANS, Math.PI / 2);
```

`toPedro()` and `fromPedro(...)` convert heading between degrees and radians while preserving x, y and the origin. Configure Pedro distances in inches. Use `Pose.from(...)`, `toPose2D()` and `toPose3D()` for SDK navigation objects. These conversions add no yaw correction.

## Mapping between alliances

Choose a [FieldSymmetry](reference/field-symmetry.md) that maps known red field positions and headings to their blue counterparts.

| Symmetry | Result for (x, y, heading) |
| --- | --- |
| `ROTATIONAL` | (−x, −y, heading + 180°) |
| `MIRROR_X` | (−x, y, 180° − heading) |
| `MIRROR_Y` | (x, −y, −heading) |

```java
Pose red = new Pose(-24, 24, 45);
Pose rotated = FieldSymmetry.ROTATIONAL.apply(red);     // (24, -24), heading -135
Pose mirroredX = FieldSymmetry.MIRROR_X.apply(red);     // (24, 24), heading 135
Pose mirroredY = FieldSymmetry.MIRROR_Y.apply(red);     // (-24, -24), heading -45
```

Return the symmetry from `fieldSymmetry()` in the [robot class](guides/alliances.md#writing-poses-once). `robot.fromRed(pose)` maps a single pose. `robot.drive.fromRed()` maps [path inputs](guides/path-segments.md#both-alliances).

## On the display

`display.show("Pose", robot::getPose)` displays a planar pose as `(x=12.0, y=-34.5, heading=90.0)`.
