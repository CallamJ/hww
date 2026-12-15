# Controllers and filters

A controller calculates power from a setpoint and a measurement. The [mechanism control](../controls.md) owns the target, tolerance, timing of updates and final output limits. Create one controller per mechanism because the integral, derivative and filters retain history.

## Position PID

```java
PID liftPid = PID.builder()
        .kP(0.12)                                  // power per inch of error
        .kD(0.004)                                 // damps overshoot
        .kS(0.03).deadband(0.1)                    // a push to overcome friction, switched off within 0.1 in
        .feedforward(Feedforward.constant(0.1))    // constant power that holds the lift up against gravity
        .build();

PID armPid = PID.builder()
        .kP(0.02)
        .feedforward(Feedforward.arm(0.15))        // gravity on an arm: strongest when it's level (0 degrees)
        .derivativeFilter(new LowPassFilter(0.05)) // smooths kD on a noisy sensor
        .build();
```

| Setting | Effect |
| --- | --- |
| `kP` | Power per unit of error |
| `kD` | Gain on error change per second. Can reduce overshoot. |
| `kI` | Accumulates a correction for persistent error. The default `integralLimit` caps its magnitude at 1. |
| `kS` | Fixed power toward the target outside the deadband. A small deadband reduces reversals near the target. |
| `deadband` | Only feedforward contributes while the absolute error is within this range. Keep it at or below the control's arrival tolerance. |
| `feedforward` | Adds predicted power, such as a constant lift load or arm gravity compensation with zero degrees at horizontal. Multiple terms add together. |
| `derivativeFilter` | Smooths a noisy derivative. Use a separate filter per controller. |

[PID](../reference/pid.md) measures elapsed seconds between updates. The first calculation after reset skips integration and differentiation. Supply a lambda for a gain to enable [live tuning](../tools.md#live-tuning). [CoefficientBuilderBase](../reference/coefficient-builder-base.md) lists the shared builder methods.

## Velocity PID

[VelocityPID](../reference/velocity-pid.md) adds `kV` times target speed and `kS` in the direction of the requested speed. It has no configurable position deadband. See [Use velocity control](../quickstarts/velocity-control.md) for speed tolerance and ramping.

## Custom algorithms and standalone use

Implement [PositionControlAlgorithm](../reference/position-control-algorithm.md) or [VelocityControlAlgorithm](../reference/velocity-control-algorithm.md) to supply `calculate(target, measured)` and `reset()`. To add a term to an existing controller, supply a [Feedforward](../reference/feedforward.md) lambda returning power.

The following independent examples calculate heading correction and limit the rate of power change. Construct the PID and limiter once, then call `calculate` or `compute` every loop. Recreating either object in the loop discards its history.

```java
PID heading = PID.builder().kP(0.02).kD(0.001).continuous().build();   // continuous: 170 to -170 is 20 degrees, not 340
double power = heading.calculate(targetDegrees, currentDegrees);

SlewRateLimiter ramp = new SlewRateLimiter(2, 4);    // 0 to full power in 0.5 s, back to 0 in 0.25 s
motor.setPower(ramp.compute(targetPower));
```

## Filters

[DataFilter.compute](../reference/data-filter.md#compute) processes one sample. `reset()` clears stored state.

| Filter | Behavior |
| --- | --- |
| [LowPassFilter](../reference/low-pass-filter.md) | Time-based smoothing. A longer time constant increases delay. |
| [RollingAverage](../reference/rolling-average.md) | Mean of the last several samples |
| [SlewRateLimiter](../reference/slew-rate-limiter.md) | Limits change per second, with optional separate acceleration and deceleration rates |
| [RollingPercentileWindow](../reference/rolling-percentile-window.md) | Tracks a chosen percentile over recent samples |
