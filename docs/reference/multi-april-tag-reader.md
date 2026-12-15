# MultiAprilTagReader

`org.firstinspires.ftc.teamcode.vision.MultiAprilTagReader`

Reads several webcams in the supplied order. Camera indices start at zero. Test simultaneous camera operation on the robot before relying on the preview.

## Construction and methods

### Constructor

`MultiAprilTagReader(List<SmartCamera> cameras)`

`MultiAprilTagReader(SmartCamera... cameras)`

Creates a processor and vision portal for each supplied camera.

### getAllUniqueDetections

`List<Detection> getAllUniqueDetections()`

Collects detections in camera order and applies Java stream `distinct()`. [Detection](detection.md) compares IDs but lacks a matching `hashCode()`. Repeated IDs can remain. Group by `getId()` if uniqueness matters.

### getFirstPose

`Optional<Pose> getFirstPose()`

`Optional<Pose> getFirstPose(int cameraNum)`

Returns the first detection's robot pose across all cameras or on the specified camera. No detection yields an empty optional. The first tag must have a usable pose.

### getDetections

`List<Detection> getDetections(int cameraNum)`

Returns the selected camera's current detections.

### getPortals

`List<VisionPortal> getPortals()`

Returns the vision portals in camera order.

### getProcessors

`List<AprilTagProcessor> getProcessors()`

Returns the AprilTag processors in camera order.

## Related pages

[Read webcam AprilTags and color](../guides/webcam.md) · [Class index](README.md) · [Method index](methods.md)
