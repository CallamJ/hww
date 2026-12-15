# Notifier

`org.firstinspires.ftc.teamcode.utilities.Notifier`

Blocking coordination for worker threads. An opmode hook or command that waits here prevents the rest of the loop from running. Use `Commands.waitUntil` for opmode sequencing.

## Methods

### await

`void await()`

`void await(long timeoutMs)`

Clears the previous notification and blocks until a notification, interruption or the optional timeout in milliseconds.

### notifyWaitingThreads

`void notifyWaitingThreads()`

Sets the flag and wakes all waiting threads.

### interruptWaitingThreads

`void interruptWaitingThreads()`

Interrupts the current waiters and clears the waiter list.

### isNotified

`boolean isNotified()`

Returns the current notification flag.

### resetNotification

`void resetNotification()`

Clears the flag.

## Related pages

[Keep hooks short](../opmodes.md#keep-hooks-short) · [Class index](README.md) · [Method index](methods.md)
