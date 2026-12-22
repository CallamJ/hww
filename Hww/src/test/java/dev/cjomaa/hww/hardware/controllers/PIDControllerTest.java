package dev.cjomaa.hww.hardware.controllers;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class PIDControllerTest {
    private final AtomicLong nanos = new AtomicLong();

    @Test
    void longPauseCannotFillTheIntegralInOneStep() {
        PID pid = new PID(() -> 0.0, () -> 1.0, () -> 0.1, () -> 0.0,
                Feedforward.NONE, 1.0, null, 0.0, 0.0, 0.0) {
            @Override
            protected long nanoTime() {
                return nanos.get();
            }
        };

        pid.calculate(1.0, 0.0);
        nanos.addAndGet(5_000_000_000L);
        pid.calculate(1.0, 0.5);
        assertEquals(0.05, pid.iResult(), 1e-9);
        // The derivative still uses the real 5 seconds.
        assertEquals(-0.01, pid.dResult(), 1e-9);

        nanos.addAndGet(20_000_000L);
        pid.calculate(1.0, 0.5);
        assertEquals(0.06, pid.iResult(), 1e-9);
    }
}
