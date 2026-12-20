# Mechanism movement

## A mechanism does not move

Check [the control state](../reference/position-control.md). An enabled control needs a target or manual power. Check for another command using the same mechanism. At a [travel limit](../guides/manual-power.md), manual power can only move the mechanism back into range.

## A mechanism runs away from its target

Check that positive power increases the measured position. [setDirection](../reference/smart-motor.md#setdirection) reverses both power and the motor reading. If an external encoder counts in the opposite direction, reverse its view and use that view as the control's position source.

```java
SmartMotor motor = hardware.motor("arm");
motor.getEncoder().setDirection(Direction.REVERSE);     // this encoder counts the other way from the motor
PositionControl arm = motor.positionControl(motor.getEncoder()::getPosition)
        .unitsPerTick(Rev.throughBore().degreesPerTick())
        .controller(PID.builder().kP(0.02).build())
        .tolerance(2)
        .build();
```

## `spinUpTo` never finishes

The measured speed isn't staying within the tolerance of the target. Show [getVelocity](../reference/velocity-control.md#getvelocity), `getTarget()` and [getResolution](../reference/velocity-control.md#getresolution) on the display.

- If the speed levels off away from the target, check the controller's gains and whether the motor can reach that speed.
- If the speed is close but jumps between values on either side of the tolerance, the tolerance is tight for the reading's [step](../concepts/units.md#resolution). A tolerance of one step or more covers both readings next to the target.

`build()` already rejects a tolerance below half a step. A speed source you pass in yourself isn't checked.

## Code in a command runs once and stops

`run(code)` runs the code once. In earlier versions of HWW it ran the code every loop, and the once-only form was `instant(code)`. For code that should keep running, use [repeat](../reference/commands.md#repeat), as in `repeat(code)`.

## A canceled command leaves the mechanism moving

Canceling [moveTo](../reference/position-control.md#moveto) leaves the target active. Use [holdCurrentPosition](../reference/position-control.md#holdcurrentposition) to hold the measured position or [disable](../reference/position-control.md#disable) to cut power.

[All troubleshooting topics](../troubleshooting.md)
