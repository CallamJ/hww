# Motors and encoders

Use a motor for power and its built-in encoder. For a dead wheel that shares a motor port, use an independent encoder.

## Motors

```java
SmartMotor lift = hardware.motor("lift");
lift.setDirection(Direction.REVERSE);
lift.setBrake(true);
lift.setPower(0.5);                      // -1 to 1

int ticks = lift.getPosition();
double speed = lift.getVelocity();       // ticks per second
lift.resetEncoder();
```

- [setDirection](../reference/smart-motor.md#setdirection) reverses power and encoder direction together.
- [resetEncoder](../reference/smart-motor.md#resetencoder) sets a software zero for this opmode. [resetHubCount](../reference/smart-motor.md#resethubcount) stops the motor for a hub reset that persists into later opmodes. See [Encoder zeros](../concepts/encoder-zeros.md).
- [getVelocity](../reference/smart-motor.md#getvelocity) corrects the hub's 16-bit velocity wrap above 32,767 ticks/s.
- For a position or speed target, [build one control](../reference/smart-motor.md#control-builders). Once a control owns the motor, use its methods for all output.

The [SmartMotor reference](../reference/smart-motor.md) covers current alerts, power, brake behavior, encoder access and the underlying SDK motor.

## Encoders

```java
SmartEncoder liftEncoder = hardware.motor("lift").getEncoder();
SmartEncoder deadWheel = hardware.encoder("leftFront");
SmartEncoder turretEncoder = hardware.controlHub().encoder(3);

deadWheel.setDirection(Direction.REVERSE);
deadWheel.reset();                           // reads 0 here
int wheelTicks = deadWheel.getPosition();
```

| Behavior | `motor.getEncoder()` | `hardware.encoder(name)` or `hub.encoder(port)` |
| --- | --- | --- |
| Typical use | Motor encoder or an encoder on its mechanism | Independent measurement such as a dead wheel |
| Base reading | Motor direction and zero | Hub count and direction |
| Motor reversal or reset | Follows the motor | Reading stays independent |

Both [encoder views](../reference/smart-encoder.md) support `getPosition()`, `getVelocity()`, `reset()`, `resetAs(position)`, `addOffset(ticks)` and `setDirection(...)`. Changes on the view affect only that encoder. See [Encoder zeros](../concepts/encoder-zeros.md).

[Device lookup](../hardware.md) · [Drive multiple motors](multiple-motors.md)
