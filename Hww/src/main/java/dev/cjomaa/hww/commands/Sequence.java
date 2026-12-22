package dev.cjomaa.hww.commands;

/** Runs children in order. Each child starts in the same loop that its predecessor finishes. */
final class Sequence extends Group {
    private int next;
    private Command current;   // null when no child is running

    Sequence(Command... parts) {
        super("sequence", parts, false);
    }

    @Override
    public void start() {
        next = 0;
        startNext();
    }

    @Override
    public void update() {
        while (current != null) {
            Command part = current;
            part.update();
            if (current != part || !part.isDone()) {
                return;   // canceled by the child, or still running
            }
            current = null;
            part.end(false);
            startNext();
        }
    }

    private void startNext() {
        if (next < parts.size()) {
            current = parts.get(next++);
            current.start();
        }
    }

    @Override
    public boolean isDone() {
        return current == null;
    }

    @Override
    public void end(boolean interrupted) {
        Command part = current;
        current = null;
        next = parts.size();   // a child can cancel the sequence from its own end(), so nothing more may start
        if (part != null) {
            part.end(interrupted);
        }
    }
}
