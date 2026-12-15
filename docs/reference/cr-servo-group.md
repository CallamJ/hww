# CRServoGroup

`org.firstinspires.ftc.teamcode.hardware.CRServoGroup`

Drives multiple continuous rotation servos on one mechanism. Closed-loop control requires a separate feedback source.

## Methods

### of

`static CRServoGroup of(SmartCRServo first, SmartCRServo... others)`

Creates a group of distinct [SmartCRServo](smart-cr-servo.md) instances. A null or duplicate member throws `IllegalArgumentException`.

### getServos

`List<SmartCRServo> getServos()`

Returns a read-only list of members in the supplied order.

### setPower

`void setPower(double power)`

Applies the same power to every servo. Use only before assigning a control.

### getPower

`double getPower()`

Returns the first servo's power setting.

### positionControl

`PositionControl.Builder positionControl(DoubleSupplier position)`

Creates a [PositionControl.Builder](position-control-builder.md) with the supplied position measurement.

### velocityControl

`VelocityControl.Builder velocityControl(DoubleSupplier velocity)`

Creates a [VelocityControl.Builder](velocity-control-builder.md) with the supplied speed measurement.

## Related pages

[Drive one mechanism with several motors](../guides/multiple-motors.md) · [Class index](README.md) · [Method index](methods.md)
