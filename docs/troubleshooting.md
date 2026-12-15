# Troubleshooting

If the Driver Station shows an error, match the wording below. For a run without an error message, [find the symptom](#unexpected-behavior).

## Error messages

- [Build errors](troubleshooting/build.md)
- [INIT errors](troubleshooting/init.md)
- [Runtime errors and Driver Station warnings](troubleshooting/runtime.md)

## Unexpected behavior

| Area | Symptoms |
| --- | --- |
| Mechanisms | [No movement](troubleshooting/mechanisms.md#a-mechanism-does-not-move) · [Runs away](troubleshooting/mechanisms.md#a-mechanism-runs-away-from-its-target) · [Speed never reached](troubleshooting/mechanisms.md#spinupto-never-finishes) · [Moves after cancellation](troubleshooting/mechanisms.md#a-cancelled-command-leaves-the-mechanism-moving) |
| Teleop INIT | [Skipped handoff](troubleshooting/teleop.md#teleop-skipped-the-handoff) · [Wrong position](troubleshooting/teleop.md#a-mechanisms-position-is-wrong-in-teleop) · [Lift drops](troubleshooting/teleop.md#a-mechanism-drops-when-teleop-starts) |
| Drive | [Wrong starting point](troubleshooting/driving.md#an-autonomous-drives-or-aims-from-the-wrong-place) · [Missed stop](troubleshooting/driving.md#a-path-doesnt-stop-at-a-waypoint) · [Wrong alliance](troubleshooting/driving.md#blue-drives-to-reds-side-of-the-field) · [Wrong direction](troubleshooting/driving.md#field-centric-drives-in-the-wrong-direction) |
| Input and telemetry | [Frozen gamepad](troubleshooting/input.md#a-gamepad-value-never-changes) · [Display warning](troubleshooting/input.md#a-value-on-the-display-shows-a-warning) · [No camera result](troubleshooting/input.md#the-limelight-reports-nothing) |
| Repeated runs | [Retained state](troubleshooting/teleop.md#the-second-run-of-an-opmode-behaves-differently-from-the-first) · [Missing code changes](troubleshooting/input.md#a-change-doesnt-show-up-after-deploy-sloth) |
