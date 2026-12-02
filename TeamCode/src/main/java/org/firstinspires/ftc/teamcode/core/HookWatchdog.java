package org.firstinspires.ftc.teamcode.core;

import com.qualcomm.robotcore.util.RobotLog;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Warns on the Driver Station when a hook doesn't return, which stops the loop: no fresh readings,
 * no controls, no commands. A background thread checks the hook currently running every 100 ms.
 * A hook that calls {@code tick()} itself keeps the loop going, so each tick resets its timer.
 */
final class HookWatchdog {
    private final Consumer<String> warn;
    private final LongSupplier clock;
    private final Deque<String> running = new ArrayDeque<>();   // touched only on the opmode thread
    private volatile String current;
    private volatile long startedNanos;
    private volatile long limitNanos;
    private volatile boolean warned;
    private volatile boolean stopped;
    private Thread thread;

    HookWatchdog() {
        this(RobotLog::addGlobalWarningMessage, System::nanoTime);
    }

    HookWatchdog(Consumer<String> warn, LongSupplier clock) {
        this.warn = warn;
        this.clock = clock;
    }

    void start() {
        stopped = false;
        thread = new Thread(() -> {
            while (!stopped) {
                check();
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "HWW hook watchdog");
        thread.setDaemon(true);
        thread.start();
    }

    void stop() {
        stopped = true;
        if (thread != null) {
            thread.interrupt();
        }
    }

    void enter(String hook, long limitMs) {
        running.push(hook);
        begin(hook, limitMs);
    }

    void exit() {
        running.pop();
        String outer = running.peek();
        if (outer == null) {
            current = null;
        } else {
            begin(outer, limitNanos / 1_000_000);   // the loop made progress, so the outer hook starts over
        }
    }

    private void begin(String hook, long limitMs) {
        warned = false;
        limitNanos = limitMs * 1_000_000L;
        startedNanos = clock.getAsLong();
        current = hook;
    }

    /** Called by the background thread. */
    void check() {
        String hook = current;
        if (hook == null || warned || clock.getAsLong() - startedNanos < limitNanos) {
            return;
        }
        warned = true;
        warn.accept(hook + " has been running for over " + (limitNanos / 1_000_000_000L)
                + " s, so the loop has stopped. Hooks must return quickly: to wait for something, "
                + "schedule a command (waitUntil, lift.moveTo, ...) instead of looping.");
    }
}
