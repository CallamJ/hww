package org.firstinspires.ftc.teamcode.commands;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Commands that run together in {@link #parallel}, {@link #race}, or {@link #deadline} must
 * have disjoint requirements. A {@link #sequence} can use the same mechanism in multiple steps.
 * Import the factories all at once:
 * {@code import static org.firstinspires.ftc.teamcode.commands.Commands.*;}
 * <pre>{@code
 * schedule(sequence(
 *         parallel(lift.moveTo(28), arm.moveTo(95)),
 *         instant(claw::open),
 *         waitSeconds(0.3),
 *         either(() -> hasSample, score(), intake())));
 * }</pre>
 */
public final class Commands {
    /** For tests: the clock {@link #waitSeconds} reads. */
    static LongSupplier clock = System::nanoTime;

    private Commands() {
    }

    // ---------------------------------------------------------------------------------------------
    // Single steps
    // ---------------------------------------------------------------------------------------------

    /** Runs {@code action} once and is done at once. */
    public static Command instant(Runnable action) {
        return Command.build().onStart(action).doneWhen(() -> true);
    }

    /** Runs {@code action} every loop and never finishes on its own; stop it with a race, a timeout, or {@code until}. */
    public static Command run(Runnable action) {
        return Command.build().onUpdate(action);
    }

    /** Waits {@code seconds}. */
    public static Command waitSeconds(double seconds) {
        if (!(seconds >= 0)) {
            throw new IllegalArgumentException("seconds must be 0 or more");
        }
        long[] startNanos = new long[1];
        return Command.build()
                .onStart(() -> startNanos[0] = clock.getAsLong())
                .doneWhen(() -> clock.getAsLong() - startNanos[0] >= seconds * 1e9);
    }

    /** Waits until {@code condition} is true (checked every loop, including the first). */
    public static Command waitUntil(BooleanSupplier condition) {
        return Command.build().doneWhen(condition);
    }

    // ---------------------------------------------------------------------------------------------
    // Groups. Each requires everything its parts require, for its whole run.
    // ---------------------------------------------------------------------------------------------

    /** One after another; when one finishes, the next starts in the same loop. */
    public static Command sequence(Command... commands) {
        return new Sequence(commands);
    }

    /** All at once, done when all are. */
    public static Command parallel(Command... commands) {
        return new Parallel(commands);
    }

    /** All at once, done when the first is; the others are interrupted. */
    public static Command race(Command... commands) {
        return new Race(commands);
    }

    /** {@code deadline} and {@code others} at once, done when {@code deadline} is; any others still running are interrupted. */
    public static Command deadline(Command deadline, Command... others) {
        return new Deadline(prepend(deadline, others));
    }

    /** {@code command} {@code times} times in a row. */
    public static Command repeat(Command command, int times) {
        if (times < 0) {
            throw new IllegalArgumentException("times must be 0 or more");
        }
        return new Repeat(Objects.requireNonNull(command, "command"), times);
    }

    /** {@code command} again each time it finishes, until interrupted. */
    public static Command forever(Command command) {
        return new Repeat(Objects.requireNonNull(command, "command"), Repeat.FOREVER);
    }

    // ---------------------------------------------------------------------------------------------
    // Choices, made when the command starts
    // ---------------------------------------------------------------------------------------------

    /** {@code ifTrue} or {@code ifFalse}, picked by {@code condition} when it starts. Requires what both require. */
    public static Command either(BooleanSupplier condition, Command ifTrue, Command ifFalse) {
        Objects.requireNonNull(ifTrue, "ifTrue");
        Objects.requireNonNull(ifFalse, "ifFalse");
        Set<Object> requirements = new LinkedHashSet<>(ifTrue.requirements());
        requirements.addAll(ifFalse.requirements());
        return new Deferred(() -> condition.getAsBoolean() ? ifTrue : ifFalse, requirements);
    }

    /**
     * The command for the current value of {@code key}, picked when it starts, e.g. an enum state.
     * A value with no command does nothing. Requires what all the choices require.
     */
    public static <K> Command select(Supplier<K> key, Map<K, Command> choices) {
        Set<Object> requirements = new LinkedHashSet<>();
        for (Command choice : choices.values()) {
            requirements.addAll(choice.requirements());
        }
        return new Deferred(() -> choices.get(key.get()), requirements);
    }

    /**
     * A command built by {@code factory} only when it starts, e.g. a path to wherever the robot is
     * then. The command doesn't exist yet when it's scheduled, so list what it will require.
     */
    public static Command defer(Supplier<Command> factory, Object... requirements) {
        return new Deferred(factory, new LinkedHashSet<>(Arrays.asList(requirements)));
    }

    static Command[] prepend(Command first, Command... rest) {
        Command[] all = new Command[rest.length + 1];
        all[0] = first;
        System.arraycopy(rest, 0, all, 1, rest.length);
        return all;
    }
}
