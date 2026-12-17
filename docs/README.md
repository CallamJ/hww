# HWW documentation

Team 18650's hardware wrapper and opmode framework for the FTC SDK.

- [Quickstarts](#quickstarts)<br>Learn a feature with a runnable example.
- [API index](reference/README.md)<br>Look up a class or method by name.
- [Troubleshooting](troubleshooting.md)<br>Find an error message or symptom.

[Find a class](reference/README.md#classes) · [Find a method](reference/methods.md)

[Download the offline docs (ZIP)](https://callamj.github.io/hww/hww-docs.zip) · Extract the ZIP and open `index.html` in your browser. Search works offline.

## Quickstarts

Each quickstart explains one feature through a standalone example. Expand **Full file** to see how the snippets fit together.

| Task | What you’ll learn |
| --- | --- |
| [Write your first teleop](getting-started.md) | How to register a teleop and use hooks at INIT and after START |
| [Use position control](quickstarts/position-control.md) | How encoder readings, targets and tolerance affect motion |
| [Use velocity control](quickstarts/velocity-control.md) | How to read the target, ramped setpoint and measured speed |
| [Share a robot between opmodes](quickstarts/robot.md) | How to reuse a command and interrupt a sequence |
| [Set up field-centric driving](quickstarts/driving.md) | How stick inputs and heading determine drive direction |
| [Follow an autonomous path](quickstarts/autonomous.md) | How starting poses, alliance mapping and path commands work together |

### Competition example

[MyRobot.java](examples/MyRobot.java) combines autonomous and field-centric teleop for both alliances in one file. Both opmodes share a lift and claw, a scoring command and a [match state configuration](between-opmodes.md) that carries the robot’s pose and lift height into teleop.

The example assumes a [tuned Pedro drivetrain](guides/pedro-setup.md), a lift motor and encoder on Expansion Hub motor port 0, and a claw servo on Control Hub servo port 2. **The lift must start fully lowered unless teleop restores its height.** Adjust the gearing, travel limits, gains, servo positions and field coordinates for your robot.

## Find a task

### Setup and opmodes

- [Team repository](team-repo.md) · [Build and deploy](tools.md) · [Live tuning](tools.md#live-tuning)
- [Opmode hooks](opmodes.md) · [Update order](concepts/loop-order.md) · [Robot class](robot.md) · [Alliance selection](guides/alliances.md)
- [Gamepads](guides/gamepads.md) · [Display and logging](display.md) · [Limelight](vision.md) · [AprilTags](guides/limelight-targets.md) · [Webcam](guides/webcam.md)

### Hardware and controls

- [Look up devices](hardware.md) · [Motors and encoders](guides/motors.md) · [Servos](guides/servos.md) · [Sensors](guides/sensors.md) · [Cached readings](concepts/readings.md)
- [Position targets](controls.md) · [Manual power and holding](guides/manual-power.md) · [Travel limits](concepts/travel.md) · [Multiple motors](guides/multiple-motors.md) · [Hub controls](guides/hub-controls.md)
- [Encoder zeros](concepts/encoder-zeros.md) · [Homing](guides/homing.md) · [Absolute sensors](concepts/absolute-sensors.md) · [Gearing and units](concepts/units.md)
- [Controllers and filters](concepts/controllers.md) · [Motion profiles](concepts/motion-profiles.md) · [Battery compensation](concepts/readings.md#battery-compensation)

### Commands

- [Schedule a command](commands.md) · [Bind buttons](guides/command-buttons.md) · [Build a command](guides/custom-command.md) · [Combine commands](guides/compose-commands.md)
- [Resolve conflicts](guides/command-conflicts.md) · [Override a default](guides/manual-override.md) · [Track a field point](guides/camera-tracking.md)

### Driving and paths

- [Pedro setup](guides/pedro-setup.md) · [Pedro Pathing tuning guide](https://pedropathing.com/docs/pathing/tuning) · [Save tuning results](tools.md#tuning-the-drive)
- [Driver control](guides/driver-control.md) · [Field coordinates](poses.md) · [Follow a path](driving.md) · [Curves, heading and speed](guides/path-segments.md) · [Actions along a path](guides/path-actions.md)

### Between opmodes

- [Transfer a pose](between-opmodes.md) · [Transfer other values](guides/match-values.md) · [Keep or discard a snapshot](guides/match-policy.md)
- [What persists](concepts/state-lifetime.md) · [Save settings across restarts](guides/persistent-storage.md)

<details markdown="1">
<summary>Units and coordinate conventions</summary>

- Field distances are in inches and angles in degrees unless a method specifies a unit.
- Heading zero points along the field's positive x-axis. Positive rotation is counter-clockwise when viewed from above.
- On the robot, positive x points forward and positive y points left. [Webcam mounting poses](guides/webcam.md) use the SDK's axes.
- Mechanism controls use the configured units. A lift can operate in inches and an arm in degrees.
- Reversing a motor reverses its output and encoder direction together.

</details>

The docs in a [team repository](team-repo.md) match its version of HWW. In Android Studio, use **Quick Documentation** on a Java name for its Javadoc.
