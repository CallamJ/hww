package dev.cjomaa.hww.commands;

/** Runs all children concurrently until every child completes. */
final class Parallel extends Group {
    private boolean[] finished;

    Parallel(Command... parts) {
        super("parallel", parts, true);
    }

    @Override
    public void start() {
        finished = new boolean[parts.size()];
        for (Command part : parts) {
            part.start();
        }
    }

    @Override
    public void update() {
        for (int i = 0; i < parts.size(); i++) {
            if (finished[i]) {
                continue;
            }
            Command part = parts.get(i);
            part.update();
            if (part.isDone()) {
                part.end(false);
                finished[i] = true;
            }
        }
    }

    @Override
    public boolean isDone() {
        for (boolean done : finished) {
            if (!done) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void end(boolean interrupted) {
        if (!interrupted) {
            return;
        }
        for (int i = 0; i < parts.size(); i++) {
            if (!finished[i]) {
                parts.get(i).end(true);
            }
        }
    }
}
