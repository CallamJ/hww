# ColorTarget

`org.firstinspires.ftc.teamcode.hardware.limelight.ColorTarget`

Color blob with image coordinates inherited from [LimelightTarget](limelight-target.md). The available poses depend on camera and pipeline configuration.

## Methods

### getRaw

`LLResultTypes.ColorResult getRaw()`

Returns the corresponding SDK result.

### getTargetPoseCameraSpace

`Pose getTargetPoseCameraSpace()`

Returns the target pose relative to the camera.

### getTargetPoseRobotSpace

`Pose getTargetPoseRobotSpace()`

Returns the target pose relative to the robot.

### getRobotPoseFieldSpace

`Pose getRobotPoseFieldSpace()`

Returns the robot pose in field coordinates.

### getRobotPoseTargetSpace

`Pose getRobotPoseTargetSpace()`

Returns the robot pose relative to the target.

### getCameraPoseTargetSpace

`Pose getCameraPoseTargetSpace()`

Returns the camera pose relative to the target.

### toString

`String toString()`

Formats a summary of the target.

## Related pages

[Targets](../guides/limelight-targets.md#targets) · [Class index](README.md) · [Method index](methods.md)
