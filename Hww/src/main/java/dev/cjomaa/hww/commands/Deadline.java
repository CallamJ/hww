package dev.cjomaa.hww.commands;

/** Runs all children concurrently and interrupts unfinished children when the first listed command completes. */
final class Deadline extends ConcurrentGroup {
    Deadline(Command... parts) {
        super("deadline", parts);
    }

    @Override
    public void update() {
        for (int i = 0; i < parts.size(); i++) {
            updatePart(i);
            if (isPartDone(i)) {
                endPart(i, false);
            }
        }
        if (!isPartRunning(0)) {   // the deadline itself
            end(true);
        }
    }
}
