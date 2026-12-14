# Driving

HWW drives with [Pedro Pathing](https://pedropathing.com/) 3. A robot that extends `PedroRobot` has `robot.drive`, which gives you paths, turns and driver control as [commands](commands.md), in HWW [poses](poses.md): inches and degrees.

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
```

`Constants::create` builds Pedro's follower from `drive/pedroPathing/Constants.java`. Before you drive:

1. Set your motor names and directions and your odometry settings in `Constants.java`. As it ships, it describes four mecanum motors named `LFront`, `RFront`, `LRear` and `RRear`, and a goBILDA Pinpoint named `pinpoint`.
2. Tune it by following [Pedro's tuning guide](https://pedropathing.com/docs/pathing/tuning/constants), and copy the results into `Constants.java`. `Tuning.java`, in the same folder, lists the tuners.

A few things to know:

- HWW updates the follower every loop, including during INIT. Never call `follower.update()` yourself.
- The robot's pose is `robot.getPose()`, and `robot.setPose(...)` moves it. An autonomous's `startPose()` is applied for you.
- Keep Pedro's distance unit in inches (`globalDistanceUnit` in `Constants.java`). HWW's poses assume it.
- Keep the robot still while it initializes, in teleop as well as autonomous. With a Pinpoint, Pedro recalibrates its IMU every time, which takes about half a second.

## Paths

A path is a command: a chain of segments, each ending at a waypoint.

```java
// Red's poses: x and y in inches from the field center, heading in degrees
static final Pose START = new Pose(-63, 12, 0);
static final Pose PICKUP = new Pose(-36, 48, 90);
static final Pose SCORE = new Pose(-24, 24, 45);
static final Pose PARK = new Pose(-12, 60, 90);
static final Pose CONTROL = new Pose(-48, 30);     // a point to curve toward; no heading needed
static final Pose GOAL = new Pose(-60, 60);        // a point to keep facing
```

```java
Command toScore = robot.drive.lineTo(SCORE);   // straight there from wherever the robot is, turning to 45 degrees
```

```java
Command cycle = robot.drive.fromRed()            // these poses are red's; on blue they're mapped
        .lineTo(PICKUP).backwards()              // drive there in reverse
        .curveTo(SCORE, CONTROL).tangent()       // curve to SCORE, facing along the path
        .lineTo(PARK).facing(GOAL).maxSpeed(30); // keep pointing at GOAL, no faster than 30 in/s
```

The rules:

- **Where it starts.** The first segment starts wherever the robot is when the command starts. Each later segment starts at the waypoint before it.
- **It doesn't stop at waypoints.** The whole chain is one Pedro path, and Pedro moves on to the next segment as soon as it would otherwise have to start braking for a waypoint. So the robot only brakes for the last one, and at speed it rounds a corner a little short of the waypoint. To stop at a waypoint, or to pass exactly over it, end the path there and start another:

```java
Command twoStops = sequence(
        robot.drive.fromRed().lineTo(PICKUP),    // stops at PICKUP
        waitSeconds(0.5),
        robot.drive.fromRed().lineTo(SCORE));    // then carries on
```

- **Finishing.** The command is done when Pedro reports that it has arrived: once the robot has settled at the last waypoint, or a tenth of a second after it starts holding there, whichever comes first. The robot goes on holding that position either way. If the next step needs the robot dead still, put a short `waitSeconds` before it. If the command is interrupted, the robot holds wherever it is.
- **Already there.** If the first segment would be shorter than half an inch, it's skipped. If that leaves nothing, the robot holds the last waypoint and turns in place to its heading. With `tangent`, `backwards` or `keepHeading` on that segment it doesn't turn, and with `facing` it turns to face the point.

### Segments

```java
Command line = robot.drive.lineTo(SCORE);                        // a straight line
Command curve = robot.drive.curveTo(SCORE, CONTROL);             // bends toward CONTROL without touching it
Command through = robot.drive.curveThrough(PICKUP, SCORE);       // one smooth curve through PICKUP, ending at SCORE
```

| Segment | Shape |
| --- | --- |
| `lineTo(end)` | A straight line |
| `curveTo(end, control, more...)` | A Bézier curve pulled toward the control points, listed in order from the start. It doesn't pass through them |
| `curveThrough(a, b, more...)` | One smooth curve through every point in order, ending at the last. Keep it to a few points, because a curve through many can swing wide |

Only the heading of a segment's last point is used. Headings on control points and on points passed through are ignored.

### Heading

By default each segment turns steadily, the short way, from the heading it starts with to its waypoint's heading. A rule written straight after a segment changes that segment only:

| Rule | The robot |
| --- | --- |
| `.tangent()` | Faces along the path, the way it's going |
| `.backwards()` | Drives backwards along the path. On a curve this is approximate in the middle and exact at both ends |
| `.keepHeading()` | Keeps the heading it started the segment with |
| `.facing(point)` | Keeps pointing at a point on the field |
| `.turnWithin(fraction)` | Finishes turning to the waypoint's heading early. `turnWithin(0.3)` means within the first 30% of the segment |

With any rule except `turnWithin`, the waypoint's own heading isn't used. A segment takes one rule.

### Speed

```java
Command slowAllTheWay = robot.drive.maxSpeed(20).lineTo(PICKUP).lineTo(SCORE);   // the whole path
Command slowAtTheEnd = robot.drive.lineTo(PICKUP).lineTo(SCORE).maxSpeed(20);    // only the last segment
```

`maxSpeed` is in inches per second. After a segment, it limits that segment. Before the first segment, it limits the whole path, and a segment's own limit wins. The limit ends when the path does.

### Both alliances

`fromRed()` at the start of a path says every pose in it was written for red: waypoints, control points and points to face. On red they're used as written. On blue they're mapped across the field by the robot's `fieldSymmetry()`. `fromBlue()` is the same for poses written for blue. Where the robot starts isn't mapped, because that's a real position.

Without `fromRed()` or `fromBlue()`, poses are used exactly as written.

### Mistakes that throw

These throw as the path is written, naming the segment or the path:

- a segment after the first that's shorter than half an inch
- a second heading rule, or a second `maxSpeed`, on one segment
- adding to a path once it has been started, even after it has finished

## Turning in place

```java
Command faceLeft = robot.drive.turnTo(90);                   // field heading 90 degrees, where the robot stands
Command faceGoal = robot.drive.fromRed().turnTo(135);        // red's heading, mapped on blue
```

The robot holds its position and turns the short way. The command finishes once the robot is within 2 degrees and turning slower than 10 degrees per second, or has been that slow, short of the target, for half a second. The robot goes on holding the heading afterwards.

## During INIT

Commands you schedule during INIT run during INIT, and that includes paths and turns: the robot drives before START. Schedule a drive command in `onInitialize()` or `onInitLoop()` only if that's what you mean.

## Doing things along the way

Run the path alongside another command with `parallel`:

```java
Command driveAndIntake = parallel(
        robot.drive.fromRed().lineTo(PICKUP).lineTo(SCORE),
        sequence(
                waitUntil(() -> robot.getPose().distanceTo2D(robot.fromRed(PICKUP)) < 12),   // within a foot
                instant(() -> robot.intake.setPower(1))));
```

## Driver control

```java
@Override
protected void onInitialize() {
    setDefault(robot.drive.fieldCentric(
            () -> -gamepad1.leftStickY,      // forward: away from the drivers
            () -> -gamepad1.leftStickX,      // left
            () -> -gamepad1.rightStickX));   // counter-clockwise
}

@Override
protected void onInitLoop() {
    // Point the robot away from the drivers, then press Options.
    if (gamepad1.optionPressed()) robot.drive.resetHeading();
}
```

`fieldCentric` and `robotCentric` return a command that drives from three numbers, which it reads every loop:

| Number | Positive means | From the usual sticks |
| --- | --- | --- |
| Forward | Away from the drivers (field-centric), or the way the robot faces (robot-centric) | `-gamepad1.leftStickY` |
| Left | To the drivers' left, or the robot's left | `-gamepad1.leftStickX` |
| Counter-clockwise | Turning left | `-gamepad1.rightStickX` |

Each runs from -1 to 1. The minus signs are there because the SDK reads a stick pushed up or left as negative.

`robotCentric` takes the same three numbers:

```java
setDefault(robot.drive.robotCentric(
        () -> -gamepad1.leftStickY,      // forward: the way the robot faces
        () -> -gamepad1.leftStickX,      // left
        () -> -gamepad1.rightStickX));   // counter-clockwise
```

Which sticks you use, and what you do to the numbers, is up to you. This is a slow mode:

```java
setDefault(robot.drive.fieldCentric(
        () -> -gamepad1.leftStickY * speed(),
        () -> -gamepad1.leftStickX * speed(),
        () -> -gamepad1.rightStickX * speed()));
```

```java
private double speed() {
    return gamepad1.leftBumper ? 0.4 : 1;    // hold the left bumper for a slow mode
}
```

Make the drive command the default, as above. Then a path or a turn that you schedule takes over from it, and driving comes back when it ends:

```java
if (gamepad1.yPressed()) {
    schedule(robot.drive.lineTo(robot.fromRed(new Pose(-24, 24, 45)))   // drive to a spot...
            .until(() -> !gamepad1.leftStickAtRest()));                 // ...unless the driver moves the stick
}
if (gamepad1.xPressed()) schedule(robot.drive.turnTo(180));             // or just turn
```

### Field-centric needs a heading

Field-centric driving depends on two things:

- `redDriverHeading()` in the robot: the field heading red's drivers face from their station. Blue's is worked out from `fieldSymmetry()`.
- The robot's heading being right. An autonomous sets it from its start pose. A teleop can [restore the auto's pose](between-opmodes.md#passing-values-from-autonomous-to-teleop) or give a `startPose()`. Give the drivers a way to correct the heading too. Point the robot directly away from the drivers and call `robot.drive.resetHeading()`.

Check robot-centric first. If forward, left and turn are right there, they're right in field-centric too, because both read the same three numbers.

### Aiming while driving

`turnPowerTo(heading)` and `turnPowerToward(point)` return the turn that points the robot at a heading or at a point, using Pedro's own tuned heading control. Use one in place of the turn stick:

```java
setDefault(robot.drive.fieldCentric(
        () -> -gamepad1.leftStickY,
        () -> -gamepad1.leftStickX,
        () -> gamepad1.rightBumper
                ? robot.drive.turnPowerToward(robot.goal())   // held: turn to face the goal
                : -gamepad1.rightStickX));                    // otherwise the driver turns
```

They read 0 while a path or a turn is driving the robot.

## Your own drive commands

Every drive command requires `robot.drive`. A command of your own that drives the robot should call `.requires(robot.drive)` too, so it takes turns with the others.

## Reaching Pedro directly

```java
Pose from = robot.fromRed(START), to = robot.fromRed(SCORE);
Path path = Paths.line(from.toPedro(), to.toPedro()).tangent();     // Pedro's own API, in Pedro poses
Command followIt = robot.drive.follow(path);
```

`robot.drive.follow(path)` follows a path built with Pedro's own API. Those paths use Pedro's poses, with headings in radians, so convert with `toPedro()`. Give the path a heading rule, or the command throws when it starts. `robot.drive.follower` is the follower itself, for anything else.

Pedro 3 has no markers along a path. Use `parallel` and `waitUntil`, as in [Doing things along the way](#doing-things-along-the-way).
