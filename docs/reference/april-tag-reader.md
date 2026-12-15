# AprilTagReader

`org.firstinspires.ftc.teamcode.vision.AprilTagReader`

Wraps SDK webcam AprilTag detections. The field library must contain the visible tags. Unknown metadata or a missing SDK pose can cause a null pointer exception during pose lookup.

## Construction and methods

### Constructor

`AprilTagReader(SmartCamera camera)`

Sets up the AprilTag processor and vision portal using the camera's mounting information.

### getFirstPose

`Optional<Pose> getFirstPose()`

Returns the robot field pose from the first detection. Returns an empty optional for no detections.

### getDetections

`List<Detection> getDetections()`

Returns the current SDK detections wrapped as [Detection](detection.md) objects.

### hasDetections

`boolean hasDetections()`

Returns whether the processor currently reports any detections. A detection can lack a usable field pose.

## Related pages

[Read webcam AprilTags and color](../guides/webcam.md) · [Class index](README.md) · [Method index](methods.md)
