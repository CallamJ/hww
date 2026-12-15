# TrapezoidProfile

`org.firstinspires.ftc.teamcode.hardware.controllers.TrapezoidProfile`

A position trajectory sampled by elapsed time. [PositionControl.Builder](position-control-builder.md) can create and update the profile automatically.

## Construction and methods

### Constructor

`TrapezoidProfile(double maxVelocity, double maxAcceleration, double startPosition, double startVelocity, double goalPosition)`

Plans a move from the given position and velocity to rest at the goal. Maximum velocity and acceleration must be positive and finite.

### sample

`State sample(double t)`

Returns a [TrapezoidProfile.State](trapezoid-profile-state.md) at `t` seconds. At or after the end it returns the goal with zero velocity and acceleration.

### getTotalTime

`double getTotalTime()`

Returns the duration in seconds.

### isFinished

`boolean isFinished(double t)`

Returns whether elapsed time has reached the planned duration. This check uses no sensor reading.

### getGoal

`double getGoal()`

Returns the final position.

## Related pages

[Motion profiles](../concepts/motion-profiles.md) · [Class index](README.md) · [Method index](methods.md)
