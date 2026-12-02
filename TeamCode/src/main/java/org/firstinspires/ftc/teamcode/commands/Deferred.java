package org.firstinspires.ftc.teamcode.commands;

import java.util.Collections;
import java.util.Set;
import java.util.function.Supplier;

/** A command chosen or built only when it starts; it requires whatever any choice might. */
final class Deferred implements Command {
    private final Supplier<Command> choose;
    private final Set<Object> requirements;
    private Command chosen;

    Deferred(Supplier<Command> choose, Set<Object> requirements) {
        this.choose = choose;
        this.requirements = Collections.unmodifiableSet(requirements);
    }

    @Override
    public void start() {
        Command picked = choose.get();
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
        chosen.end(interrupted);
    }

    @Override
    public Set<Object> requirements() {
        return requirements;
    }
}
