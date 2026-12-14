package org.firstinspires.ftc.teamcode.commands;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Runs {@link Command}s, one step per loop. {@code OpModeCore} owns one per opmode run and steps it
 * every loop after {@code onInitLoop()} or {@code onTick()}, before controls update, so you normally just call
 * {@code schedule(...)}.
 * <p>
 * <b>Sharing.</b> A command holds everything it {@link Command#requirements() requires} while it
 * runs. Scheduling one that needs something in use interrupts the command using it (newest wins),
 * unless the new one says otherwise with {@link Command#ifBusy}, or the running one is
 * {@link Command#uninterruptible()}, in which case the new one is skipped (or waits, with
 * {@link IfBusy#WAIT}).
 * <p>
 * <b>Defaults.</b> {@link #setDefault} registers a background command, such as auto-aim, that runs
 * after START whenever nothing else is using what it requires. Any other command takes over from it, whatever
 * its options, and the default starts again, from the beginning, once its requirements are free.
 */
public final class Scheduler {
    private final List<Command> pending = new ArrayList<>();
    private final List<Command> running = new ArrayList<>();
    private final Map<Object, Command> holders = new HashMap<>();
    private final List<Command> waiting = new ArrayList<>();
    private final List<Command> defaults = new ArrayList<>();
    private final Consumer<Command> onFinished;

    public Scheduler() {
        this(command -> { });
    }

    /** Observes normal completions after end(false), preserving the scheduled command's identity. */
    public Scheduler(Consumer<Command> onFinished) {
        this.onFinished = Objects.requireNonNull(onFinished, "onFinished");
    }

    /**
     * Queues {@code command} to start at the beginning of the next {@link #update()} (for code in an
     * opmode's hooks, later in the same loop), where it starts, waits or is skipped per the rules
     * above, then runs its first step. This includes init loops. Scheduling a command that's
     * already running restarts it.
     * <p>
     * Options like {@code ifBusy}, {@code uninterruptible} and {@code requires} return a new command:
     * keep and cancel the object you scheduled.
     */
    public void schedule(Command command) {
        Objects.requireNonNull(command, "command");
        waiting.remove(command);
        if (!pending.contains(command)) {
            pending.add(command);
        }
    }

    private void resolve(Command command) {
        Set<Command> conflicts = new LinkedHashSet<>();
        if (running.contains(command)) {
            conflicts.add(command);
        }
        for (Object requirement : command.requirements()) {
            Command holder = holders.get(requirement);
            if (holder != null) {
                conflicts.add(holder);
            }
        }
        boolean busy = false;
        boolean protectedByUninterruptible = false;
        for (Command conflict : conflicts) {
            if (defaults.contains(conflict)) {
                continue;   // defaults always make way
            }
            busy = true;
            if (!conflict.isInterruptible()) {
                protectedByUninterruptible = true;
            }
        }
        if (busy) {
            switch (command.busyBehavior()) {
                case SKIP:
                    return;
                case WAIT:
                    waiting.add(command);
                    return;
                case INTERRUPT:
                default:
                    if (protectedByUninterruptible) {
                        return;
                    }
            }
        }
        for (Command conflict : conflicts) {
            stop(conflict, true);
        }
        begin(command);
    }

    /** Stops {@code command} if it's running ({@code end(true)}), or drops it if it's queued or waiting. A cancelled default comes back once its requirements are free. */
    public void cancel(Command command) {
        pending.remove(command);
        waiting.remove(command);
        stop(command, true);
    }

    /** Cancels everything running or waiting. Defaults come back once their requirements are free. */
    public void cancelAll() {
        pending.clear();
        waiting.clear();
        for (Command command : new ArrayList<>(running)) {
            stop(command, true);
        }
    }

    /** @return whether {@code command} is running, queued, or waiting to run. */
    public boolean isScheduled(Command command) {
        return running.contains(command) || pending.contains(command) || waiting.contains(command);
    }

    /** @return whether {@code command} is running. */
    public boolean isRunning(Command command) {
        return running.contains(command);
    }

    /**
     * Runs {@code command} whenever nothing else is using what it requires, starting it afresh each
     * time. Replaces any default that shares a requirement with it.
     */
    public void setDefault(Command command) {
        Objects.requireNonNull(command, "command");
        if (command.requirements().isEmpty()) {
            throw new IllegalArgumentException("A default command needs requirements, so it knows when to run");
        }
        for (Command existing : new ArrayList<>(defaults)) {
            for (Object requirement : command.requirements()) {
                if (existing.requirements().contains(requirement)) {
                    removeDefault(existing);
                    break;
                }
            }
        }
        defaults.add(command);
    }

    /** Stops using {@code command} as a default, interrupting it if it's running. */
    public void removeDefault(Command command) {
        if (defaults.remove(command)) {
            stop(command, true);
        }
    }

    /**
     * One loop: start newly scheduled commands, then waiting commands and defaults whose
     * requirements are free, then step everything running. Commands scheduled from inside a
     * command start in the next loop.
     */
    public void update() {
        update(true);
    }

    /** Steps scheduled commands during INIT. Automatic defaults begin at START. */
    public void updateDuringInit() {
        update(false);
    }

    private void update(boolean startDefaults) {
        List<Command> scheduled = new ArrayList<>(pending);
        pending.clear();
        for (Command command : scheduled) {
            resolve(command);
        }
        for (Command command : new ArrayList<>(waiting)) {
            if (waiting.contains(command) && heldOnlyByDefaults(command)) {
                waiting.remove(command);
                for (Object requirement : command.requirements()) {
                    Command holder = holders.get(requirement);
                    if (holder != null) {
                        stop(holder, true);
                    }
                }
                begin(command);
            }
        }
        if (startDefaults) {
            for (Command command : defaults) {
                if (!running.contains(command) && allFree(command)) {
                    begin(command);
                }
            }
        }
        for (Command command : new ArrayList<>(running)) {
            if (!running.contains(command)) {
                continue;   // stopped by another command this loop
            }
            command.update();
            if (running.contains(command) && command.isDone()) {
                stop(command, false);
            }
        }
    }

    private void begin(Command command) {
        running.add(command);
        for (Object requirement : command.requirements()) {
            holders.put(requirement, command);
        }
        command.start();
    }

    private void stop(Command command, boolean interrupted) {
        if (!running.remove(command)) {
            return;
        }
        for (Object requirement : command.requirements()) {
            if (holders.get(requirement) == command) {
                holders.remove(requirement);
            }
        }
        command.end(interrupted);
        if (!interrupted) {
            onFinished.accept(command);
        }
    }

    private boolean allFree(Command command) {
        for (Object requirement : command.requirements()) {
            if (holders.containsKey(requirement)) {
                return false;
            }
        }
        return true;
    }

    private boolean heldOnlyByDefaults(Command command) {
        for (Object requirement : command.requirements()) {
            Command holder = holders.get(requirement);
            if (holder != null && !defaults.contains(holder)) {
                return false;
            }
        }
        return true;
    }
}
