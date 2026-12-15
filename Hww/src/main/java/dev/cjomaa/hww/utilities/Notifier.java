package dev.cjomaa.hww.utilities;

import java.util.HashSet;
import java.util.Set;

public class Notifier {
    private boolean notified = false;
    private final Set<Thread> waitingThreads = new HashSet<>();

    /**
     * Clears any previous notification and blocks until {@link #notifyWaitingThreads()} signals this
     * notifier or the current thread is interrupted.
     */
    public void await() {
        synchronized (this) {
            resetNotification();
            Thread current = Thread.currentThread();
            waitingThreads.add(current);
            try {
                while (!notified && !Thread.interrupted()) {
                    this.wait();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Preserve interrupt flag
            } finally {
                waitingThreads.remove(current);
            }
        }
    }

    /**
     * Clears any previous notification and waits for {@link #notifyWaitingThreads()}, interruption, or
     * timeout. Thread scheduling can delay the return beyond the timeout.
     * @param timeoutMs maximum requested wait in milliseconds
     */
    public void await(long timeoutMs) {
        synchronized (this) {
            resetNotification();
            Thread current = Thread.currentThread();
            waitingThreads.add(current);
            long endTime = System.currentTimeMillis() + timeoutMs;
            try {
                while (!notified && !Thread.interrupted()) {
                    long remaining = endTime - System.currentTimeMillis();
                    if (remaining <= 0) break;
                    this.wait(remaining);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                waitingThreads.remove(current);
            }
        }
    }

    public synchronized void notifyWaitingThreads() {
        this.notified = true;
        this.notifyAll();
    }

    public synchronized void interruptWaitingThreads() {
        for (Thread thread : waitingThreads) {
            thread.interrupt();
        }
        waitingThreads.clear();
    }

    public synchronized boolean isNotified() {
        return notified;
    }

    public synchronized void resetNotification() {
        this.notified = false;
    }
}
