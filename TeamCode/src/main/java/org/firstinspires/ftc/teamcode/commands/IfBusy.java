package org.firstinspires.ftc.teamcode.commands;

/** What a command does when it's scheduled while something it requires is in use. */
public enum IfBusy {
    /** Interrupt whatever is using it, then start (the default). If that's uninterruptible, the new command is skipped. */
    INTERRUPT,
    /** Wait until everything it requires is free, then start. Doesn't interrupt anything. */
    WAIT,
    /** Don't run at all. Doesn't interrupt anything. */
    SKIP
}
