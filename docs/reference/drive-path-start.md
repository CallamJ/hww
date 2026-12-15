# Start for DrivePath

`org.firstinspires.ftc.teamcode.drive.DrivePath.Start`

Configures a path before its first segment. Obtain the builder from [PedroDrive](pedro-drive.md). Specify at most one alliance mapping and one speed limit. A repeated setting throws `IllegalStateException`.

## Methods

### fromRed

`Start fromRed()`

Maps red waypoints, control points, facing points and turn headings to the current alliance. The live starting pose remains unchanged.

### fromBlue

`Start fromBlue()`

Maps the same inputs from blue coordinates.

### maxSpeed

`Start maxSpeed(double inchesPerSecond)`

Limits the entire path to a positive finite speed in inches per second. Requires Foresight. A segment can override the limit.

### lineTo

`DrivePath lineTo(Pose end)`

Starts a [DrivePath](drive-path.md) with a straight segment to the endpoint.

### curveTo

`DrivePath curveTo(Pose end, Pose control, Pose... moreControls)`

Starts a [DrivePath](drive-path.md) with a Bézier segment. Specify the endpoint first, followed by the control points in order of travel.

### curveThrough

`DrivePath curveThrough(Pose first, Pose second, Pose... more)`

Starts a [DrivePath](drive-path.md) with one Bézier through the supplied points. The last point is the endpoint.

### turnTo

`Command turnTo(double headingDegrees)`

Returns a turn command with the selected heading mapping. A preceding `maxSpeed` call makes this operation throw `IllegalStateException`.

## Related pages

[Paths](../driving.md#paths) · [Class index](README.md) · [Method index](methods.md)
