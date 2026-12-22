package dev.cjomaa.hww.commands;

/** Runs all children concurrently and interrupts unfinished children when any child completes. */
final class Race extends ConcurrentGroup {
    Race(Command... parts) {
        super("race", parts);
    }

    @Override
    public void update() {
        boolean[] done = new boolean[parts.size()];
        boolean anyDone = false;
        for (int i = 0; i < parts.size(); i++) {
            updatePart(i);
            done[i] = isPartDone(i);
            anyDone |= done[i];
        }
        if (anyDone) {
            for (int i = 0; i < parts.size(); i++) {
                endPart(i, !done[i]);
            }
        }
    }
}
