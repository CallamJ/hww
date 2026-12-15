# Read Limelight targets and AprilTag poses

Read [the camera result](../vision.md#results) in the active loop. Use `getFiducial(id)` to find one tag or `getFiducials()` to iterate over all visible tags.

## Targets

```java
LimelightResult result = limelight.getResult();
for (Fiducial tag : result.getFiducials()) {
    int id = tag.getId();
    Pose tagFromRobot = tag.getTargetPoseRobotSpace();
}
Optional<Fiducial> goalTag = result.getFiducial(20);
```

<details markdown="1">
<summary>Pipeline methods by type</summary>

| Pipeline | Access | Result |
| --- | --- | --- |
| Any positioned target | `getTargets()` | [LimelightTarget](../reference/limelight-target.md) with angles, pixel coordinates, area and corners |
| AprilTag | `getFiducials()`, `getFiducial(id)` | [Fiducial](../reference/fiducial.md) |
| Color | `getColorTargets()` | [ColorTarget](../reference/color-target.md) |
| Neural detector | `getDetections()`, `getDetections(label)` | [NeuralDetection](../reference/neural-detection.md) |
| Neural classifier | `getClassifications()`, `getTopClassification()` | [NeuralClassification](../reference/neural-classification.md) for the entire image |
| Barcode | `getBarcodes()` | [Barcode](../reference/barcode.md) |
| Python | `getPythonOutput()` | Numeric array published by the script |

</details>

## The robot's position from AprilTags

Configure the field map and camera mounting position on the Limelight. For MegaTag2, initialize the robot in the same field frame and send the current heading every loop. MegaTag1 works without that input.

```java
limelight.setRobotYaw(robot.getPose());
result.getBotPoseMT2().ifPresent(estimate -> {
    Pose fieldPose = estimate.getPose();     // inches and degrees
    int tags = estimate.getTagCount();
    display.put("Limelight pose", fieldPose);
});
```

[getBotPoseMT2](../reference/limelight-result.md#getbotposemt2) and [getBotPoseMT1](../reference/limelight-result.md#getbotposemt1) return optional estimates. Inspect the [tag count, span, distance and uncertainty](../reference/limelight-result-bot-pose.md) before using a measurement. HWW poses use inches and degrees. The Limelight tilt convention still needs verification against HWW's pitch and roll axes.
