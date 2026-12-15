# BotPose for LimelightResult

`org.firstinspires.ftc.teamcode.hardware.limelight.LimelightResult.BotPose`

A MegaTag robot pose with uncertainty and tag statistics. Missing standard deviations are `NaN`.

## Methods

### getPose

`Pose getPose()`

Returns the field [Pose](pose.md) in inches and degrees.

### getStddevX

`double getStddevX()`

Returns the x standard deviation in inches.

### getStddevY

`double getStddevY()`

Returns the y standard deviation in inches.

### getStddevZ

`double getStddevZ()`

Returns the z standard deviation in inches.

### getStddevRoll

`double getStddevRoll()`

Returns the roll standard deviation in degrees.

### getStddevPitch

`double getStddevPitch()`

Returns the pitch standard deviation in degrees.

### getStddevYaw

`double getStddevYaw()`

Returns the yaw standard deviation in degrees.

### getTagCount

`int getTagCount()`

Returns the number of tags used.

### getTagSpan

`double getTagSpan()`

Returns separation of the two most distant tags in inches.

### getAverageTagDistance

`double getAverageTagDistance()`

Returns mean camera-to-tag distance in inches.

### getAverageTagArea

`double getAverageTagArea()`

Returns average tag area as a percentage of the image.

### toString

`String toString()`

Formats pose, tag count and average distance.

## Related pages

[The robot's position from AprilTags](../guides/limelight-targets.md#the-robots-position-from-apriltags) · [Class index](README.md) · [Method index](methods.md)
