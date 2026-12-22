package dev.cjomaa.hww.commands;

import java.util.Set;

/** Restarts the child in the loop after it completes, up to the requested count or until interrupted. */
final class Repeat implements Command {
    static final int FOREVER = -1;

    private final Command part;
    private final int times;
    private int count;
    private boolean running;
    private boolean partRunning;   // false between runs of the child

    Repeat(Command part, int times) {
        this.part = part;
        this.times = times;
    }

    @Override
    public void start() {
        count = 0;
        partRunning = false;
        running = times != 0;
        if (running) {
            startPart();
        }
    }

    @Override
    public void update() {
        if (!running) {
            return;
        }
        if (!partRunning) {
            startPart();
        }
        if (partRunning) {   // the child can cancel this command from its own start()
            part.update();
        }
        if (partRunning && part.isDone()) {
            partRunning = false;
            count++;
            // The next run starts next loop, so something done at once still runs only once per loop.
            running = times == FOREVER || count < times;
            part.end(false);
        }
    }

    private void startPart() {
        partRunning = true;
        part.start();
    }

    @Override
    public boolean isDone() {
        return !running;
    }

    @Override
    public void end(boolean interrupted) {
        running = false;
        if (partRunning) {
            partRunning = false;
            part.end(true);
        }
    }

    @Override
    public Set<Object> requirements() {
        return part.requirements();
    }
}
