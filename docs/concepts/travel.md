# Position limits and wrapping

Choose a [Travel](../reference/travel.md) rule when building a position control. It determines which target the mechanism can reach.

```java
PositionControl turret = motor.positionControl()
        .unitsPerTick(Rev.throughBore().degreesPerTick())
        .controller(PID.builder().kP(0.01).build())
        .travel(Travel.wrapped(-270, 270))   // 350° resolves to −10° within these limits
        .tolerance(1)
        .build();
```

| [Travel](../reference/travel.md) | Target selection |
| --- | --- |
| `free()` | Accept the requested position. This is the default. |
| `clamped(min, max)` | Clip to the endpoints of a linear range. |
| `continuous()` | Choose a nearby equivalent angle for unrestricted rotation. |
| `wrapped(min, max)` | Choose a reachable equivalent angle or the nearest limit by angular distance. |

The default period is 360°. Specify a full turn in other units, for example `Travel.continuous(2 * Math.PI)` for radians. For new targets, the two rotating rules retain their previous route unless an alternative is shorter by more than the [hysteresis margin](../reference/travel.md#hysteresis). The default is 1/36 turn, or 10°. This prevents direction changes caused by sensor noise near a tie.

> **Leave room to stop.** Limits constrain targets and outward manual power. A moving mechanism can overshoot. Choose limits with room to decelerate.
