# LimelightResult

`org.firstinspires.ftc.teamcode.hardware.limelight.LimelightResult`

A single frame from [SmartLimelight3A](smart-limelight3-a.md). Age continues to increase after retrieval. Stale results return empty target lists, pose estimates and Python output. The numeric target fields retain their values.

## Validity and timing

### isValid

`boolean isValid()`

Returns `true` when the SDK reports a target and the frame is fresh.

### isFresh

`boolean isFresh()`

Returns whether the estimated age is within the limit, even if no target was found.

### getAgeMs

`double getAgeMs()`

Estimates elapsed milliseconds since capture from SDK staleness plus capture and targeting latency.

### getCaptureLatencyMs

`double getCaptureLatencyMs()`

Returns camera capture latency in milliseconds.

### getTargetingLatencyMs

`double getTargetingLatencyMs()`

Returns pipeline processing time in milliseconds.

### getParseLatencyMs

`double getParseLatencyMs()`

Returns Control Hub parsing time in milliseconds.

### getFrameTimestamp

`double getFrameTimestamp()`

Returns the camera's monotonic frame timestamp. Compare values from the same camera.

### getPipelineIndex

`int getPipelineIndex()`

Returns the pipeline that produced this frame.

### getPipelineType

`String getPipelineType()`

Returns the frame's pipeline type.

## Primary target

### getTx

`double getTx()`

Returns the horizontal angle from the crosshair in degrees.

### getTy

`double getTy()`

Returns the vertical angle from the crosshair in degrees.

### getTxNoCrosshair

`double getTxNoCrosshair()`

Returns the horizontal angle from the image's principal pixel in degrees.

### getTyNoCrosshair

`double getTyNoCrosshair()`

Returns the vertical angle from the principal pixel in degrees.

### getTa

`double getTa()`

Returns the target area as a percentage of the image.

### getFocusMetric

`double getFocusMetric()`

Returns image sharpness from the focus pipeline.

## Targets and outputs

### getTargets

`List<LimelightTarget> getTargets()`

Returns all positioned targets as [LimelightTarget](limelight-target.md) instances.

### getFiducials

`List<Fiducial> getFiducials()`

Returns the frame's [Fiducial](fiducial.md) list.

### getFiducial

`Optional<Fiducial> getFiducial(int id)`

Returns the first tag with the specified ID or an empty optional.

### getColorTargets

`List<ColorTarget> getColorTargets()`

Returns [ColorTarget](color-target.md) blobs.

### getDetections

`List<NeuralDetection> getDetections()`

`List<NeuralDetection> getDetections(String className)`

Returns [NeuralDetection](neural-detection.md) objects in camera order. The string overload filters by exact label.

### getBarcodes

`List<Barcode> getBarcodes()`

Returns decoded [Barcode](barcode.md) targets.

### getClassifications

`List<NeuralClassification> getClassifications()`

Returns whole-image [NeuralClassification](neural-classification.md) labels.

### getTopClassification

`Optional<NeuralClassification> getTopClassification()`

Returns the highest-confidence label or an empty optional.

### getPythonOutput

`double[] getPythonOutput()`

Returns a copy of the script's numeric output or an empty array when unavailable.

## Field localization

### getBotPoseMT1

`Optional<BotPose> getBotPoseMT1()`

Returns the MegaTag1 [LimelightResult.BotPose](limelight-result-bot-pose.md) for a valid result with at least one tag and an available pose. Otherwise the optional is empty.

### getBotPoseMT2

`Optional<BotPose> getBotPoseMT2()`

Returns the MegaTag2 estimate under the same conditions. Send field yaw every loop via `setRobotYaw`.

## SDK access

### Constructor

`LimelightResult(LLResult result)`

`LimelightResult(LLResult result, double maxAgeMs)`

Wraps an SDK result with a maximum age in milliseconds. `DEFAULT_MAX_AGE_MS` is 250.

### getRaw

`LLResult getRaw()`

Returns the underlying SDK result.

### toString

`String toString()`

Formats a summary of the result.

## Related pages

[Results](../vision.md#results) · [Class index](README.md) · [Method index](methods.md)
