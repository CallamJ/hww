# Read webcam AprilTags and color

Use [SmartCamera](../reference/smart-camera.md) with an SDK webcam. Configure the camera and processor once at INIT. Read detections during loop updates.

## Set the mounting pose

```java
Pose cameraOnRobot = new Pose(0, 6, 8, 0, 0, 0);     // x, y, z in inches followed by yaw, pitch and roll in degrees
SmartCamera camera = hardware.camera("Webcam 1", cameraOnRobot);
AprilTagReader tags = new AprilTagReader(camera);

for (Detection tag : tags.getDetections()) {
    if (tag.isCluster()) {
        String target = tag.getName();
    } else {
        int id = tag.getId();
    }
}
Optional<Pose> firstPose = tags.getFirstPose();
```

The first three lines configure the reader. The remaining lines illustrate per-loop access. The SDK's camera mounting axes differ from the robot axes used by [Pose](../poses.md). In the mounting pose, x points right, y forward and z up. For a forward-facing camera yaw is zero. HWW subtracts 90° from pitch before passing the pose to the processor, so zero input pitch describes a level camera.

## Identify a target

The SDK can report several AprilTags as one cluster. Single tags have numeric IDs. Clusters use names and all return `-1` from `getId()`. For aiming, `tag.getRaw().ftcPose` gives the target pose relative to the camera when available.

## Check a field pose

**BIOBUZZ clusters move.** Their position cannot establish the robot’s absolute field position. [FIRST’s SDK 12 release notes](https://github.com/FIRST-Tech-Challenge/FtcRobotController/blob/v12.0/README.md#version-120-20260907-090034) describe the current tag library.

[AprilTagReader.getFirstPose](../reference/april-tag-reader.md#getfirstpose) skips clusters and tags without a robot pose. It returns an empty optional if none qualify. For a particular detection, check [hasFieldPose()](../reference/detection.md#hasfieldpose) before calling `getRobotPose()`.

[Detection.getRobotPose](../reference/detection.md#getrobotpose) converts the SDK estimate to inches and degrees and adds 180° to yaw. This correction still needs verification on a robot. Compare a known position and heading before using the result for localization.

## Multiple webcams

[MultiAprilTagReader](../reference/multi-april-tag-reader.md) reads cameras in the supplied order. Verify preview support on your robot. The implementation records an unresolved multi-camera preview problem. `getAllUniqueDetections()` keeps the first observation of each tag ID or cluster name.

## Read a color

For color detection, use a camera configured for the color processor. The first call starts a vision portal.

```java
Hsv color = camera.asColorSensor().getHsv();         // the main color in the middle of the image
```

[asColorSensor](../reference/smart-camera.md#ascolorsensor) defaults to the center region. Supply `asColorSensor(region)` on the first call for a custom region. The sensor returns [filtered HSV](../reference/smart-camera-color-sensor.md#gethsv) and can also supply RGB, OpenCV HSV and YCrCb.
