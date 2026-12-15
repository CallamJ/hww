<img align="right" src="docs/assets/wrap.svg" width="80" alt="">

# HWW

Hardware Wrapper is Team 18650’s Java framework for the [FTC SDK](https://github.com/FIRST-Tech-Challenge/FtcRobotController). Define your robot once and reuse its mechanisms and commands across teleop and autonomous.

**[A competition robot in 99 lines of Java](docs/examples/Chip.java)**

One file covers both alliances, field-centric driving and the transition from autonomous to teleop. The robot can score at a waypoint in autonomous or at the press of a button in teleop.

```java
private Command score() {
    return sequence(lift.moveTo(28), grip(false), waitSeconds(0.3), lift.moveTo(0));
}
```

The 99 lines include imports and blank lines. [Pedro drivetrain configuration and tuning](https://callamj.github.io/hww/guides/pedro-setup/) are separate.

**[Documentation](https://callamj.github.io/hww/)** · [Quickstarts](https://callamj.github.io/hww/#quickstarts) · [API reference](https://callamj.github.io/hww/reference/) · [Offline ZIP](https://callamj.github.io/hww/hww-docs.zip) · [Docs for this checkout](docs/README.md)
