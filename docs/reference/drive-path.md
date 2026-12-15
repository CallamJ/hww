# DrivePath

`org.firstinspires.ftc.teamcode.drive.DrivePath`

A reusable [Command](command.md) and path builder returned by [PedroDrive](pedro-drive.md). Each run starts from the live pose. Finish building the path before its first start. Later edits throw `IllegalStateException`.

## Segments

### lineTo

`DrivePath lineTo(Pose end)`

Adds a straight segment to the endpoint.

### curveTo

`DrivePath curveTo(Pose end, Pose control, Pose... moreControls)`

Adds a Bézier segment. Specify the endpoint first, followed by the control points in order of travel.

### curveThrough

`DrivePath curveThrough(Pose first, Pose second, Pose... more)`

Adds one Bézier through the supplied points. The last point is the endpoint.

Each segment after the first starts at the preceding endpoint. A segment shorter than 0.5 inches after the first throws `IllegalArgumentException` during construction.

## Heading and speed

By default the heading interpolates to the waypoint heading along the shorter arc. Each heading method applies to the most recent segment. Specifying two heading rules for one segment throws `IllegalStateException`.

### tangent

`DrivePath tangent()`

Faces along the direction of travel.

### backwards

`DrivePath backwards()`

Faces opposite the direction of travel.

### keepHeading

`DrivePath keepHeading()`

Retains the segment's starting heading.

### facing

`DrivePath facing(Pose point)`

Turns toward the given field point as the robot moves.

### turnWithin

`DrivePath turnWithin(double fraction)`

Completes linear heading interpolation by the specified fraction of the segment's curve parameter. Requires a value greater than zero and at most 1.

### maxSpeed

`DrivePath maxSpeed(double inchesPerSecond)`

Overrides the path speed limit on the last segment. Specify a positive finite value in inches per second once per segment. Requires Foresight.

## Execution

### start

`void start()`

Builds a compound path from the live pose and skips leading segments shorter than 0.5 inches. If none remain, the robot turns in place.

### isDone

`boolean isDone()`

Returns whether the follower has finished, or the in-place turn has met its completion conditions.

### end

`void end(boolean interrupted)`

Holds the current pose if interrupted.

### requirements

`Set<Object> requirements()`

Returns the owning `robot.drive` as the sole requirement.

### toString

`String toString()`

Describes the segments in order.

## Related pages

[Paths](../driving.md#paths) · [Class index](README.md) · [Method index](methods.md)
