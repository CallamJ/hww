# Pose

`org.firstinspires.ftc.teamcode.utilities.Pose`

Immutable position and orientation in inches and degrees. Unit overloads use the SDK's `DistanceUnit` and `AngleUnit` from `org.firstinspires.ftc.robotcore.external.navigation`.

## Construction

### Constructor

`Pose(double xInches, double yInches, double headingDegrees)`

`Pose(double xInches, double yInches, double zInches, double yawDegrees, double pitchDegrees, double rollDegrees)`

`Pose(double xInches, double yInches)`

Creates a pose from x and y with optional heading, or from six components. Omitted components are zero.

### of

`static Pose of(DistanceUnit distanceUnit, double x, double y, AngleUnit angleUnit, double heading)`

`static Pose of(DistanceUnit distanceUnit, double x, double y, double z, AngleUnit angleUnit, double yaw, double pitch, double roll)`

Converts the supplied coordinates and angles from the specified units.

### from

`static Pose from(Pose2D navPose)`

`static Pose from(Pose3D navPose3D)`

Converts an SDK pose without adding any heading offset.

### fromPedro

`static Pose fromPedro(com.pedropathing.math.Pose pedroPose)`

Keeps Pedro's axes, origin and inch coordinates and converts the heading from radians.

## Coordinates

### x

`double x()`

`double x(DistanceUnit unit)`

Returns the x coordinate in inches or the requested unit.

### y

`double y()`

`double y(DistanceUnit unit)`

Returns the y coordinate in inches or the requested unit.

### z

`double z()`

`double z(DistanceUnit unit)`

Returns the z coordinate in inches or the requested unit.

### yaw

`double yaw()`

`double yaw(AngleUnit unit)`

Returns the yaw angle in degrees or the requested unit.

### heading

`double heading()`

`double heading(AngleUnit unit)`

Returns yaw as the field heading in degrees or the requested unit.

### pitch

`double pitch()`

`double pitch(AngleUnit unit)`

Returns the pitch angle in degrees or the requested unit.

### roll

`double roll()`

`double roll(AngleUnit unit)`

Returns the roll angle in degrees or the requested unit.

## Offsets and frames

### withOffset

`Pose withOffset(double xOffsetInches, double yOffsetInches, double zOffsetInches, double yawOffsetDegrees, double pitchOffsetDegrees, double rollOffsetDegrees)`

Adds each component to the corresponding coordinate or angle. The translational offset uses the parent axes.

### plusX

`Pose plusX(double xOffsetInches)`

Returns a new pose with the offset in inches added along the parent x axis.

### plusY

`Pose plusY(double yOffsetInches)`

Returns a new pose with the offset in inches added along the parent y axis.

### plusZ

`Pose plusZ(double zOffsetInches)`

Returns a new pose with the offset in inches added along the parent z axis.

### plusYaw

`Pose plusYaw(double yawOffsetDegrees)`

Returns a new pose with the offset in degrees added to yaw.

### plusPitch

`Pose plusPitch(double pitchOffsetDegrees)`

Returns a new pose with the offset in degrees added to pitch.

### plusRoll

`Pose plusRoll(double rollOffsetDegrees)`

Returns a new pose with the offset in degrees added to roll.

### transformBy

`Pose transformBy(Pose offset)`

Applies a pose expressed in this pose's local frame. The translation rotates with this pose.

### relativeTo

`Pose relativeTo(Pose origin)`

Expresses this pose in the coordinate frame of `origin`.

### flatten

`Pose flatten()`

Preserves x, y and heading and sets z, pitch and roll to zero.

## Distances and angles

### distanceTo

`double distanceTo(Pose otherPose)`

Returns straight-line distance in three dimensions, in inches.

### distanceTo2D

`double distanceTo2D(Pose otherPose)`

Returns distance in the x-y plane, in inches.

### angleTo

`double angleTo(Pose otherPose)`

Returns the field direction to the other position, counter-clockwise from positive x in degrees.

### bearingTo

`double bearingTo(Pose otherPose)`

Returns the signed turn in degrees needed to face the other position.

### headingDifferenceTo

`double headingDifferenceTo(Pose otherPose)`

Returns the signed turn in degrees needed to match the other heading.

## Conversions

### toPedro

`com.pedropathing.math.Pose toPedro()`

Returns a planar Pedro pose with heading in radians and coordinates in inches.

### toPose2D

`Pose2D toPose2D()`

Returns an SDK planar pose with x, y and heading.

### toPose3D

`Pose3D toPose3D()`

Returns an SDK pose with all six components.

### getPosition

`Position getPosition()`

Returns the SDK position in inches.

### getAngles

`YawPitchRollAngles getAngles()`

Returns the SDK orientation in degrees.

### getAcquisitionTime

`long getAcquisitionTime()`

Returns the sample time on the `System.nanoTime()` clock or zero when unavailable.

## Comparison and display

### equals

`boolean equals(Object obj)`

Compares the six stored coordinate and angle values exactly. Acquisition time is excluded.

### hashCode

`int hashCode()`

Computes a hash from those same six values.

### toString

`String toString()`

Formats planar poses as x, y and heading, and other poses with six components, to one decimal place.

## Related pages

[Poses and field coordinates](../poses.md) · [Class index](README.md) · [Method index](methods.md)
