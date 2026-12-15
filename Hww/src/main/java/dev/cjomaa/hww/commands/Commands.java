package dev.cjomaa.hww.commands;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Factories for individual commands and command groups. A group reserves all of its children's requirements
 * until the group ends. {@link #parallel}, {@link #race}, and {@link #deadline} reject duplicate instances
 * and shared requirements. A {@link #sequence} can reuse the same control in multiple steps. Use
 * {@code import static dev.cjomaa.hww.commands.Commands.*;} for unqualified factory calls.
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

    /** Runs {@code action} once at command start and completes on the first update. */
    public static Command instant(Runnable action) {
        return Command.build().onStart(action).doneWhen(() -> true);
    }

    /** Runs {@code action} once per loop until interrupted, for example by {@link Command#withTimeout}. */
    public static Command run(Runnable action) {
        return Command.build().onUpdate(action);
    }

    /**
     * Completes after the specified duration in seconds, measured from command start. Other commands
     * continue running.
     */
    public static Command waitSeconds(double seconds) {
        if (!(seconds >= 0)) {
            throw new IllegalArgumentException("seconds must be 0 or more");
        }
        long[] startNanos = new long[1];
        return Command.build()
                .onStart(() -> startNanos[0] = clock.getAsLong())
                .doneWhen(() -> clock.getAsLong() - startNanos[0] >= seconds * 1e9);
    }

    /** Checks {@code condition} on every update and finishes on the first true result. */
    public static Command waitUntil(BooleanSupplier condition) {
        return Command.build().doneWhen(condition);
    }

    // ---------------------------------------------------------------------------------------------
    // Groups. Each requires everything its parts require, for its whole run.
    // ---------------------------------------------------------------------------------------------

    /** Runs commands in order. When a step finishes, the next step starts and updates in the same loop. */
    public static Command sequence(Command... commands) {
        return new Sequence(commands);
    }

    /** Starts all commands together and finishes when every command has completed. */
    public static Command parallel(Command... commands) {
        return new Parallel(commands);
    }

    /** Starts all commands together and interrupts unfinished commands when any command finishes. */
    public static Command race(Command... commands) {
        return new Race(commands);
    }

    /**
     * Runs all commands concurrently. When {@code deadline} finishes, the group interrupts any remaining
     * commands.
     */
    public static Command deadline(Command deadline, Command... others) {
        return new Deadline(prepend(deadline, others));
    }

    /**
     * Runs {@code command} the specified number of times. Each repeat starts in the loop after the previous
     * run ends.
     */
    public static Command repeat(Command command, int times) {
        if (times < 0) {
            throw new IllegalArgumentException("times must be 0 or more");
        }
        return new Repeat(Objects.requireNonNull(command, "command"), times);
    }

    /** Restarts {@code command} in the loop after each completion until the group is interrupted. */
    public static Command forever(Command command) {
        return new Repeat(Objects.requireNonNull(command, "command"), Repeat.FOREVER);
    }

    // ---------------------------------------------------------------------------------------------
    // Choices, made when the command starts
    // ---------------------------------------------------------------------------------------------

    /** Evaluates {@code condition} at start and runs the selected branch. Reserves both branches' requirements. */
    public static Command either(BooleanSupplier condition, Command ifTrue, Command ifFalse) {
        Objects.requireNonNull(ifTrue, "ifTrue");
        Objects.requireNonNull(ifFalse, "ifFalse");
        Set<Object> requirements = new LinkedHashSet<>(ifTrue.requirements());
        requirements.addAll(ifFalse.requirements());
        return new Deferred(() -> condition.getAsBoolean() ? ifTrue : ifFalse, requirements);
    }

    /**
     * Reads {@code key} at start and runs the matching command. An unmapped key completes immediately. The
     * scheduler reserves the requirements of all choices.
     */
    public static <K> Command select(Supplier<K> key, Map<K, Command> choices) {
        Set<Object> requirements = new LinkedHashSet<>();
        for (Command choice : choices.values()) {
            requirements.addAll(choice.requirements());
        }
        return new Deferred(() -> choices.get(key.get()), requirements);
    }

    /**
     * Calls {@code factory} at the start of each run so the command can use current sensor readings. Declare
     * all possible requirements here. The scheduler reserves them before calling the factory.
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
