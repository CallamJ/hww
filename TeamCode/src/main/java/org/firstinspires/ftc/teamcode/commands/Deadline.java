package org.firstinspires.ftc.teamcode.commands;

/** The first part and the others together, done when the first part is; any others still running are interrupted. */
final class Deadline extends Group {
    private boolean[] finished;   // index 0 is the deadline itself

    Deadline(Command... parts) {
        super("deadline", parts, true);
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
        if (finished[0]) {
            return;
        }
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
        if (finished[0]) {
            for (int i = 1; i < parts.size(); i++) {
                if (!finished[i]) {
                    parts.get(i).end(true);
                    finished[i] = true;
                }
            }
        }
    }

    @Override
    public boolean isDone() {
        return finished[0];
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
