package org.firstinspires.ftc.teamcode.commands;

/** Parts together, done when the first is; the others are interrupted. */
final class Race extends Group {
    private boolean finished;

    Race(Command... parts) {
        super("race", parts, true);
    }

    @Override
    public void start() {
        finished = parts.isEmpty();
        for (Command part : parts) {
            part.start();
        }
    }

    @Override
    public void update() {
        if (finished) {
            return;
        }
        boolean anyDone = false;
        for (Command part : parts) {
            part.update();
            anyDone |= part.isDone();
        }
        if (anyDone) {
            for (Command part : parts) {
                part.end(!part.isDone());
            }
            finished = true;
        }
    }

    @Override
    public boolean isDone() {
        return finished;
    }

    @Override
    public void end(boolean interrupted) {
        if (interrupted && !finished) {
            for (Command part : parts) {
                part.end(true);
            }
        }
    }
}
