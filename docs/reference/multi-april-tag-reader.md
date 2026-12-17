# MultiAprilTagReader

`dev.cjomaa.hww.vision.MultiAprilTagReader`

Reads several webcams in the supplied order. Camera indices start at zero. Test simultaneous camera operation on the robot before relying on the preview.

## Construction and methods

### Constructor

`MultiAprilTagReader(List<SmartCamera> cameras)`

`MultiAprilTagReader(SmartCamera... cameras)`

Creates a processor and vision portal for each supplied camera.

### getAllUniqueDetections

`List<Detection> getAllUniqueDetections()`

Keeps the first [detection](detection.md) of each single tag ID and each cluster name in camera order.

### getFirstPose

`Optional<Pose> getFirstPose()`

`Optional<Pose> getFirstPose(int cameraNum)`

Returns the first available single-tag field pose in camera order or on the specified camera. Returns an empty optional for an invalid camera index or no usable pose.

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
