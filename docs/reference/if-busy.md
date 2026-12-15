# IfBusy

`org.firstinspires.ftc.teamcode.commands.IfBusy`

Conflict behavior for an incoming [Command](command.md). Set it on the outer command with `ifBusy`.

| Value | When another command holds a requirement |
| --- | --- |
| `INTERRUPT` | Interrupt the holder and start. Skip if a holder is uninterruptible. This is the default. |
| `WAIT` | Remain queued until every requirement is available. |
| `SKIP` | Discard the incoming request. |

A default command always yields to an explicitly scheduled command. A waiting command starts once all its conflicts are gone or held only by defaults.

## Related pages

[Requirements (who gets the mechanism)](../commands.md#requirements-who-gets-the-mechanism) · [Class index](README.md) · [Method index](methods.md)
