# Robot

`org.firstinspires.ftc.teamcode.core.Robot`

Base for a shared robot class. Each run constructs one instance at INIT. Use [PedroRobot](pedro-robot.md) for a Pedro follower.

## Construction and access

### Constructor

`protected Robot(RobotContext context)`

Stores the current run's [RobotContext](robot-context.md). A concrete robot used with [RobotTeleOp](robot-tele-op.md) or [RobotAuto](robot-auto.md) needs a public constructor taking only this argument.

### hardware

`protected Hardware hardware()`

Returns the current run's [Hardware](hardware.md) registry. Device lookup is valid in robot field initializers after superclass construction.

### hardwareMap

`protected HardwareMap hardwareMap()`

Returns the SDK map for libraries that require it.

### display

`protected Display display()`

Returns the same [Display](display.md) instance as the opmode's `display` field.

### getAlliance

`Alliance getAlliance()`

Returns the [Alliance](alliance.md) selected for this run.

### update

`void update()`

Runs every active loop before `onTick()`. Does not run during INIT. The base implementation is empty.

## Pose and alliance mapping

### getPose

`Pose getPose()`

Returns the field pose or `null` in the base implementation. Override this method for a custom localizer.

### setPose

`void setPose(Pose pose)`

Sets the localizer's field pose in a robot that tracks position. The base implementation has no effect.

### fieldSymmetry

`protected FieldSymmetry fieldSymmetry()`

Returns the season's [FieldSymmetry](field-symmetry.md). Override before using either alliance conversion or driver heading. The default is `null`.

### fromRed

`Pose fromRed(Pose redPose)`

Returns a red-authored pose unchanged on red and transformed on blue. Throws `IllegalStateException` on either alliance without a field symmetry.

### fromBlue

`Pose fromBlue(Pose bluePose)`

Returns a blue-authored pose unchanged on blue and transformed on red. Requires the same symmetry as `fromRed`.

### redDriverHeading

`protected double redDriverHeading()`

Returns the field heading in degrees faced by the red drivers. Override for field-centric driving. The default is `NaN`.

### driverHeading

`double driverHeading()`

Returns the driver heading for the active alliance, transformed on blue. Missing symmetry or red driver heading causes `IllegalStateException`.

## Related pages

[The robot class](../robot.md) · [Share a robot between opmodes](../quickstarts/robot.md) · [Class index](README.md) · [Method index](methods.md)
