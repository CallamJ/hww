# LimelightTarget

`org.firstinspires.ftc.teamcode.hardware.limelight.LimelightTarget`

Base for positioned targets in [LimelightResult](limelight-result.md). A whole-image classification has no target coordinates.

## Methods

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

### getXPixels

`double getXPixels()`

Returns the horizontal pixel coordinate.

### getYPixels

`double getYPixels()`

Returns the vertical pixel coordinate.

### getCorners

`List<PixelPoint> getCorners()`

Returns a list of [PixelPoint](pixel-point.md) corners.

## Related pages

[Targets](../guides/limelight-targets.md#targets) · [Class index](README.md) · [Method index](methods.md)
