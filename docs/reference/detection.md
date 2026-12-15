# Detection

`org.firstinspires.ftc.teamcode.vision.Detection`

One SDK webcam AprilTag detection. Name and ID require metadata. Pose access requires an SDK robot pose.

## Construction and methods

### Constructor

`Detection(AprilTagDetection aprilTagDetection)`

Wraps the supplied SDK detection.

### getRobotPose

`Pose getRobotPose()`

Converts the SDK estimate to [Pose](pose.md) and adds 180° to yaw. Verify this correction at a known field position before relying on it.

### getName

`String getName()`

Returns the tag name from its metadata.

### getId

`int getId()`

Returns the tag ID from its metadata.

### equals

`boolean equals(Object obj)`

Compares detections by tag ID. For a hash-based collection, use `getId()` as the key.

### toString

`String toString()`

Formats the robot's x, y and yaw to two decimals.

## Related pages

[Read webcam AprilTags and color](../guides/webcam.md) · [Class index](README.md) · [Method index](methods.md)
