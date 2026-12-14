# Troubleshooting

HWW's error messages try to say what's wrong and how to fix it. This page lists the ones you're most likely to meet, then the surprises that come with no error at all.

## It doesn't compile

| The error mentions | Why | What to do |
| --- | --- | --- |
| `UseDisplayInstead`, on a line using `telemetry` | HWW opmodes show things through `display` | Use `display.show(...)`, `display.put(...)` or `display.log`. See [Display](display.md) |
| `UseHardwareInstead`, on a line using `hardwareMap` | Devices come from `hardware` | Use `hardware.motor("name")` and friends. A library that needs the map can have `hardware.getHardwareMap()` |
| `UseTeleOpCoreForGamepads`, on a line using `gamepad1` | Only a teleop has gamepads | Extend `TeleOpCore` or `RobotTeleOp` |
| `NoGamepadsInAuto`, on a line using `gamepad1` | An autonomous can't read gamepads | Take the gamepad code out of the autonomous |
| `is null until INIT`, on a line using `robot`, `hardware`, `display` or a gamepad | An opmode's fields and constructor run before INIT | Declare the field with no value, and set it in `onInitialize()`. See [Fields that need hardware or the robot](opmodes.md#fields-that-need-hardware-or-the-robot) |

Android Studio also underlines a motor speed that doesn't exist, such as `GoBilda.yellowJacket(300)`. It still builds, and then stops at INIT with `No Yellow Jacket is rated 300 RPM`. Use one of the listed speeds.

## It stops when INIT is pressed

| Message | What to do |
| --- | --- |
| `System exception: NullPointerException - ...`, and nothing runs until you choose Restart Robot | The opmode used `robot`, `hardware`, `display` or a gamepad while it was being created, before INIT. The build stops for the direct cases, so look for a field whose value comes from a method that uses one of them, and set that field in `onInitialize()` |
| `waitForStart() isn't used in HWW opmodes` | Delete the call, wherever it is. Code for START goes in `onRun()` |
| `No DcMotorEx named "lift" in the active robot configuration. Configured DcMotorEx devices: [...]` | The name isn't in the robot configuration. Fix the spelling, or the configuration. The list shows what is configured |
| `"lift" is configured as a ..., not a ...` | The name exists, but as a different kind of device |
| `No Control Hub found. Connected hubs: []` | No robot configuration is active, or the active one has no Control Hub in it. A port needs no configuration, but its hub does |
| `No Expansion Hub found. Connected hubs: [...]` | `expansionHub()` was called with none connected. Check its cable and the configuration |
| `More than one Expansion Hub is connected` | Pick one from `hardware.hubs()` |
| `Control Hub has no motor port 4; valid ports are 0-3.` | The port number is out of range |
| `... already has a control (position, velocity, or a hub control); a device can only have one.` | Two controls were built on one device. Build it once and share it |
| `PositionControl needs a controller` or `needs a tolerance` | Both are required in the builder. The same goes for `VelocityControl` |
| `kV and kA only apply with a profile` | Add `.profile(maxVelocity, maxAcceleration)`, or remove them |
| `startNear only applies with an absolute sensor` | Add `.absolute(...)`, or remove it |
| `referenceVoltage reads the battery through Hardware` | Build the control on a device that came from `hardware` or a hub |
| `No Yellow Jacket is rated ... RPM` | Use one of the speeds in the message |
| `... needs to name its robot`, `... needs a constructor taking a RobotContext`, `... is abstract` | See [The robot class](robot.md#if-it-doesnt-start) |
| `... doesn't say which alliance it plays for` | Add `implements RedAlliance` or `implements BlueAlliance` to the opmode, or override `alliance()` |
| `... doesn't say how the field maps between alliances` | Override `fieldSymmetry()` in your robot |
| `... doesn't say which way its drivers face` | Override `redDriverHeading()` in your robot |
| `MatchHandoff needs a pose, position or value` | Add at least one value before `build()` |
| `A handoff value needs a name` or `Duplicate handoff value: ...` | Give each value a different, nonempty display name. `pose()` already uses `Pose` |
| `maxAgeSeconds must be finite and positive` | Choose a positive number of seconds or omit the setting for the 30 second default |
| `Couldn't restore handoff value ...` | Check the named setter. For `The new position reading isn't finite`, check the teleop sensor. Leave absolute controls out of `position(...)` |

## It stops while running

| Message | What to do |
| --- | --- |
| `parallel has two commands requiring ... Use a sequence to run them one after the other.` | Two commands that run together need the same mechanism. Run them in a `sequence`, or give them separate mechanisms. The first word can also be `race` or `deadline` |
| `... contains the same command twice` | One command object can't run twice at once. Call the method again to make a second one |
| `A default command needs requirements` | Add `.requires(...)`, so HWW knows when the default is free to run |
| `Segment 2 (lineTo(...)) goes nowhere` | Two waypoints in a row are less than half an inch apart. Remove one, or end the path there and start another |
| `... already has a heading rule` or `already has a maxSpeed` | A path segment takes one of each |
| `... has already started; finish writing a path before running it.` | Don't add segments to a path once it has been run. Build a new one |
| `maxSpeed needs Pedro's Foresight algorithm` | `maxSpeed` and `turnPowerTo` only work with Pedro's default algorithm |
| `This control takes its position from its absolute sensor` | `resetPosition` isn't available with `.absolute(...)`. Calibrate the sensor's offset instead |
| `... the hub's velocity loop tops out at 32,767 ticks/s` | That speed is too fast for `hubVelocityControl()`. Use `velocityControl()` |

## A warning on the Driver Station

`Handoff sample skipped.` Check the named auto getter for an exception, missing reading, non-finite number or unsupported type. HWW tries again on the next loop. If you see `Handoff skipped. Couldn't watch the next opmode INIT.` in the hub log, HWW couldn't reach the SDK opmode manager and passed nothing along.

`onTick has been running for over 1 s, so the loop has stopped.` A hook, or a command, is waiting for something instead of returning. The message names the hook, or says `a command`, and `onInitialize` gets 10 seconds. While it waits, nothing else on the robot updates. Schedule a command to do the waiting. See [Keep hooks short](opmodes.md#keep-hooks-short).

## No error, but it's wrong

**A mechanism doesn't move.** A control does nothing until its first `setTarget` or `moveTo`. Check that it wasn't disabled, and that another command isn't using it.

**A mechanism runs away from its target.** The sensor is counting down when the power is positive. A motor's own encoder can't do this, because `setDirection` flips the power and the count together. An external encoder plugged into the motor's port can, if it's mounted the other way round. Reverse the encoder and measure the control by it:

```java
SmartMotor motor = hardware.motor("arm");
motor.getEncoder().setDirection(Direction.REVERSE);     // this encoder counts the other way from the motor
PositionControl arm = motor.positionControl(motor.getEncoder()::getPosition)
        .unitsPerTick(Rev.throughBore().degreesPerTick())
        .controller(PID.builder().kP(0.02).build())
        .tolerance(2)
        .build();
```

**Teleop skipped the handoff.** Check the Handoff line at INIT. For `different handoff`, return the same shared field from both opmodes. Calling `build()` twice makes two different configurations. Even an aborted INIT uses up the previous auto's handoff unless the [policy](between-opmodes.md#keeping-or-discarding-a-snapshot) returned `KEEP`. For `discarded, policy failed`, check the exception or missing return value. Every policy must return a decision.

**A mechanism's position is wrong in teleop.** A zero set in software lasts for one opmode run. If you restored its position, check for another reset in `onInitialize()` or movement between runs. See [Between opmodes](between-opmodes.md).

**`spinUpTo` never finishes.** The tolerance may be tighter than the speed reading can resolve. See [Velocity control](controls.md#velocity-control).

**A mechanism drops when teleop starts.** A new opmode's controls have no target until you set one. See [Nothing is held at first](between-opmodes.md#nothing-is-held-at-first).

**A cancelled command leaves the mechanism moving.** Cancelling stops the command, and the control keeps its target. Give it a new target, or call `disable()`.

**An autonomous drives or aims from the wrong place.** A value was worked out when the routine was built instead of when that step ran. Wrap the step in `defer(...)`. See [Common mistakes](commands.md#common-mistakes).

**A path doesn't stop at a waypoint.** That's how paths work: one path flows through its waypoints. End the path where you want to stop and start another.

**Blue drives to red's side of the field.** The path is missing `fromRed()`, or `fieldSymmetry()` is the wrong one for this field. See [Poses and the field](poses.md#mapping-between-alliances).

**Field-centric drives in the wrong direction.** Check robot-centric first. If that's right, the robot's heading is off: point the robot away from the drivers and call `robot.drive.resetHeading()`, and check `redDriverHeading()`.

**A gamepad value never changes.** A gamepad object was saved, and it's a snapshot of one loop. Read `gamepad1` inside the lambda. See [Gamepads](opmodes.md#gamepads).

**A value on the display shows a warning.** Its lambda threw an exception. The error is in the log.

**The Limelight reports nothing.** Check `isConnected()`, the pipeline number, and that the result isn't going stale. See [Vision](vision.md).

**The second run of an opmode behaves differently from the first.** A `static` field kept its value from the first run.

**A change doesn't show up after Deploy Sloth.** Hot reload only covers your code. Install with the **TeamCode** configuration. See [Build, deploy and tune](tools.md).
