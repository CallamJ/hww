# Set servo position or power

Use `servo()` for a target position and `crServo()` for continuous rotation.

## Position

```java
SmartServo claw = hardware.servo("claw");
claw.setPosition(0.7);                         // 0 to 1
claw.scaleRange(0.2, 0.8);                     // from now on, 0 to 1 means 0.2 to 0.8
claw.setDirection(Servo.Direction.REVERSE);
```

[SmartServo.getPosition](../reference/smart-servo.md#getposition) returns the last commanded position. A standard servo provides no shaft measurement.

## Continuous rotation

```java
SmartCRServo roller = hardware.crServo("roller");
roller.setPower(1);                            // -1 to 1
```

A [continuous rotation servo](../reference/smart-cr-servo.md) requires an [external sensor](../concepts/absolute-sensors.md#use-a-sensor-as-the-main-input) for closed-loop control.

[Device lookup](../hardware.md) · [Group multiple servos](multiple-motors.md#select-the-devices)
