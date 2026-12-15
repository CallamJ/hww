# Read Limelight results

HWW supports [Limelight 3A](reference/smart-limelight3-a.md) and [USB webcams](guides/webcam.md). A Limelight processes images on the camera. HWW polls for results and caches a frame for each opmode loop.

## Limelight

### Getting one

Choose **one** of the three lookup methods during initialization. Polling starts automatically. The final line selects a pipeline on the first example device.

```java
SmartLimelight3A limelight = hardware.limelight("limelight");    // by robot configuration name
SmartLimelight3A usb = hardware.limelight();                     // or the one plugged in over USB, no configuration
SmartLimelight3A byAddress = hardware.limelightAt("172.29.0.1"); // or by address

limelight.switchPipeline(0);     // Queues a background request.
```

| Lookup | Behavior |
| --- | --- |
| `hardware.limelight(name)` | Requires a matching entry in the active robot configuration. An unknown name throws. |
| `hardware.limelight()` | Discovers one USB camera. Multiple connected cameras at lookup cause an exception. A second camera discovered later produces a warning and empty results. |
| `hardware.limelightAt(address)` | Selects a specific camera by address. Use a separate address for each camera. |

Lookup returns without waiting for camera startup. An unavailable camera produces an empty result. [switchPipeline](reference/smart-limelight3-a.md#switchpipeline) runs in the background and retries after a camera reboot. Check `getPipelineIndex()` on the result to confirm the active pipeline.

### Results

```java
LimelightResult result = limelight.getResult();      // Always returns a result.
if (result.isValid()) {                              // a target was found, and the frame is fresh
    double tx = result.getTx();                      // degrees left or right of the crosshair
    double ty = result.getTy();
    double area = result.getTa();                    // percent of the image
}
```

[getResult](reference/smart-limelight3-a.md#getresult) returns the same non-null result throughout a loop. The same camera frame can span several loops.

| Check | Meaning |
| --- | --- |
| [isFresh()](reference/limelight-result.md#isfresh) | The estimated image age is within the limit, even if the pipeline found no target. |
| [isValid()](reference/limelight-result.md#isvalid) | The frame is fresh and the SDK reports a target. |
| `getAgeMs()` | Estimated milliseconds since image capture |

The default age limit is 250 ms. Change it with `setMaxResultAgeMs(...)`. A stale result returns empty lists, pose estimates and Python output. **Check validity before reading angles or area.** `getTx()`, `getTy()` and `getTa()` retain the last frame's numeric values.

### Targets

```java
for (LimelightTarget target : result.getTargets()) { }               // whatever the pipeline found
for (Fiducial tag : result.getFiducials()) {                         // AprilTags
    int id = tag.getId();
    Pose tagFromRobot = tag.getTargetPoseRobotSpace();
}
Optional<Fiducial> goalTag = result.getFiducial(20);                 // one tag by ID, if it's in view
for (NeuralDetection sample : result.getDetections("sample")) { }    // neural detections by label
```

| Pipeline | Access | Result |
| --- | --- | --- |
| Any positioned target | `getTargets()` | [LimelightTarget](reference/limelight-target.md) with angles, pixel coordinates, area and corners |
| AprilTag | `getFiducials()`, `getFiducial(id)` | [Fiducial](reference/fiducial.md) |
| Color | `getColorTargets()` | [ColorTarget](reference/color-target.md) |
| Neural detector | `getDetections()`, `getDetections(label)` | [NeuralDetection](reference/neural-detection.md) |
| Neural classifier | `getClassifications()`, `getTopClassification()` | [NeuralClassification](reference/neural-classification.md) for the entire image |
| Barcode | `getBarcodes()` | [Barcode](reference/barcode.md) |
| Python | `getPythonOutput()` | Numeric array published by the script |

### The robot's position from AprilTags

Configure the field map and camera mounting position on the Limelight. For MegaTag2, initialize the robot in the same field frame and send the current heading every loop. MegaTag1 works without that input.

```java
limelight.setRobotYaw(robot.getPose());      // Send the current heading each loop.
result.getBotPoseMT2().ifPresent(estimate -> {
    Pose fieldPose = estimate.getPose();     // inches and degrees
    int tags = estimate.getTagCount();       // Number of tags used for this estimate.
    display.put("Limelight pose", fieldPose);
});
```

[getBotPoseMT2](reference/limelight-result.md#getbotposemt2) and [getBotPoseMT1](reference/limelight-result.md#getbotposemt1) return optional estimates. Inspect the [tag count, span, distance and uncertainty](reference/limelight-result-bot-pose.md) before using a measurement. HWW poses use inches and degrees. The Limelight tilt convention still needs verification against HWW's pitch and roll axes.

### New frames and connection

```java
if (limelight.isNewFrame()) { }              // this loop's result is a frame the last loop didn't have
if (!limelight.isConnected()) { }            // nothing has arrived in the last 250 ms
```

Use `isNewFrame()` to avoid processing an image twice. `isConnected()` checks receipt within 250 ms independently of the configured freshness limit.

### Calls that take time

[Network calls](reference/smart-limelight3-a.md#blocking-network-calls) such as `reloadPipeline()`, `captureSnapshot(...)`, uploads and `fetchStatus()` block for a response. Keep them out of loop code. `waitUntilConnected(timeout, unit)` also blocks and is intended for diagnostics.

## Webcam AprilTags

The [webcam guide](guides/webcam.md) covers mounting coordinates, AprilTag poses, multiple cameras and color sensing.
