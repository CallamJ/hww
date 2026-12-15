# TeleOpDrive

`org.firstinspires.ftc.teamcode.drive.TeleOpDrive`

Continuous drive command created by `robot.drive.fieldCentric(...)` or `robot.drive.robotCentric(...)`. Register it with `setDefault` to resume driving after another drive command.

## Methods

### update

`void update()`

Reads the three suppliers and sets forward, left and turn inputs. The next follower update applies them.

### isDone

`boolean isDone()`

Always returns `false`. Cancellation or another drive command ends the run.

### end

`void end(boolean interrupted)`

Stops the follower before the next drive command starts.

### requirements

`Set<Object> requirements()`

Returns the owning `robot.drive` as the sole requirement.

## Related pages

[Drive from the gamepads](../guides/driver-control.md) · [Class index](README.md) · [Method index](methods.md)
