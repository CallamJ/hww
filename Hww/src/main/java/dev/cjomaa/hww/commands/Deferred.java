package dev.cjomaa.hww.commands;

import java.util.Collections;
import java.util.Set;
import java.util.function.Supplier;

/** Selects a child command at start and reserves the requirements declared when the wrapper was created. */
final class Deferred implements Command {
    private final Supplier<Command> choose;
    private final Set<Object> requirements;
    private Command chosen;   // null when no child is running
    private boolean canceled;

    Deferred(Supplier<Command> choose, Set<Object> requirements) {
        this.choose = choose;
        this.requirements = Collections.unmodifiableSet(requirements);
    }

    @Override
    public void start() {
        canceled = false;
        Command picked = choose.get();
        if (canceled) {
            return;   // the factory canceled this command
        }
        chosen = picked != null ? picked : Command.NONE;
        chosen.start();
    }

    @Override
    public void update() {
        chosen.update();
    }

    @Override
    public boolean isDone() {
        return chosen == null || chosen.isDone();
    }

    @Override
    public void end(boolean interrupted) {
        canceled = true;
        Command part = chosen;
        chosen = null;
        if (part != null) {
            part.end(interrupted);
        }
    }

    @Override
    public Set<Object> requirements() {
        return requirements;
    }
}
