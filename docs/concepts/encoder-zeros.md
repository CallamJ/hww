# Encoder zeros

A motor, an encoder view and a position control can each report a different position for the same shaft. The correct reset depends on which reading needs to change and how long the calibration should last.

## Which reset should I use?

| Goal | Method | Effect |
| --- | --- | --- |
| Calibrate a mechanism in inches or degrees | [control.resetPosition(value)](../reference/position-control.md#resetposition) | Changes the control's offset for this opmode. The motor count stays the same. |
| Zero a motor in ticks for this opmode | [motor.resetEncoder()](../reference/smart-motor.md#resetencoder) | Changes the motor's software zero immediately. The motor keeps running. |
| Zero the hub count for subsequent opmodes | [motor.resetHubCount()](../reference/smart-motor.md#resethubcount) | Stops the motor for the reset. The new count persists until another hub reset or a power cycle. |
| Zero one encoder view | [encoder.reset()](../reference/smart-encoder.md#reset) or [encoder.resetAs(ticks)](../reference/smart-encoder.md#resetas) | Changes only that `SmartEncoder` object's reading for this opmode. |

## Zero an encoder before setting a target

Suppose a lift is 10 inches above its base. Its motor reports 1,000 ticks and its position control uses 0.01 inches per tick. The control has a target of 10 inches.

- Calling `motor.resetEncoder()` makes the motor read 0 ticks. The control now measures 0 inches, but its target remains 10 inches. It will drive up another 10 inches.
- Calling `control.resetPosition(0)` makes the control read 0 inches and sets its hold target to 0 inches. The motor still reports 1,000 ticks.

Use a motor reset before assigning a target. For a running mechanism, calibrate the control at a known physical position. See [Homing with a limit switch](../guides/homing.md) for a complete teleop.

## Encoder views on the same port

[Motor and independent encoders](../hardware.md#encoders) read the same physical port with different reference points.

- `motor.getEncoder()` follows the motor's direction and zero. A motor reset clears this view's extra offset.
- `hardware.encoder(name)` and `hub.encoder(port)` provide an independent encoder. Motor direction changes and motor resets preserve its reading. Use this for a dead wheel that shares a drive motor port.

## Position after autonomous

Software offsets expire when the opmode ends. For a lift that starts autonomous at a known height, [set the hub zero once](../between-opmodes.md#encoder-zeros). To transfer a measured position with an explicit restore policy, use [MatchHandoff](../between-opmodes.md#passing-values-from-autonomous-to-teleop).

An [absolute sensor](../reference/position-control-builder.md#absolute) establishes position on the first reading of each opmode. Calibrate its offset at the sensor. A control configured with `absolute(...)` rejects `resetPosition(...)`.
