# State for TrapezoidProfile

`org.firstinspires.ftc.teamcode.hardware.controllers.TrapezoidProfile.State`

One planned sample from [TrapezoidProfile](trapezoid-profile.md). The three values use the same mechanism unit.

## Construction and methods

### Constructor

`State(double position, double velocity, double acceleration)`

Stores position, velocity and acceleration for one sample.

### getPosition

`double getPosition()`

Returns the planned position.

### getVelocity

`double getVelocity()`

Returns planned position change per second.

### getAcceleration

`double getAcceleration()`

Returns planned velocity change per second.

### toString

`String toString()`

Formats all three components to three decimal places.

## Related pages

[Motion profiles](../concepts/motion-profiles.md) · [Class index](README.md) · [Method index](methods.md)
