package dev.cjomaa.hww.commands;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** A command with extra requirements or different scheduling options; behaves exactly like the one it wraps. */
final class Decorated implements Command {
    private final Command inner;
    private final Set<Object> requirements;
    private final boolean interruptible;
    private final IfBusy busyBehavior;

    Decorated(Command inner, Collection<Object> extraRequirements, boolean interruptible, IfBusy busyBehavior) {
        this.inner = inner;
        Set<Object> all = new LinkedHashSet<>(inner.requirements());
        all.addAll(extraRequirements);
        this.requirements = Collections.unmodifiableSet(all);
        this.interruptible = interruptible;
        this.busyBehavior = busyBehavior;
    }

    @Override
    public void start() {
        inner.start();
    }

    @Override
    public void update() {
        inner.update();
    }

    @Override
    public boolean isDone() {
        return inner.isDone();
    }

    @Override
    public void end(boolean interrupted) {
        inner.end(interrupted);
    }

    @Override
    public Set<Object> requirements() {
        return requirements;
    }

    @Override
    public boolean isInterruptible() {
        return interruptible;
    }

    @Override
    public IfBusy busyBehavior() {
        return busyBehavior;
    }
}
