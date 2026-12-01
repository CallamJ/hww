package org.firstinspires.ftc.teamcode.hardware.controllers;

/** Turns a target and a measured position into an output power, e.g. {@link PID}. */
public interface PositionControlAlgorithm {
    double calculate(double target, double measured);

    /** Forgets accumulated state such as the integral; called when control resumes. */
    default void reset() {
    }
}
