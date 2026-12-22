package dev.cjomaa.hww.commands;

import java.util.Arrays;

/**
 * A group whose children run at the same time. It tracks which children are running so that each one ends
 * exactly once, even when a child cancels the group from its own callback.
 */
abstract class ConcurrentGroup extends Group {
    private final boolean[] running;
    private boolean canceled;

    ConcurrentGroup(String kind, Command... parts) {
        super(kind, parts, true);
        running = new boolean[parts.length];
    }

    @Override
    public final void start() {
        Arrays.fill(running, false);
        canceled = false;
        for (int i = 0; i < running.length && !canceled; i++) {
            running[i] = true;
            parts.get(i).start();
        }
    }

    /** Updates child {@code i} if it's running. */
    final void updatePart(int i) {
        if (running[i]) {
            parts.get(i).update();
        }
    }

    /** @return whether child {@code i} is running and has completed, so it needs {@link #endPart}. */
    final boolean isPartDone(int i) {
        return running[i] && parts.get(i).isDone();
    }

    /** Ends child {@code i} if it's running. */
    final void endPart(int i, boolean interrupted) {
        if (running[i]) {
            running[i] = false;
            parts.get(i).end(interrupted);
        }
    }

    final boolean isPartRunning(int i) {
        return running[i];
    }

    @Override
    public final boolean isDone() {
        for (boolean partRunning : running) {
            if (partRunning) {
                return false;
            }
        }
        return true;
    }

    /** Interrupts the children that are still running. */
    @Override
    public final void end(boolean interrupted) {
        canceled = true;
        for (int i = 0; i < running.length; i++) {
            endPart(i, true);
        }
    }
}
