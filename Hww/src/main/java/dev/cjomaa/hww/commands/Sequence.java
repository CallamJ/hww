package dev.cjomaa.hww.commands;

/** Runs children in order. Each child starts in the same loop that its predecessor finishes. */
final class Sequence extends Group {
    private int index;

    Sequence(Command... parts) {
        super("sequence", parts, false);
    }

    @Override
    public void start() {
        index = 0;
        if (!parts.isEmpty()) {
            parts.get(0).start();
        }
    }

    @Override
    public void update() {
        while (index < parts.size()) {
            Command current = parts.get(index);
            current.update();
            if (!current.isDone()) {
                return;
            }
            current.end(false);
            index++;
            if (index < parts.size()) {
                parts.get(index).start();
            }
        }
    }

    @Override
    public boolean isDone() {
        return index >= parts.size();
    }

    @Override
    public void end(boolean interrupted) {
        if (interrupted && index < parts.size()) {
            parts.get(index).end(true);   // only the running part; later ones never started
        }
    }
}
