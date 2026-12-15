# MotorGroup

`org.firstinspires.ftc.teamcode.hardware.MotorGroup`

Drives several motors on one mechanism. All receive the same logical power. Set each motor's direction before building a control.

## Members and measurements

### of

`static MotorGroup of(SmartMotor first, SmartMotor... others)`

Creates a group, including across hubs. A null or duplicate motor throws `IllegalArgumentException`.

### averaged

`MotorGroup averaged()`

Returns a group using the arithmetic mean of the members' signed positions and velocities. Use equal encoder scales and aligned zeros.

### isAveraged

`boolean isAveraged()`

Returns whether measurements use all members.

### getMotors

`List<SmartMotor> getMotors()`

Returns the read-only ordered list of [SmartMotor](smart-motor.md) instances.

### getPosition

`double getPosition()`

Returns ticks from the first motor or the group average.

### getVelocity

`double getVelocity()`

Returns ticks per second from the first motor or the group average.

## Output and controls

### setPower

`void setPower(double power)`

Sets every motor's power. Use only for a group without an assigned control.

### getPower

`double getPower()`

Returns the first motor's power setting.

### setBrake

`void setBrake(boolean brake)`

Enables or disables electrical braking at zero power on every member.

### positionControl

`PositionControl.Builder positionControl()`

`PositionControl.Builder positionControl(DoubleSupplier position)`

Starts a [PositionControl.Builder](position-control-builder.md) using the group reading or the supplied position source. Building claims all members together.

### velocityControl

`VelocityControl.Builder velocityControl()`

`VelocityControl.Builder velocityControl(DoubleSupplier velocity)`

Starts a [VelocityControl.Builder](velocity-control-builder.md) using group speed or the supplied speed source. Building claims all members together.

## Related pages

[Drive one mechanism with several motors](../guides/multiple-motors.md) · [Class index](README.md) · [Method index](methods.md)
