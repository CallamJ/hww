package dev.cjomaa.hww.commands;

/** Runs all children concurrently until every child completes. */
final class Parallel extends ConcurrentGroup {
    Parallel(Command... parts) {
        super("parallel", parts);
    }

    @Override
    public void update() {
        for (int i = 0; i < parts.size(); i++) {
            updatePart(i);
            if (isPartDone(i)) {
                endPart(i, false);
            }
        }
    }
}
