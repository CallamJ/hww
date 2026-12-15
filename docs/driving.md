# Follow a path

Build a [DrivePath](reference/drive-path.md) on `robot.drive`. Return it from `routine()` to drive at START. The first segment begins at the measured pose when the command starts.

## Paths

Use inches from the field center and degrees for the heading. This line ends at (−24, 24) facing 45°.

```java
return robot.drive.lineTo(new Pose(-24, 24, 45));
```

> **Before running a path.** [Tune the drivebase with Pedro](https://pedropathing.com/docs/pathing/tuning) and set a known start pose. Explicitly scheduled paths can move the robot during INIT.

[Complete autonomous example](quickstarts/autonomous.md) · [Set up Pedro](guides/pedro-setup.md) · [Driver control](guides/driver-control.md)

## Chain segments

Each new segment starts at the previous waypoint. Here `PICKUP`, `SCORE`, `CONTROL`, `PARK` and `GOAL` are field poses. `fromRed()` maps the path to the active alliance.

```java
Command cycle = robot.drive.fromRed()
        .lineTo(PICKUP).backwards()              // drive there in reverse
        .curveTo(SCORE, CONTROL).tangent()
        .lineTo(PARK).facing(GOAL).maxSpeed(30);
```

<details markdown="1">
<summary>Example coordinates</summary>

```java
// Red poses use inches from field center and headings in degrees.
static final Pose START = new Pose(-63, 12, 0);
static final Pose PICKUP = new Pose(-36, 48, 90);
static final Pose SCORE = new Pose(-24, 24, 45);
static final Pose PARK = new Pose(-12, 60, 90);
static final Pose CONTROL = new Pose(-48, 30);
static final Pose GOAL = new Pose(-60, 60);        // a point to keep facing
```

</details>

## Stop at a waypoint

With the default Foresight path skipping, the robot brakes for the final destination. It can round intermediate corners and pass short of a waypoint. End the first command at a waypoint that requires a stop, then start a new path.

```java
Command twoStops = sequence(
        robot.drive.fromRed().lineTo(PICKUP),    // stops at PICKUP
        waitSeconds(0.5),
        robot.drive.fromRed().lineTo(SCORE));    // then carries on
```

The command finishes when the follower clears its busy flag. Under the default settings that can happen after 0.1 seconds of holding, even while the robot is settling. The follower continues holding. Add a measured completion condition or a delay if the next action requires a stationary robot. Interrupting a path holds the current pose.

## Turning in place

```java
Command faceLeft = robot.drive.turnTo(90);
Command faceGoal = robot.drive.fromRed().turnTo(135);
```

A turn holds the current position. The command finishes within 2° of the target at less than 10°/s, or after remaining below that speed for half a second short of the target. The follower continues holding the heading.

[Choose a curve, heading or speed](guides/path-segments.md) · [Trigger an action along a path](guides/path-actions.md)
