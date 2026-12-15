# SmartLimelight3A

`org.firstinspires.ftc.teamcode.hardware.SmartLimelight3A`

Obtained through [Hardware](hardware.md). Polling starts automatically. A disconnected camera still supplies an empty [LimelightResult](limelight-result.md). Pipeline selection, yaw and Python input updates run in the background.

## Results

### getResult

`LimelightResult getResult()`

Returns this loop's result. The same object can remain current across loops. Check `isValid()` before reading target angles.

### isNewFrame

`boolean isNewFrame()`

Returns whether this loop has a frame that the preceding loop did not have.

### setMaxResultAgeMs

`void setMaxResultAgeMs(double maxAgeMs)`

Sets the freshness limit in milliseconds. The default is 250. Nonpositive values and `NaN` throw `IllegalArgumentException`.

### switchPipeline

`void switchPipeline(int index)`

Selects pipeline 0–9. HWW retries while the camera reports another pipeline, including after a reboot. Out-of-range indices throw `IllegalArgumentException`.

### getRequestedPipeline

`int getRequestedPipeline()`

Returns the last requested index, or −1 before a request. Check `getResult().getPipelineIndex()` for the actual frame.

## Per-loop inputs

### setRobotYaw

`void setRobotYaw(double yawDegrees)`

`void setRobotYaw(Pose robotPose)`

Queues the latest field heading in degrees for MegaTag2. The pose overload uses yaw. Match the camera's field map.

### getTimeSinceRobotYawSentMs

`long getTimeSinceRobotYawSentMs()`

Returns milliseconds since successful delivery, or `Long.MAX_VALUE` before the first success.

### setPythonInputs

`void setPythonInputs(double... inputs)`

Queues a copy of 1–32 numbers for SnapScript. An invalid count throws `IllegalArgumentException`.

### getTimeSincePythonInputsSentMs

`long getTimeSincePythonInputsSentMs()`

Returns milliseconds since successful delivery, or `Long.MAX_VALUE` before the first success.

## Connection and polling

### getRaw

`Limelight3A getRaw()`

Returns the SDK device or `null` before USB discovery succeeds.

### isConnected

`boolean isConnected()`

Returns whether the SDK received a result within the last 250 ms.

### getTimeSinceLastResultMs

`long getTimeSinceLastResultMs()`

Returns elapsed milliseconds since the last SDK result, or `Long.MAX_VALUE` before discovery.

### waitUntilConnected

`boolean waitUntilConnected(long timeout, TimeUnit unit)`

Blocks until connected or the timeout expires. Returns `false` on timeout. An interrupted wait throws `CancellationException`.

### isRunning

`boolean isRunning()`

Returns whether the SDK is polling.

### start

`void start()`

Resumes polling after a pause or stop.

### pause

`void pause()`

Suspends polling until restarted.

### stop

`void stop()`

Stops SDK polling. Use `start()` to resume.

### setPollRateHz

`void setPollRateHz(int rateHz)`

Clips the polling frequency to 1–250 Hz and restarts active polling. The default is 100 Hz.

## Blocking network calls

These methods wait for a network response. Keep them out of loop code. Boolean operations return `false` when the camera is unavailable.

### reloadPipeline

`boolean reloadPipeline()`

Reloads the current pipeline and reports acceptance.

### captureSnapshot

`boolean captureSnapshot(String snapshotName)`

Saves the current image on the camera under the specified name.

### deleteSnapshot

`boolean deleteSnapshot(String snapshotName)`

Deletes the named camera snapshot.

### deleteAllSnapshots

`boolean deleteAllSnapshots()`

Deletes all saved snapshots on this camera.

### uploadPipeline

`boolean uploadPipeline(String pipelineJson)`

`boolean uploadPipeline(String pipelineJson, int index)`

Uploads exported pipeline JSON, optionally to a specified slot.

### uploadFieldMap

`boolean uploadFieldMap(LLFieldMap fieldMap)`

`boolean uploadFieldMap(LLFieldMap fieldMap, int index)`

Uploads a field map, optionally to a specified slot.

### uploadPython

`boolean uploadPython(String pythonCode)`

`boolean uploadPython(String pythonCode, int index)`

Uploads Python code, optionally to a specified slot.

### fetchStatus

`LLStatus fetchStatus()`

Fetches frame rate, CPU load, temperature and pipeline. Returns an empty SDK status before discovery.

### fetchCalibration

`LLResultTypes.CalibrationResult fetchCalibration(CalibrationSource source)`

Fetches calibration from the selected `CalibrationSource` (`DEFAULT`, `FILE`, `EEPROM` or `LATEST`). Returns an empty SDK result before discovery.

## Related pages

[Read Limelight results](../vision.md) · [Class index](README.md) · [Method index](methods.md)
