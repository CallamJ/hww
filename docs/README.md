# HWW documentation

New here? Read [Getting started](getting-started.md) first. It builds a robot one step at a time and links to the guides below as it goes.

## Start here

| Page | What it covers |
| --- | --- |
| [Getting started](getting-started.md) | Setting up, a first opmode, then a robot with a lift, commands, driving and an autonomous |
| [Your team's repo](team-repo.md) | Where your code goes, and how to pull in HWW updates |

## Guides

| Page | Read it when you want to |
| --- | --- |
| [Opmodes and the loop](opmodes.md) | Choose a base class, know what runs when, or use the gamepads |
| [The robot class](robot.md) | Share mechanisms between opmodes, handle alliances, or write an autonomous |
| [Hardware](hardware.md) | Get a motor, servo or sensor, or understand how readings work |
| [Mechanism control](controls.md) | Hold a lift, arm, turret or flywheel at a position or a speed |
| [Commands](commands.md) | Do things in order, at the same time, or whenever nothing else is happening |
| [Driving](driving.md) | Follow paths, turn in place, or set up driver control |
| [Poses and the field](poses.md) | Work with positions and headings, or map poses between alliances |
| [Display](display.md) | Show values and log messages |
| [Vision](vision.md) | Use a Limelight or a webcam |
| [Between opmodes](between-opmodes.md) | Keep something from autonomous into teleop |
| [Build, deploy and tune](tools.md) | Install faster with hot reload, or tune numbers live |

## Conventions

These hold everywhere in HWW:

- Distances are in inches and angles are in degrees, unless a method takes a unit.
- Headings and turns are positive counter-clockwise, seen from above. Heading 0 points along the field's +x axis.
- On the robot, +x is forward and +y is to its left. The one exception is the mounting pose you give `hardware.camera(...)`, which uses the SDK's axes. See [Vision](vision.md).
- A mechanism works in whatever units you give its control: inches for a lift, degrees for an arm.
- Positive motor power makes the motor's own encoder count up. Reversing a motor flips both together.

## When something goes wrong

[Troubleshooting](troubleshooting.md) lists the error messages HWW gives and the surprises people run into.

## Javadocs

Most HWW classes have a Javadoc with the rules and an example, and many methods have one of their own. In Android Studio, hover over a name, or press Ctrl+Q (F1 on a Mac) with the cursor on it.
