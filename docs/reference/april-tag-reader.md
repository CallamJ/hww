# AprilTagReader

`dev.cjomaa.hww.vision.AprilTagReader`

Reads single tags and clusters from the SDK webcam processor.

## Construction and methods

### Constructor

`AprilTagReader(SmartCamera camera)`

Sets up the AprilTag processor and vision portal using the camera's mounting information.

### getFirstPose

`Optional<Pose> getFirstPose()`

Returns the first available single-tag field pose. Skips clusters and detections without a pose. Returns an empty optional if none qualify.

### getDetections

`List<Detection> getDetections()`

Returns the current SDK detections wrapped as [Detection](detection.md) objects.

### hasDetections

`boolean hasDetections()`

Returns whether the processor currently reports any detections. A detection can lack a usable field pose.

## Related pages

[Read webcam AprilTags and color](../guides/webcam.md) · [Class index](README.md) · [Method index](methods.md)
