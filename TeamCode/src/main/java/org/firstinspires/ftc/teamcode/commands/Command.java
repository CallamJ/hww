package org.firstinspires.ftc.teamcode.commands;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Something the robot does over one or more loops: move the lift, follow a path, wait. Commands are
 * scheduled with {@code schedule(...)} in an opmode and stepped once per loop, so a sequence of them
 * reads like a script without blocking the loop.
 * <pre>{@code
 * schedule(sequence(
 *         lift.moveTo(28),
 *         parallel(arm.moveTo(95), waitSeconds(0.3)),
 *         instant(claw::open)));
 * }</pre>
 * Build one from lambdas with {@link #build()}, or from the factories in {@link Commands}. Each
 * command lists what it {@link #requirements() requires} (usually controls): scheduling one that
 * needs something already in use interrupts the command using it, unless told otherwise with
 * {@link #ifBusy} or protected with {@link #uninterruptible()}.
 * <p>
 * Lifecycle: {@link #start()} once, then {@link #update()} every loop until {@link #isDone()}, then
 * {@link #end(boolean)} once. {@code end} is only called on a command that started. A command can
 * be run again after it ends (starting resets it), but one instance can't be running in two places
 * at once; methods like {@code lift.moveTo(28)} return a new command each call. Options like
 * {@link #ifBusy}, {@link #uninterruptible()} and {@link #requires} return a new command too, so
 * keep and cancel the object you actually scheduled.
 */
public interface Command {
    /** A command that does nothing and is done at once. */
    Command NONE = new Command() {
        @Override
        public boolean isDone() {
            return true;
        }
    };

    /** Starts building a command from lambdas: {@code Command.build().onStart(...).doneWhen(...).requires(...)}. */
    static CommandBuilder build() {
        return new CommandBuilder();
    }

    /** Called once when the command begins. */
    default void start() {
    }

    /** Called every loop while the command runs, including the loop it starts in. */
    default void update() {
    }

    /** Checked after each {@link #update()}; once true, the command ends. */
    boolean isDone();

    /** Called once when the command stops, if it started: {@code interrupted} when it didn't finish. */
    default void end(boolean interrupted) {
    }

    /** What this command uses, usually controls. Two commands needing the same thing can't run at once. */
    default Set<Object> requirements() {
        return Collections.emptySet();
    }

    /** Whether a newer command needing the same things may interrupt this one. Only checked on scheduled commands. */
    default boolean isInterruptible() {
        return true;
    }

    /** What happens when this is scheduled while something it needs is in use. Only checked on scheduled commands. */
    default IfBusy busyBehavior() {
        return IfBusy.INTERRUPT;
    }

    // ---------------------------------------------------------------------------------------------
    // Combining
    // ---------------------------------------------------------------------------------------------

    /** This, then each of {@code next} in turn. */
    default Command then(Command... next) {
        return Commands.sequence(Commands.prepend(this, next));
    }

    /** This and {@code others} together, done when all are. */
    default Command with(Command... others) {
        return Commands.parallel(Commands.prepend(this, others));
    }

    /** This and {@code others} together, done when the first one is; the rest are interrupted. */
    default Command raceWith(Command... others) {
        return Commands.race(Commands.prepend(this, others));
    }

    /** This, but stopped early once {@code condition} is true. */
    default Command until(BooleanSupplier condition) {
        return Commands.race(this, Commands.waitUntil(condition));
    }

    /** This, but stopped after {@code seconds} if it hasn't finished. */
    default Command withTimeout(double seconds) {
        return Commands.race(this, Commands.waitSeconds(seconds));
    }

    /** This, but skipped if {@code condition} is true when it would start. */
    default Command unless(BooleanSupplier condition) {
        return Commands.either(condition, NONE, this);
    }

    // ---------------------------------------------------------------------------------------------
    // Scheduling options
    // ---------------------------------------------------------------------------------------------

    /** This, also requiring {@code more}. */
    default Command requires(Object... more) {
        return new Decorated(this, Arrays.asList(more), isInterruptible(), busyBehavior());
    }

    /** This, but newer commands needing the same things are skipped (or wait, with {@link IfBusy#WAIT}) until it ends. */
    default Command uninterruptible() {
        return new Decorated(this, Collections.emptyList(), false, busyBehavior());
    }

    /** This, with {@code behavior} when something it needs is in use as it's scheduled. */
    default Command ifBusy(IfBusy behavior) {
        return new Decorated(this, Collections.emptyList(), isInterruptible(), behavior);
    }
}
