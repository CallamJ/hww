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

The tolerance may be tighter than the speed reading can resolve. See [Velocity control](../quickstarts/velocity-control.md).

## A cancelled command leaves the mechanism moving

Cancelling [moveTo](../reference/position-control.md#moveto) leaves the target active. Use [holdCurrentPosition](../reference/position-control.md#holdcurrentposition) to hold the measured position or [disable](../reference/position-control.md#disable) to cut power.

[All troubleshooting topics](../troubleshooting.md)
