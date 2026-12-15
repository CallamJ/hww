# PedroDrive

`org.firstinspires.ftc.teamcode.drive.PedroDrive`

The public `drive` on a [PedroRobot](pedro-robot.md). All drive commands require this object. The public `follower` field exposes Pedro's follower directly.

## Paths

### lineTo

`DrivePath lineTo(Pose end)`

Starts a [DrivePath](drive-path.md) with a straight segment to the endpoint.

### curveTo

`DrivePath curveTo(Pose end, Pose control, Pose... moreControls)`

Starts a [DrivePath](drive-path.md) with a Bézier segment. Specify the endpoint first, followed by the control points in order of travel.

### curveThrough

`DrivePath curveThrough(Pose first, Pose second, Pose... more)`

Starts a [DrivePath](drive-path.md) with one Bézier through the supplied points. The last point is the endpoint.

### fromRed

`DrivePath.Start fromRed()`

Returns a [DrivePath.Start](drive-path-start.md) that maps red coordinates to the current alliance.

### fromBlue

`DrivePath.Start fromBlue()`

Returns a [DrivePath.Start](drive-path-start.md) that maps blue coordinates to the current alliance.

### maxSpeed

`DrivePath.Start maxSpeed(double inchesPerSecond)`

Sets a default speed limit in inches per second for the entire path. Requires Foresight. Use a segment's own limit to override it.

### turnTo

`Command turnTo(double headingDegrees)`

Returns a command that holds the current position and turns to an absolute field heading in degrees. Completion requires error within 2° and speed below 10°/s, or a stalled turn for 0.5 s.

### follow

`Command follow(Path path)`

Returns a command that starts an existing Pedro path and finishes when the follower reports idle. Interruption holds the current pose.

## Driver control

### fieldCentric

`TeleOpDrive fieldCentric(DoubleSupplier forward, DoubleSupplier left, DoubleSupplier counterClockwise)`

Returns a [TeleOpDrive](tele-op-drive.md) that rotates the inputs by driver heading minus robot heading. Requires the robot's symmetry and red driver heading. The three suppliers return values from −1 to 1.

### robotCentric

`TeleOpDrive robotCentric(DoubleSupplier forward, DoubleSupplier left, DoubleSupplier counterClockwise)`

Returns a [TeleOpDrive](tele-op-drive.md) with forward, left and counter-clockwise input relative to the robot. Each supplier returns a value from −1 to 1.

### turnPowerTo

`double turnPowerTo(double headingDegrees)`

Computes counter-clockwise turn power from Foresight's heading feedback, braking prediction and static feedforward. The result is clipped to ±1 and is zero during path following or holding. A pause over 0.1 s resets feedback.

### turnPowerToward

`double turnPowerToward(Pose point)`

Computes turn power for the field bearing to a point. Returns zero within 0.5 inches. The point's heading has no effect.

### resetHeading

`void resetHeading()`

Sets the follower's heading to the current alliance's driver heading. Preserves x and y.

## Construction

### Constructor

`PedroDrive(Follower follower, Robot robot)`

Associates a follower with the robot's field settings. A `PedroRobot` constructs this object automatically.

## Related pages

[Drive and follow paths](../driving.md) · [Class index](README.md) · [Method index](methods.md)
