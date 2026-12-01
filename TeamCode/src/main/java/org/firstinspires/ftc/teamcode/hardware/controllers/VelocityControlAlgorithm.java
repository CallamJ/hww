package org.firstinspires.ftc.teamcode.hardware.controllers;

/** Turns a target and a measured velocity into an output power, e.g. {@link VelocityPID}. */
public interface VelocityControlAlgorithm {
    double calculate(double targetVelocity, double measuredVelocity);

    /** Forgets accumulated state such as the integral; called when control resumes. */
    default void reset() {
    }
}
