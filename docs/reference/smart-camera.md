# SmartCamera

`org.firstinspires.ftc.teamcode.hardware.SmartCamera`

A camera from `hardware.camera(name, pose)`. The mounting pose uses SDK camera axes. HWW subtracts 90° from the supplied pitch so zero input represents a level camera.

## Mounting and analysis

### getPose

`Pose getPose()`

Returns the camera's mounting [Pose](pose.md) with the pitch correction applied.

### getPosition

`Position getPosition()`

Returns the camera's SDK position on the robot.

### getAngles

`YawPitchRollAngles getAngles()`

Returns the adjusted SDK yaw, pitch and roll.

### asColorSensor

`SmartCameraColorSensor asColorSensor()`

`SmartCameraColorSensor asColorSensor(ImageRegion roi)`

Starts a vision portal on first use and returns a [SmartCameraColorSensor](smart-camera-color-sensor.md). The default region covers the center. Later calls without arguments reuse the sensor. An explicit region must be the original region object or the call throws `IllegalStateException`.

### getResolution

`Size getResolution()`

Returns the camera's default YUY2 image size.

## SDK access

### getRaw

`CameraName getRaw()`

Returns the SDK `CameraName`.

### isWebcam

`boolean isWebcam()`

Returns whether the name identifies a webcam.

### isCameraDirection

`boolean isCameraDirection()`

Returns whether it identifies a built-in phone camera.

### isSwitchable

`boolean isSwitchable()`

Returns whether it names a switchable camera.

### isUnknown

`boolean isUnknown()`

Returns whether the camera name is indeterminate.

### asyncRequestCameraPermission

`void asyncRequestCameraPermission(Context context, Deadline deadline, Continuation<? extends Consumer<Boolean>> continuation)`

Requests camera access and delivers the boolean result to the continuation.

### requestCameraPermission

`boolean requestCameraPermission(Deadline deadline)`

Waits up to the deadline for the SDK permission result.

### getCameraCharacteristics

`CameraCharacteristics getCameraCharacteristics()`

Returns SDK camera properties or an empty set of properties on error.

## Related pages

[Read webcam AprilTags and color](../guides/webcam.md) · [Class index](README.md) · [Method index](methods.md)
