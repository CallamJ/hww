package org.firstinspires.ftc.teamcode.hardware.controllers;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A smooth path from a start to a goal that never exceeds a top speed or acceleration: speed up,
 * cruise, slow down, arriving at the goal stopped. Short moves never reach top speed (a triangle
 * instead of a trapezoid).
 * <p>
 * The start can already be moving. If it's moving away from the goal, faster than the top speed,
 * or too fast to stop in time, the profile first brakes, overshooting and coming back if it must.
 * Units are whatever you use: e.g. degrees, degrees per second, degrees per second squared.
 */
public final class TrapezoidProfile {
    private static final double EPSILON = 1e-9;

    private final List<Segment> segments = new ArrayList<>();
    private final double goal;
    private final double totalTime;

    /**
     * @param maxVelocity     top speed, positive
     * @param maxAcceleration top acceleration and deceleration, positive
     * @param startPosition   where the profile starts
     * @param startVelocity   how fast it is already moving at the start
     * @param goalPosition    where it should end up, stopped
     */
    public TrapezoidProfile(double maxVelocity, double maxAcceleration,
                            double startPosition, double startVelocity, double goalPosition) {
        if (!(maxVelocity > 0) || !(maxAcceleration > 0)
                || Double.isInfinite(maxVelocity) || Double.isInfinite(maxAcceleration)) {
            throw new IllegalArgumentException("maxVelocity and maxAcceleration must be positive and finite");
        }
        this.goal = goalPosition;
        plan(maxVelocity, maxAcceleration, startPosition, startVelocity, goalPosition);
        double time = 0;
        for (Segment segment : segments) {
            time += segment.duration;
        }
        this.totalTime = time;
    }

    /** @return where the profile is, how fast and how hard it's accelerating, {@code t} seconds in. */
    public State sample(double t) {
        double start = 0;
        for (Segment segment : segments) {
            if (t < start + segment.duration) {
                double tau = Math.max(0, t - start);
                return new State(
                        segment.position + segment.velocity * tau + 0.5 * segment.acceleration * tau * tau,
                        segment.velocity + segment.acceleration * tau,
                        segment.acceleration);
            }
            start += segment.duration;
        }
        return new State(goal, 0, 0);
    }

    /** @return how long the profile takes, in seconds. */
    public double getTotalTime() {
        return totalTime;
    }

    public boolean isFinished(double t) {
        return t >= totalTime;
    }

    public double getGoal() {
        return goal;
    }

    private void plan(double vMax, double aMax, double x, double v, double goal) {
        for (int guard = 0; guard < 6; guard++) {
            double distance = goal - x;
            if (Math.abs(distance) < EPSILON && Math.abs(v) < EPSILON) {
                return;
            }
            double direction = Math.abs(distance) >= EPSILON ? Math.signum(distance) : -Math.signum(v);
            double speedToward = v * direction;

            if (speedToward < -EPSILON) {
                // Moving away from the goal: brake to a stop first.
                double t = -speedToward / aMax;
                x = add(x, v, direction * aMax, t);
                v = 0;
                continue;
            }
            if (speedToward > vMax + EPSILON) {
                // Faster than allowed: slow to the top speed.
                double t = (speedToward - vMax) / aMax;
                x = add(x, v, -direction * aMax, t);
                v = direction * vMax;
                continue;
            }
            double remaining = Math.abs(distance);
            double stoppingDistance = speedToward * speedToward / (2 * aMax);
            if (stoppingDistance > remaining + EPSILON) {
                // Can't stop in time: brake to a stop past the goal, then come back.
                double t = speedToward / aMax;
                x = add(x, v, -direction * aMax, t);
                v = 0;
                continue;
            }

            speedToward = Math.max(0, speedToward);
            double fullSpeedDistance = (2 * vMax * vMax - speedToward * speedToward) / (2 * aMax);
            if (fullSpeedDistance <= remaining) {
                double speedUp = (vMax - speedToward) / aMax;
                double slowDown = vMax / aMax;
                double cruise = (remaining - fullSpeedDistance) / vMax;
                x = add(x, v, direction * aMax, speedUp);
                v = direction * vMax;
                x = add(x, v, 0, cruise);
                add(x, v, -direction * aMax, slowDown);
            } else {
                double peak = Math.sqrt((2 * aMax * remaining + speedToward * speedToward) / 2);
                double speedUp = (peak - speedToward) / aMax;
                double slowDown = peak / aMax;
                x = add(x, v, direction * aMax, speedUp);
                v = direction * peak;
                add(x, v, -direction * aMax, slowDown);
            }
            return;
        }
    }

    /** Appends a constant-acceleration segment and returns where it ends. */
    private double add(double position, double velocity, double acceleration, double duration) {
        if (duration > EPSILON) {
            segments.add(new Segment(position, velocity, acceleration, duration));
        }
        return position + velocity * duration + 0.5 * acceleration * duration * duration;
    }

    private static final class Segment {
        final double position, velocity, acceleration, duration;

        Segment(double position, double velocity, double acceleration, double duration) {
            this.position = position;
            this.velocity = velocity;
            this.acceleration = acceleration;
            this.duration = duration;
        }
    }

    /** A point along the profile. */
    public static final class State {
        private final double position, velocity, acceleration;

        public State(double position, double velocity, double acceleration) {
            this.position = position;
            this.velocity = velocity;
            this.acceleration = acceleration;
        }

        public double getPosition() {
            return position;
        }

        public double getVelocity() {
            return velocity;
        }

        public double getAcceleration() {
            return acceleration;
        }

        @NonNull
        @Override
        public String toString() {
            return String.format(Locale.US, "(pos=%.3f, vel=%.3f, acc=%.3f)", position, velocity, acceleration);
        }
    }
}
