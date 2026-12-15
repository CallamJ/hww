# Drive and follow paths

[PedroRobot](reference/pedro-robot.md) integrates Pedro Pathing 3. Its `robot.drive` field is a [PedroDrive](reference/pedro-drive.md). Paths, turns and driver control are [commands](commands.md). HWW [poses](poses.md) use inches and degrees.

The [field-centric driving](quickstarts/driving.md) and [autonomous path](quickstarts/autonomous.md) quickstarts each include a complete robot class and opmode.

## Setting up

```java
public class Chip extends PedroRobot {
    public final PositionControl lift;
    public final SmartMotor intake;

    public Chip(RobotContext context) {
        super(context, Constants::create);       // the Pedro follower, built from your constants
        intake = hardware().motor("intake");
        lift = hardware().motor("lift").positionControl()
                .unitsPerTick(GoBilda.yellowJacket(312).spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .controller(PID.builder().kP(0.12).build())
                .tolerance(0.25)
                .build();
    }

    @Override protected FieldSymmetry fieldSymmetry() { return FieldSymmetry.MIRROR_Y; }   // for fromRed() and fromBlue()
    @Override protected double redDriverHeading() { return 90; }                          // for field-centric driving
}
```

1. Set motor names, directions and odometry in `drive/pedroPathing/Constants.java`. The default configuration uses four mecanum motors named `LFront`, `RFront`, `LRear` and `RRear` and a goBILDA Pinpoint named `pinpoint`.
2. Follow [Pedro Pathing's tuning guide](https://pedropathing.com/docs/pathing/tuning). Save the results in [HWW's `Constants.java`](tools.md#tuning-the-drive) and keep `globalDistanceUnit` in inches.
3. Keep the robot still during INIT. The supplied Pinpoint setup recalibrates the IMU, which takes about half a second.

`Constants::create` constructs the follower. HWW calls `follower.update()` each loop, including during INIT. A second call in user code duplicates the update. `robot.getPose()` returns the current estimate. `robot.setPose(...)` changes the estimate. HWW applies an autonomous `startPose()` automatically.

## Paths

A [DrivePath](reference/drive-path.md) combines one or more segments into a single command. These example waypoints use red coordinates.

```java
// Red poses use inches from field center and headings in degrees.
static final Pose START = new Pose(-63, 12, 0);
static final Pose PICKUP = new Pose(-36, 48, 90);
static final Pose SCORE = new Pose(-24, 24, 45);
static final Pose PARK = new Pose(-12, 60, 90);
static final Pose CONTROL = new Pose(-48, 30);     // Only the control point's position is used.
static final Pose GOAL = new Pose(-60, 60);        // a point to keep facing
```

A single segment starts at the measured pose when the command starts.

```java
Command toScore = robot.drive.lineTo(SCORE);   // straight there from wherever the robot is, turning to 45 degrees
```

Each subsequent segment begins at the preceding waypoint. `fromRed()` maps the whole path to the selected alliance.

```java
Command cycle = robot.drive.fromRed()            // Map red coordinates to the active alliance.
        .lineTo(PICKUP).backwards()              // drive there in reverse
        .curveTo(SCORE, CONTROL).tangent()       // curve to SCORE, facing along the path
        .lineTo(PARK).facing(GOAL).maxSpeed(30); // keep pointing at GOAL, no faster than 30 in/s
```

### Stop at a waypoint

With the default Foresight path skipping, the robot brakes for the final destination. It can round intermediate corners and pass short of a waypoint. End the first command at a waypoint that requires a stop, then start a new path.

```java
Command twoStops = sequence(
        robot.drive.fromRed().lineTo(PICKUP),    // stops at PICKUP
        waitSeconds(0.5),
        robot.drive.fromRed().lineTo(SCORE));    // then carries on
```

The command finishes when the follower clears its busy flag. Under the default settings that can happen after 0.1 seconds of holding, even while the robot is settling. The follower continues holding. Add a measured completion condition or a delay if the next action requires a stationary robot. Interrupting a path holds the current pose.

Leading segments shorter than 0.5 inches are skipped. If none remain, the robot turns in place using the last segment's heading. `keepHeading`, `tangent` and `backwards` retain the current heading in this case. `facing` turns toward the specified point.

### Segments

```java
Command line = robot.drive.lineTo(SCORE);                        // a straight line
Command curve = robot.drive.curveTo(SCORE, CONTROL);             // bends toward CONTROL without touching it
Command through = robot.drive.curveThrough(PICKUP, SCORE);       // one smooth curve through PICKUP, ending at SCORE
```

| Method | Geometry |
| --- | --- |
| `lineTo(end)` | Straight line to the endpoint |
| `curveTo(end, control, more...)` | Bézier with the endpoint first and control points in travel order. Control points shape the curve and can lie off it. |
| `curveThrough(a, b, more...)` | One Bézier through the listed points, ending at the last point. Large point counts can produce wide excursions. |

Only the final point of each segment supplies a heading. Other points contribute position only.

### Heading

The default heading interpolates along the short arc from the starting heading to the waypoint heading. Apply one of the following rules immediately after a segment to change that segment alone.

| Rule | Result |
| --- | --- |
| `tangent()` | Face the direction of travel |
| `backwards()` | Face opposite the direction of travel. On curves the alignment can be approximate between endpoints. |
| `keepHeading()` | Maintain the segment's initial heading |
| `facing(point)` | Turn toward a fixed field point |
| `turnWithin(fraction)` | Complete interpolation to the waypoint heading by the specified fraction of the curve parameter |

Only `turnWithin` uses the waypoint heading among these rules. Its argument must be greater than zero and at most 1.

### Speed

```java
Command slowAllTheWay = robot.drive.maxSpeed(20).lineTo(PICKUP).lineTo(SCORE);   // the whole path
Command slowAtTheEnd = robot.drive.lineTo(PICKUP).lineTo(SCORE).maxSpeed(20);    // only the last segment
```

`maxSpeed` limits speed in inches per second and requires Foresight. Before the first segment it sets a path-wide limit. After a segment it overrides the limit for that segment. The limit ends when the path ends.

### Both alliances

[DrivePath.Start](reference/drive-path-start.md) maps waypoints, control points and facing points with the robot's [field symmetry](poses.md#mapping-between-alliances). Select `fromRed()` for red coordinates or `fromBlue()` for blue. The live starting pose remains unchanged. Omit both to use every coordinate as written.

### Mistakes that throw

Construction fails for a subsequent segment shorter than 0.5 inches, a repeated speed or heading rule on one segment, or edits after the path's first start. A finished path can run again from a new pose.

## Turning in place

```java
Command faceLeft = robot.drive.turnTo(90);                   // field heading 90 degrees, where the robot stands
Command faceGoal = robot.drive.fromRed().turnTo(135);        // red's heading, mapped on blue
```

A turn holds the current position. The command finishes within 2° of the target at less than 10°/s, or after remaining below that speed for half a second short of the target. The follower continues holding the heading.

## During INIT

Explicitly scheduled paths and turns can move the robot during INIT. Schedule in `onRun()` or return the command from `routine()` to begin after START.

## Doing things along the way

Run the path and a [second command](guides/compose-commands.md) in parallel. This example starts the intake within 12 inches of the pickup point. If the path never enters that radius, the wait keeps the group running. Choose a radius that accounts for corner rounding.

```java
Command driveAndIntake = parallel(
        robot.drive.fromRed().lineTo(PICKUP).lineTo(SCORE),
        sequence(
                waitUntil(() -> robot.getPose().distanceTo2D(robot.fromRed(PICKUP)) < 12),   // within a foot
                instant(() -> robot.intake.setPower(1))));
```

## Driver control

[Drive from the gamepads](guides/driver-control.md) covers field-centric and robot-centric input, heading reset, slow mode and aiming while driving.

## Your own drive commands

Use `.requires(robot.drive)` on every command that directly operates the follower. This allows the scheduler to resolve conflicts with path, turn and driver commands.

## Reaching Pedro directly

```java
Pose from = robot.fromRed(START), to = robot.fromRed(SCORE);
Path path = Paths.line(from.toPedro(), to.toPedro()).tangent();     // Pedro's own API, in Pedro poses
Command followIt = robot.drive.follow(path);
```

[follow](reference/pedro-drive.md#follow) accepts a path built with Pedro's API. Convert headings to radians with `toPedro()`. A path without a heading rule fails when it starts. `robot.drive.follower` exposes the underlying follower.
