# Runtime errors and warnings

Use the error text from the Driver Station or [hub log](../tools.md#reading-the-log).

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

## Match state in the hub log

`Handoff sample skipped.` Check the named auto getter for an exception, missing reading, non-finite number or unsupported type. HWW tries again on the next loop. If you see `Handoff skipped. Couldn't watch the next opmode INIT.` in the hub log, HWW couldn't reach the SDK opmode manager and passed nothing along.

## Driver Station warnings

`onTick has been running for over 1 s, so the loop has stopped.` A blocking hook or command prevents sensor and control updates. The warning names the hook or reports `a command`. The threshold is 10 seconds for `onInitialize` and 1 second elsewhere. Replace blocking code with a command that returns each loop. See [Keep hooks short](../opmodes.md#keep-hooks-short).

[All troubleshooting topics](../troubleshooting.md)
