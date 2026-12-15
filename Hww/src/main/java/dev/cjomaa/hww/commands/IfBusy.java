package dev.cjomaa.hww.commands;

/** Policy for a new command that conflicts with a running non-default command. Defaults always yield. */
public enum IfBusy {
    /** Interrupts conflicting commands unless any is uninterruptible. In that case, skips the new command. */
    INTERRUPT,
    /** Queues the new command until no non-default command holds any of its requirements. */
    WAIT,
    /** Drops the new command without interrupting any running commands. */
    SKIP
}
