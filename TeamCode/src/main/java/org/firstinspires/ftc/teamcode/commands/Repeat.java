package org.firstinspires.ftc.teamcode.commands;

import java.util.Set;

/** One command run again each time it finishes, a set number of times or forever; each run after the first starts the loop after the last one finished. */
final class Repeat implements Command {
    static final int FOREVER = -1;

    private final Command part;
    private final int times;
    private int count;
    private boolean running;
    private boolean restartNext;

    Repeat(Command part, int times) {
        this.part = part;
        this.times = times;
    }

    @Override
    public void start() {
        count = 0;
        restartNext = false;
        running = times != 0;
        if (running) {
            part.start();
        }
    }

    @Override
    public void update() {
        if (!running) {
            return;
        }
        if (restartNext) {
            restartNext = false;
            part.start();
        }
        part.update();
        if (part.isDone()) {
            part.end(false);
            count++;
            if (times == FOREVER || count < times) {
                restartNext = true;   // so something done at once still runs only once per loop
            } else {
                running = false;
            }
        }
    }

    @Override
    public boolean isDone() {
        return !running;
    }

    @Override
    public void end(boolean interrupted) {
        if (interrupted && running) {
            if (!restartNext) {
                part.end(true);   // only if a run is in progress
            }
            running = false;
        }
    }

    @Override
    public Set<Object> requirements() {
        return part.requirements();
    }
}
