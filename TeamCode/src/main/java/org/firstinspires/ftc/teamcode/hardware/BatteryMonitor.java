package org.firstinspires.ftc.teamcode.hardware;

import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

/**
 * The robot's battery voltage, read every so often and smoothed. A battery read is its own request
 * to the hub, separate from the per-loop bulk read, so it costs a few milliseconds: it only happens
 * once something has asked for the voltage, and then at most once per interval.
 */
final class BatteryMonitor {
    /** Readings below this are treated as failed reads rather than a real battery. */
    static final double MIN_VALID_VOLTS = 7;
    private static final double MAX_VALID_VOLTS = 20;
    /** How much of each new reading goes into the smoothed value. */
    private static final double SMOOTHING = 0.5;

    private final DoubleSupplier read;
    private final LongSupplier clock;
    private long intervalNanos = 100_000_000L;
    private boolean inUse;
    private boolean everRead;
    private long lastReadNanos;
    private double voltage = Double.NaN;

    BatteryMonitor(DoubleSupplier read, LongSupplier clock) {
        this.read = read;
        this.clock = clock;
    }

    void setIntervalMs(long intervalMs) {
        if (intervalMs <= 0) {
            throw new IllegalArgumentException("interval must be positive");
        }
        intervalNanos = intervalMs * 1_000_000L;
    }

    /** Called at the start of every loop: reads again if someone uses the voltage and the interval has passed. */
    void update() {
        if (inUse && clock.getAsLong() - lastReadNanos >= intervalNanos) {
            readNow();
        }
    }

    /** @return the smoothed voltage, or NaN if no valid reading has come in yet. Starts the periodic reads. */
    double getVoltage() {
        inUse = true;
        if (!everRead) {
            readNow();
        }
        return voltage;
    }

    private void readNow() {
        everRead = true;
        lastReadNanos = clock.getAsLong();
        double reading;
        try {
            reading = read.getAsDouble();
        } catch (RuntimeException e) {
            return;
        }
        if (!(reading >= MIN_VALID_VOLTS && reading <= MAX_VALID_VOLTS)) {
            return;
        }
        voltage = Double.isNaN(voltage) ? reading : voltage + SMOOTHING * (reading - voltage);
    }

    /**
     * Scales {@code power} by {@code referenceVolts} / {@code batteryVolts}, so the motor gets the same
     * voltage whatever the battery, then limits it to ±1. Leaves it unscaled without compensation or a valid battery reading.
     */
    static double compensate(double power, double referenceVolts, double batteryVolts) {
        if (referenceVolts > 0 && batteryVolts >= MIN_VALID_VOLTS) {
            power *= referenceVolts / batteryVolts;
        }
        return Math.max(-1, Math.min(1, power));
    }
}
