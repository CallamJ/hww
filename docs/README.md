# HWW documentation

Team 18650's hardware wrapper and opmode framework for the FTC SDK.

- [Quickstarts](#quickstarts)<br>Choose a task and get the complete Java files.
- [API index](reference/README.md)<br>Look up a class or method by name.
- [Troubleshooting](troubleshooting.md)<br>Find an error message or symptom.

[Find a class](reference/README.md#classes) · [Find a method](reference/methods.md)

## Quickstarts

Each quickstart stands on its own. It lists the required hardware, includes every Java file and explains how to run the opmode.

| Task | HWW classes |
| --- | --- |
| [Write your first teleop](getting-started.md) | `TeleOpCore`, `SmartMotor`, `SmartServo` |
| [Use position control](quickstarts/position-control.md) | `PositionControl`, `PID`, `Travel` |
| [Use velocity control](quickstarts/velocity-control.md) | `VelocityControl`, `VelocityPID`, `Gearing` |
| [Share a robot between opmodes](quickstarts/robot.md) | `Robot`, `RobotTeleOp`, `RobotAuto` |
| [Set up field-centric driving](quickstarts/driving.md) | `PedroRobot`, `PedroDrive`, `TeleOpDrive` |
| [Follow an autonomous path](quickstarts/autonomous.md) | `RobotAuto`, `DrivePath`, `Pose` |

## Find a task

| Goal | Guide |
| --- | --- |
| Fork HWW or update a team project | [Your team's repository](team-repo.md) |
| Install the app or change gains from a browser | [Build and deploy](tools.md) · [Live tuning](tools.md#live-tuning) |
| Read a button once per press | [Gamepads](guides/gamepads.md) |
| Configure a motor by name or port | [Device lookup](hardware.md#two-ways-to-get-a-device) · [SmartMotor](reference/smart-motor.md) |
| Set a position target | [Position control](controls.md#position-control) · [Builder](reference/position-control-builder.md) · [setTarget](reference/position-control.md#settarget) |
| Establish zero with a limit switch | [Homing](guides/homing.md) |
| Override a default command while a button is held | [Manual override](guides/manual-override.md) |
| Ramp to a target speed | [Velocity control](quickstarts/velocity-control.md) · [spinUpTo](reference/velocity-control.md#spinupto) |
| Control several motors on a shared shaft | [Motor groups](guides/multiple-motors.md) |
| Use the hub's built-in PID loops | [Hub controls](guides/hub-controls.md) |
| Calibrate at power-on | [Absolute sensors](concepts/absolute-sensors.md) |
| Run actions in sequence or in parallel | [Combine commands](guides/compose-commands.md) |
| Tune the drivebase | [Pedro Pathing tuning guide](https://pedropathing.com/docs/pathing/tuning) · [Where to save the results in HWW](tools.md#tuning-the-drive) |
| Drive with the sticks or follow a path | [Driver control](guides/driver-control.md) · [Paths](driving.md#paths) |
| Display a reading or log an event | [Display](display.md) |
| Detect AprilTags | [Limelight](vision.md#limelight) · [Webcam](guides/webcam.md) |
| Save settings across app restarts | [Persistent storage](guides/persistent-storage.md) |
| Transfer pose or mechanism position to teleop | [MatchHandoff](between-opmodes.md#passing-values-from-autonomous-to-teleop) |

## Understand the framework

| Question | Explanation |
| --- | --- |
| What runs at INIT, START and STOP? | [Opmode lifecycle](opmodes.md#what-runs-when) · [Update order](opmodes.md#when-does-update-run) |
| Where should a mechanism be defined? | [The robot class](robot.md) |
| Which readings are cached? | [Hardware](hardware.md#readings-are-taken-once-per-loop) |
| Which encoder reset lasts into teleop? | [Encoder zeros](concepts/encoder-zeros.md) |
| How do encoder ticks become inches or degrees? | [Gearing and units](concepts/units.md) |
| How do gains, gravity compensation and filters work? | [Controllers](concepts/controllers.md) |
| What limits the planned speed and acceleration? | [Motion profiles](concepts/motion-profiles.md) |
| Which command controls a shared mechanism? | [Requirements](commands.md#requirements-who-gets-the-mechanism) · [Defaults](commands.md#default-commands) |
| How do poses change between alliances? | [Field coordinates and symmetry](poses.md#mapping-between-alliances) |

## Conventions

- Field distances are in inches and angles in degrees unless a method specifies a unit.
- Heading zero points along the field's positive x-axis. Positive rotation is counter-clockwise when viewed from above.
- On the robot, positive x points forward and positive y points left. [Webcam mounting poses](guides/webcam.md) use the SDK's axes.
- Mechanism controls use the configured units. A lift can operate in inches and an arm in degrees.
- Reversing a motor reverses its output and encoder direction together.

The docs in a [team repository](team-repo.md) match its version of HWW. In Android Studio, use **Quick Documentation** on a Java name for its Javadoc.
