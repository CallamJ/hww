# Motion profiles

A position profile limits how quickly the planned setpoint changes. The final target is the destination. The setpoint is the position the controller tracks on this loop.

## Limit position changes

```java
PositionControl arm = hardware.motor("arm").positionControl()
        .unitsPerTick(GoBilda.yellowJacket(312).stage(20, 60).degreesPerTick())
        .controller(PID.builder().kP(0.02).feedforward(Feedforward.arm(0.15)).build())
        .travel(Travel.clamped(-30, 120))    // restrict targets to this interval
        .profile(180, 360)                   // at most 180 degrees/s, speeding up at 360 degrees/s²
        .kV(0.004)                           // power per degree/s of planned speed
        .tolerance(2)
        .build();
```

In this example the planned speed is limited to 180 degrees per second and the acceleration magnitude to 360 degrees per second squared. These are limits on the planned trajectory. Actual motion also depends on the load, controller tuning and available power.

[profile](../reference/position-control-builder.md#profile) creates a [TrapezoidProfile](../reference/trapezoid-profile.md). Optional `kV` and `kA` terms add power proportional to planned velocity and acceleration. Both require a profile.

## Inspect the motion

- [getTarget](../reference/position-control.md#gettarget) returns the final resolved position.
- [getSetpoint](../reference/position-control.md#getsetpoint) returns planned position, velocity and acceleration.
- [getPosition](../reference/position-control.md#getposition) returns the measurement.
- [isBusy](../reference/position-control.md#isbusy) remains true until the profile ends and the measured position is within tolerance during enabled automatic operation.

## Limit speed changes

A [velocity control](../quickstarts/velocity-control.md) uses `maxAcceleration` to ramp the speed setpoint. Its busy check compares the measured speed with the final target. [SlewRateLimiter](../reference/slew-rate-limiter.md) provides the same kind of rate limit for a separate signal.
