# Read webcam AprilTags and color

Use [SmartCamera](../reference/smart-camera.md) with an SDK webcam. Configure the camera and processor once at INIT. Read detections during loop updates.

## Set the mounting pose

```java
Pose cameraOnRobot = new Pose(0, 6, 8, 0, 0, 0);     // x, y, z in inches followed by yaw, pitch and roll in degrees
SmartCamera camera = hardware.camera("Webcam 1", cameraOnRobot);
AprilTagReader tags = new AprilTagReader(camera);

for (Detection tag : tags.getDetections()) {
    int id = tag.getId();
    Pose robotOnField = tag.getRobotPose();
}
Optional<Pose> firstPose = tags.getFirstPose();      // the robot's pose from the first tag seen, if any
```

The first three lines configure the reader. The remaining lines illustrate per-loop access. The SDK's camera mounting axes differ from the robot axes used by [Pose](../poses.md). In the mounting pose, x points right, y forward and z up. For a forward-facing camera yaw is zero. HWW subtracts 90° from pitch before passing the pose to the processor, so zero input pitch describes a level camera.

## Check a field pose

[AprilTagReader.getFirstPose](../reference/april-tag-reader.md#getfirstpose) returns an empty optional when no tag is detected. A visible tag can still lack SDK library metadata or a usable robot pose. Name and ID access require metadata. A missing robot pose can cause `getRobotPose()` or `getFirstPose()` to throw.

[Detection.getRobotPose](../reference/detection.md#getrobotpose) converts the SDK estimate to inches and degrees and adds 180° to yaw. This correction still needs verification on a robot. Compare a known position and heading before using the result for localization.

## Multiple webcams

[MultiAprilTagReader](../reference/multi-april-tag-reader.md) reads cameras in the supplied order. Verify preview support on your robot. The implementation records an unresolved multi-camera preview problem. If a tag can appear in two views, group results by ID before counting unique tags.

## Read a color

For color detection, use a camera configured for the color processor. The first call starts a vision portal.

```java
Hsv color = camera.asColorSensor().getHsv();         // the main color in the middle of the image
```

[asColorSensor](../reference/smart-camera.md#ascolorsensor) defaults to the center region. Supply `asColorSensor(region)` on the first call for a custom region. The sensor returns [filtered HSV](../reference/smart-camera-color-sensor.md#gethsv) and can also supply RGB, OpenCV HSV and YCrCb.
