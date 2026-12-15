# Troubleshooting

Look up a [build error](#build-errors), [INIT error](#init-errors), [runtime error](#runtime-errors) or [Driver Station warning](#driver-station-warnings). For a run without an error message, [find the symptom](#unexpected-behavior).

## Build errors

| The error mentions | Why | What to do |
| --- | --- | --- |
| `UseDisplayInstead`, on a line using `telemetry` | HWW routes telemetry through `display` | Use `display.show(...)`, `display.put(...)` or `display.log`. See [Display](display.md) |
| `UseHardwareInstead`, on a line using `hardwareMap` | Devices come from `hardware` | Use [device lookup](hardware.md#two-ways-to-get-a-device). For an SDK library, pass `hardware.getHardwareMap()` |
| `UseTeleOpCoreForGamepads`, on a line using `gamepad1` | Only a teleop has gamepads | Extend `TeleOpCore` or `RobotTeleOp` |
| `NoGamepadsInAuto`, on a line using `gamepad1` | `RobotAuto` has no gamepad input | Move driver input to a teleop |
| `is null until INIT`, on a line using `robot`, `hardware`, `display` or a gamepad | The opmode constructor runs before HWW initializes its fields | Declare the field with no value, and set it in `onInitialize()`. See [Fields that need hardware or the robot](opmodes.md#fields-that-need-hardware-or-the-robot) |

An unsupported rating such as `GoBilda.yellowJacket(300)` can compile and then fail at INIT with `No Yellow Jacket is rated 300 RPM`. Select a [supported RPM label](reference/go-bilda.md#yellowjacket).

## INIT errors

| Message | What to do |
| --- | --- |
| `System exception: NullPointerException - ...`, and nothing runs until you choose Restart Robot | Check for direct or indirect use of `robot`, `hardware`, `display` or a gamepad during construction. Check field initializers that call helper methods. Move any access to these fields into `onInitialize()` |
| `waitForStart() isn't used in HWW opmodes` | Remove the call. Put START code in `onRun()` |
| `No DcMotorEx named "lift" in the active robot configuration. Configured DcMotorEx devices: [...]` | Compare the spelling with the names in the message and the active configuration |
| `"lift" is configured as a ..., not a ...` | Check that the lookup method matches the configured device type |
| `No Control Hub found. Connected hubs: []` | No robot configuration is active, or the active one has no Control Hub in it. A port needs no configuration, but its hub does |
| `No Expansion Hub found. Connected hubs: [...]` | `expansionHub()` was called with none connected. Check its cable and the configuration |
| `More than one Expansion Hub is connected` | Pick one from `hardware.hubs()` |
| `Control Hub has no motor port 4; valid ports are 0-3.` | The port number is out of range |
| `... already has a control (position, velocity, or a hub control); a device can only have one.` | Two controls were built on one device. Build it once and share it |
| `PositionControl needs a controller` or `needs a tolerance` | Set both values in the builder for `PositionControl` or `VelocityControl` |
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

## Runtime errors

| Message | What to do |
| --- | --- |
| `parallel has two commands requiring ... Use a sequence to run them one after the other.` | Two commands that run together need the same mechanism. Run them in a `sequence`, or give them separate mechanisms. The first word can also be `race` or `deadline` |
| `... contains the same command twice` | One command object can't run twice at once. Call the method again to make a second one |
| `A default command needs requirements` | Declare at least one requirement with `.requires(...)` |
| `Segment 2 (lineTo(...)) goes nowhere` | Two waypoints in a row are less than half an inch apart. Remove one, or end the path there and start another |
| `... already has a heading rule` or `already has a maxSpeed` | A path segment takes one of each |
| `... has already started; finish writing a path before running it.` | Don't add segments to a path once it has been run. Build a new one |
| `maxSpeed needs Pedro's Foresight algorithm` | `maxSpeed` and `turnPowerTo` only work with Pedro's default algorithm |
| `This control takes its position from its absolute sensor` | `resetPosition` isn't available with `.absolute(...)`. Calibrate the sensor's offset instead |
| `Manual power must be finite, got NaN` | Check the stick calculation for division by zero or an invalid input. Pass a number from -1 to 1. |
| `Can't hold position without a finite position reading` | The control cut power because its position was missing or invalid. Check the sensor and the calculation that gives the position. |
| `... the hub's velocity loop tops out at 32,767 ticks/s` | That speed is too fast for `hubVelocityControl()`. Use `velocityControl()` |

## Driver Station warnings

`Handoff sample skipped.` Check the named auto getter for an exception, missing reading, non-finite number or unsupported type. HWW tries again on the next loop. If you see `Handoff skipped. Couldn't watch the next opmode INIT.` in the hub log, HWW couldn't reach the SDK opmode manager and passed nothing along.

`onTick has been running for over 1 s, so the loop has stopped.` A blocking hook or command prevents sensor and control updates. The warning names the hook or reports `a command`. The threshold is 10 seconds for `onInitialize` and 1 second elsewhere. Replace blocking code with a command that returns each loop. See [Keep hooks short](opmodes.md#keep-hooks-short).

## Unexpected behavior

| Area | Symptoms |
| --- | --- |
| Mechanisms | [No movement](#a-mechanism-does-not-move) · [Runs away](#a-mechanism-runs-away-from-its-target) · [Speed never reached](#spinupto-never-finishes) · [Moves after cancellation](#a-cancelled-command-leaves-the-mechanism-moving) |
| Teleop INIT | [Skipped handoff](#teleop-skipped-the-handoff) · [Wrong position](#a-mechanisms-position-is-wrong-in-teleop) · [Lift drops](#a-mechanism-drops-when-teleop-starts) |
| Drive | [Wrong starting point](#an-autonomous-drives-or-aims-from-the-wrong-place) · [Missed stop](#a-path-doesnt-stop-at-a-waypoint) · [Wrong alliance](#blue-drives-to-reds-side-of-the-field) · [Wrong direction](#field-centric-drives-in-the-wrong-direction) |
| Input and telemetry | [Frozen gamepad](#a-gamepad-value-never-changes) · [Display warning](#a-value-on-the-display-shows-a-warning) · [No camera result](#the-limelight-reports-nothing) |
| Repeated runs | [Retained state](#the-second-run-of-an-opmode-behaves-differently-from-the-first) · [Missing code changes](#a-change-doesnt-show-up-after-deploy-sloth) |

### A mechanism does not move

Check [the control state](reference/position-control.md). An enabled control needs a target or manual power. Check for another command using the same mechanism. At a [travel limit](controls.md#manual-power-and-holding), manual power can only move the mechanism back into range.

### A mechanism runs away from its target

Check that positive power increases the measured position. [setDirection](reference/smart-motor.md#setdirection) reverses both power and the motor reading. If an external encoder counts in the opposite direction, reverse its view and use that view as the control's position source.

```java
SmartMotor motor = hardware.motor("arm");
motor.getEncoder().setDirection(Direction.REVERSE);     // this encoder counts the other way from the motor
PositionControl arm = motor.positionControl(motor.getEncoder()::getPosition)
        .unitsPerTick(Rev.throughBore().degreesPerTick())
        .controller(PID.builder().kP(0.02).build())
        .tolerance(2)
        .build();
```

### Teleop skipped the handoff

Check the Handoff line at INIT. For `different handoff`, return the same shared field from both opmodes. Calling `build()` twice makes two different configurations. Even an aborted INIT uses up the previous auto's handoff unless the [policy](between-opmodes.md#keeping-or-discarding-a-snapshot) returned `KEEP`. For `discarded, policy failed`, check the exception or missing return value. Every policy must return a decision.

### A mechanism's position is wrong in teleop

[Software zeros](concepts/encoder-zeros.md) last for one opmode. If a [handoff](between-opmodes.md#passing-values-from-autonomous-to-teleop) restored the position, check for another reset in `onInitialize()` or movement between runs.

### `spinUpTo` never finishes

The tolerance may be tighter than the speed reading can resolve. See [Velocity control](quickstarts/velocity-control.md).

### A mechanism drops when teleop starts

A new opmode's controls have no target until you set one. See [Nothing is held at first](between-opmodes.md#nothing-is-held-at-first).

### A cancelled command leaves the mechanism moving

Cancelling [moveTo](reference/position-control.md#moveto) leaves the target active. Use [holdCurrentPosition](reference/position-control.md#holdcurrentposition) to hold the measured position or [disable](reference/position-control.md#disable) to cut power.

### An autonomous drives or aims from the wrong place

Check the start pose, alliance and timing of each measurement. If a later step uses the pose from routine construction, [defer its creation](guides/compose-commands.md#read-a-value-when-a-step-starts).

### A path doesn't stop at a waypoint

Pedro follows a compound path through its intermediate waypoints. To stop at a waypoint, [end one path there and schedule another](driving.md#paths).

### Blue drives to red's side of the field

The path is missing `fromRed()`, or `fieldSymmetry()` is the wrong one for this field. See [Poses and the field](poses.md#mapping-between-alliances).

### Field-centric drives in the wrong direction

Test robot-centric inputs first. If those are correct, verify `redDriverHeading()` and `fieldSymmetry()`. Point the robot away from the drivers and [reset the heading](guides/driver-control.md#heading-and-alliance).

### A gamepad value never changes

A saved gamepad object retains a single loop's values. Read `gamepad1` inside the lambda. See [Gamepads](guides/gamepads.md).

### A value on the display shows a warning

The entry's supplier threw an exception. Filter Logcat for `HWW` to find the error.

### The Limelight reports nothing

Check `isConnected()`, `getPipelineIndex()` and `getAgeMs()`. Compare [freshness and validity](vision.md#results).

### The second run of an opmode behaves differently from the first

Check for `static` fields, retained hub counts and [state carried between opmodes](between-opmodes.md#what-carries-over).

### A change doesn't show up after Deploy Sloth

Hot reload covers the teamcode package and its subpackages. For dependency or SDK changes, use a full install. Install with the **TeamCode** configuration. See [Build, deploy and tune](tools.md).
