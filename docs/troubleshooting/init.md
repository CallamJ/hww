# INIT errors

Check the first failing line in your own code and match the message below.

## Opmode startup

| Message | What to do |
| --- | --- |
| `System exception: NullPointerException - ...`, and nothing runs until you choose Restart Robot | Check for direct or indirect use of `robot`, `hardware`, `display` or a gamepad during construction. Check field initializers that call helper methods. Move any access to these fields into `onInitialize()` |
| `waitForStart() isn't used in HWW opmodes` | Remove the call. Put START code in `onRun()` |
## Hardware lookup

| Message | What to do |
| --- | --- |
| `No DcMotorEx named "lift" in the active robot configuration. Configured DcMotorEx devices: [...]` | Compare the spelling with the names in the message and the active configuration |
| `"lift" is configured as a ..., not a ...` | Check that the lookup method matches the configured device type |
| `No Control Hub found. Connected hubs: []` | No robot configuration is active, or the active one has no Control Hub in it. A port needs no configuration, but its hub does |
| `No Expansion Hub found. Connected hubs: [...]` | `expansionHub()` was called with none connected. Check its cable and the configuration |
| `More than one Expansion Hub is connected` | Pick one from `hardware.hubs()` |
| `Control Hub has no motor port 4; valid ports are 0-3.` | The port number is out of range |
## Mechanism controls

| Message | What to do |
| --- | --- |
| `... already has a control (position, velocity, or a hub control); a device can only have one.` | Two controls were built on one device. Build it once and share it |
| `PositionControl needs a controller` or `needs a tolerance` | Set both values in the builder for `PositionControl` or `VelocityControl` |
| `PositionControl can't use a continuous() PID` | Remove `.continuous()` from the PID and set `.travel(Travel.continuous())` or `Travel.wrapped(...)` on the control |
| `... tolerance ... is finer than the speed reading, which moves in steps of ...`, or `the position reading` | The reading can't tell values that close apart, so some targets would never count as reached. Use the tolerance in the message or a larger one. See [Resolution](../concepts/units.md#resolution) |
| `kV and kA only apply with a profile` | Add `.profile(maxVelocity, maxAcceleration)`, or remove them |
| `startNear only applies with an absolute sensor` | Add `.absolute(...)`, or remove it |
| `referenceVoltage reads the battery through Hardware` | Build the control on a device that came from `hardware` or a hub |
| `No Yellow Jacket is rated ... RPM` | Use one of the speeds in the message |
## Robot and alliance

| Message | What to do |
| --- | --- |
| `... needs to name its robot`, `... needs a constructor taking a RobotContext`, `... is abstract` | See [The robot class](../robot.md#writing-one) |
| `... doesn't say which alliance it plays for` | Add `implements RedAlliance` or `implements BlueAlliance` to the opmode, or override `alliance()` |
| `... doesn't say how the field maps between alliances` | Override `fieldSymmetry()` in your robot |
| `... doesn't say which way its drivers face` | Override `redDriverHeading()` in your robot |
## Match state

| Message | What to do |
| --- | --- |
| `MatchStateConfig needs a pose, position or value` | Add at least one value before `build()` |
| `A handoff value needs a name` or `Duplicate handoff value: ...` | Give each value a different, nonempty name. `pose()` already uses `Pose` |
| `maxAgeSeconds must be finite and positive` | Choose a positive number of seconds or omit the setting for the 30 second default |
| `Couldn't restore handoff value ...` | Check the named setter. For `The new position reading isn't finite`, check the teleop sensor. Leave absolute controls out of `position(...)` |

[All troubleshooting topics](../troubleshooting.md)
