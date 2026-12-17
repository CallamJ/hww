<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/readme/hero-dark.svg">
    <img src="docs/assets/readme/hero-light.svg" width="830" alt="HWW: Hardware Wrapper">
  </picture>
</p>

<p align="center">
  <b>Team 18650’s Java framework for the <a href="https://github.com/FIRST-Tech-Challenge/FtcRobotController">FTC&nbsp;SDK</a>.</b>
</p>

<p align="center">
  <a href="https://callamj.github.io/hww/"><b>Documentation</b></a> &nbsp;·&nbsp;
  <a href="https://callamj.github.io/hww/#quickstarts">Quickstarts</a> &nbsp;·&nbsp;
  <a href="https://callamj.github.io/hww/reference/">API reference</a>
  <br><br>
</p>

<p align="center">
  <img src="docs/assets/readme/score.gif" width="596" alt="An animation rewrites a 54-line FTC SDK teleop in four steps. First the class extends TeleOpCore: init and loop become onInitialize and onTick, hardware finds the devices, and gamepad2.yPressed() replaces the press saved at the top of the loop. Then hubPositionControl() replaces the RUN_TO_POSITION setup and the tick constants, so the lift takes inches. Then a sequence of four commands replaces the switch statement and its four states. Last, the enum, the state field and the timer are deleted. 31 lines of HWW code remain.">
</p>

<h2 align="center">I've got 99 Lines but config names ain't one...</h2>

[`MyRobot.java`](docs/examples/MyRobot.java) controls a robot with a lift, a claw and a Pedro Pathing drivetrain, all with just 99 lines of code outside of Pedro configuration. 
No configuration is necessary on the control hub for the lift and claw, since it can reference ports directly.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/readme/anatomy-dark.svg">
    <img src="docs/assets/readme/anatomy-light.svg" width="830" alt="MyRobot.java devotes 18 lines to the package and imports, 35 to the robot, 14 to autonomous, 23 to teleop and 9 to opmode registration.">
  </picture>
</p>

<p align="center">
  <img src="docs/assets/readme/ports.png" width="596" alt="Lines 29 to 36 of MyRobot.java. The claw is hardware().controlHub().servo(2) and the lift starts from hardware().expansionHub().motor(0), so each is found by the hub port it is plugged into."><br>
  <em>MyRobot finds its hardware by hub port; no robot configuration is necessary.</em>
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/readme/field-dark.svg">
    <img src="docs/assets/readme/field-light.svg" width="596" alt="Top view of the field. The red path runs through the poses written in the routine. The blue path is its mirror image across the line y = 0, drawn as a reflection that fades away from that line on a blue wash.">
  </picture><br>
  <em>MyRobot’s autonomous routine only defines the red path. HWW mirrors it for blue based on the defined field symmetry.</em>
</p>

## Get started

1. [Fork HWW](https://github.com/CallamJ/hww/fork) and clone your fork.
2. Open the project in Android Studio Ladybug (2024.2) or later.
3. [Write your first teleop](https://callamj.github.io/hww/getting-started/) in `TeamCode`.

<p align="center">
  <sub>Built on <a href="LICENSE-FIRST">FTC SDK 12.0.0</a> and Pedro Pathing 3 · <a href="LICENSE">MIT License</a> · <a href="NOTICE">License scope</a></sub>
</p>
