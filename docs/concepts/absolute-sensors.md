# Absolute sensors

A relative encoder measures movement from its zero. An absolute sensor supplies a position at power-on. [PositionControl.Builder.absolute](../reference/position-control-builder.md#absolute) uses the absolute reading for initial alignment and the main encoder for subsequent movement.

## Combine analog and quadrature readings

This example uses two outputs from the same encoder on the arm shaft. The quadrature signal connects to motor port 1 and the analog signal connects to analog port 0.

```java
AnalogEncoder absolute = Melonbotics.analogEncoder(hub.analog(0));     // the encoder's absolute output
PositionControl arm = hub.motor(1).positionControl()                   // its quadrature output, in motor port 1
        .unitsPerTick(Melonbotics.encoder().degreesPerTick())          // encoder on the arm's shaft
        .absolute(absolute, 1)                                         // one arm degree per encoder degree
        .startNear(45)                                                 // the arm travels -30 to 120, so 45 is its middle
        .controller(PID.builder().kP(0.02).build())
        .tolerance(2)
        .build();
```

The second argument to `absolute` specifies arm degrees per encoder degree. A wrapping [AnalogEncoder](../reference/analog-encoder.md) repeats every turn. [startNear](../reference/position-control-builder.md#startnear) selects the equivalent position nearest the reference. For a range of −30° to 120°, the midpoint is 45°.

The actual start must be within half an encoder turn of the reference after gearing. If several starting positions produce the same reading, use a known start region or [home the mechanism](../guides/homing.md).

## Calibrate the absolute input

Set both directions so readings increase together. Insert the calibration after creating `absolute` and before building the control. Replace the example offset with a measurement at the mechanism's zero.

```java
absolute.setDirection(Direction.REVERSE);   // so it counts the same way as the encoder the control steers by
absolute.setOffset(-37.5);                  // measured once, so the arm's zero reads 0 in every opmode
```

`AnalogEncoder.reset()` lasts for one opmode. A measured offset in source applies at every INIT. A control with an absolute input rejects `resetPosition()`.

## Correct drift

With two arguments, `absolute` aligns the initial position only. A third argument sets a correction time constant in seconds. A smaller value corrects differences faster and admits more sensor noise. Start with 0.5–2 seconds and inspect [getAbsoluteDisagreement](../reference/position-control.md#getabsolutedisagreement).

Ongoing correction can change the estimate by a fraction of a tick. With a finite time constant, [getResolution](../reference/position-control.md#getresolution) returns `NaN` and the builder skips the half-step tolerance check. Choose a tolerance that accounts for the noise you see while the mechanism is still.

A difference that grows with travel can indicate incorrect scaling or direction. A sudden change can indicate slip. Verify both readings independently before changing the correction rate.

## Use a sensor as the main input

A continuous rotation servo needs an external position measurement. This example reads an angle directly in degrees from a [REV potentiometer](../reference/rev-potentiometer.md). The default scale of 1 preserves degrees.

```java
RevPotentiometer pot = Rev.potentiometer(hardware.analog("armPot"));
PositionControl arm = hardware.crServo("arm").positionControl(pot::getAngle)   // already in degrees
        .controller(PID.builder().kP(0.02).build())
        .tolerance(2)
        .build();
```
