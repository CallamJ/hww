package org.firstinspires.ftc.teamcode.commands;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * A command made from lambdas; start from {@link Command#build()}:
 * <pre>{@code
 * Command liftUp = Command.build()
 *         .onStart(() -> lift.setTarget(28))
 *         .doneWhen(() -> !lift.isBusy())
 *         .requires(lift);
 * }</pre>
 * Without {@link #doneWhen} it runs until interrupted.
 */
public final class CommandBuilder implements Command {
    private static final Runnable NOTHING = () -> { };

    private Runnable start = NOTHING;
    private Runnable update = NOTHING;
    private BooleanSupplier done = () -> false;
    private Consumer<Boolean> end = interrupted -> { };
    private final Set<Object> requirements = new LinkedHashSet<>();

    CommandBuilder() {
    }

    /** Runs once when the command begins. */
    public CommandBuilder onStart(Runnable start) {
        this.start = start;
        return this;
    }

    /** Runs every loop while the command runs. */
    public CommandBuilder onUpdate(Runnable update) {
        this.update = update;
        return this;
    }

    /** When the command is finished, checked after each update. */
    public CommandBuilder doneWhen(BooleanSupplier done) {
        this.done = done;
        return this;
    }

    /** Runs once when the command stops, with {@code true} if it was interrupted. */
    public CommandBuilder onEnd(Consumer<Boolean> end) {
        this.end = end;
        return this;
    }

    /** Adds what the command uses, usually controls. */
    @Override
    public CommandBuilder requires(Object... more) {
        requirements.addAll(Arrays.asList(more));
        return this;
    }

    @Override
    public void start() {
        start.run();
    }

    @Override
    public void update() {
        update.run();
    }

    @Override
    public boolean isDone() {
        return done.getAsBoolean();
    }

    @Override
    public void end(boolean interrupted) {
        end.accept(interrupted);
    }

    @Override
    public Set<Object> requirements() {
        return Collections.unmodifiableSet(requirements);
    }
}
