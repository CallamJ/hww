package dev.cjomaa.hww.core;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.OpModeManagerImpl.ForceStopException;
import dev.cjomaa.hww.hardware.PositionControl;
import dev.cjomaa.hww.utilities.Pose;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Defines which measurements HWW samples in auto and restores in teleop. Declare once in the robot class.
 * <pre>{@code
 * public static final MatchStateConfig<MyRobot> MATCH = MatchStateConfig.builder(MyRobot.class)
 *         .pose()
 *         .position("Lift (in)", r -> r.lift)
 *         .value("Count", r -> r.count, (r, n) -> r.count = n)
 *         .maxAgeSeconds(30)
 *         .build();
 * }</pre>
 * Return the same object from {@link RobotAuto#matchStateConfig()} and {@link RobotTeleOp#matchStateConfig()}.
 * The auto samples at the end of each active loop. By default only the next user INIT can
 * use the last sample after STOP. A {@link MatchStatePolicy} can keep it for a later INIT.
 * Teleop restores it before {@code onInitialize()}. Nothing is written to disk.
 * <p>
 * The configuration can be shared across runs. Always use the robot passed to each function.
 * Never capture a particular robot, opmode or device in a lambda.
 */
public final class MatchStateConfig<R extends Robot> {
    private final Class<R> robotType;
    private final List<Field<R, ?>> fields;
    private final double maxAgeSeconds;
    private final MatchStatePolicy policy;
    private final boolean includesPose;
    // Match by identity without keeping the auto or its callbacks in the pending sample.
    private final Object key = new Object();

    private MatchStateConfig(Builder<R> builder) {
        robotType = builder.robotType;
        fields = new ArrayList<>(builder.fields);
        maxAgeSeconds = builder.maxAgeSeconds;
        policy = builder.policy;
        includesPose = builder.includesPose;
    }

    /** Starts a configuration for this robot class. No values are included by default. */
    public static <R extends Robot> Builder<R> builder(Class<R> robotType) {
        return new Builder<>(robotType);
    }

    public static final class Builder<R extends Robot> {
        private final Class<R> robotType;
        private final List<Field<R, ?>> fields = new ArrayList<>();
        private double maxAgeSeconds = 30;
        private MatchStatePolicy policy;
        private boolean includesPose;

        private Builder(Class<R> robotType) {
            this.robotType = Objects.requireNonNull(robotType, "robotType");
        }

        /** Carry the field pose. A restored pose takes the place of teleop's startPose(). */
        public Builder<R> pose() {
            value("Pose", Robot::getPose, Robot::setPose);
            includesPose = true;
            return this;
        }

        /**
         * Carry a relative control's measured position in mechanism units. Calls
         * {@link PositionControl#resetPosition} on the fresh control, before it has a target.
         * Leave controls with absolute sensors out.
         */
        public Builder<R> position(String name, Function<R, PositionControl> control) {
            Objects.requireNonNull(control, "control");
            return value(name, r -> control.apply(r).getPosition(), (r, position) -> {
                PositionControl fresh = control.apply(r);
                if (!Double.isFinite(fresh.getPosition())) {
                    throw new IllegalStateException("The new position reading isn't finite");
                }
                fresh.resetPosition(position);
            });
        }

        /**
         * Read a value from the auto robot and apply it once to the teleop robot. Use a primitive
         * or its boxed type, String, enum constant or HWW Pose. A missing, non-finite or unsupported
         * value makes the entire sample unusable. Keep reads quick and setters free of motion.
         * The name identifies the value in errors and must be unique within the config.
         */
        public <T> Builder<R> value(String name, Function<R, T> getter, BiConsumer<R, T> setter) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("A handoff value needs a name");
            }
            for (Field<R, ?> field : fields) {
                if (field.name.equals(name)) {
                    throw new IllegalArgumentException("Duplicate handoff value: " + name);
                }
            }
            fields.add(new Field<>(name, Objects.requireNonNull(getter, "getter"),
                    Objects.requireNonNull(setter, "setter")));
            return this;
        }

        /** Longest time from the last sample to teleop INIT, in seconds (default 30). */
        public Builder<R> maxAgeSeconds(double seconds) {
            if (!Double.isFinite(seconds) || seconds <= 0) {
                throw new IllegalArgumentException("maxAgeSeconds must be finite and positive");
            }
            maxAgeSeconds = seconds;
            return this;
        }

        /**
         * Selects the policy for each user INIT while a sample is valid. By default, the next user INIT
         * restores the sample for a matching teleop or discards it. {@link MatchStatePolicy} can retain the
         * sample until a later INIT without extending its lifetime.
         */
        public Builder<R> policy(MatchStatePolicy policy) {
            this.policy = Objects.requireNonNull(policy, "policy");
            return this;
        }

        /** Build once and share the result between the two opmodes. */
        public MatchStateConfig<R> build() {
            if (fields.isEmpty()) {
                throw new IllegalStateException("MatchStateConfig needs a pose, position or value");
            }
            return new MatchStateConfig<>(this);
        }
    }

    private static final class Field<R, T> {
        final String name;
        final Function<R, T> getter;
        final BiConsumer<R, T> setter;

        Field(String name, Function<R, T> getter, BiConsumer<R, T> setter) {
            this.name = name;
            this.getter = getter;
            this.setter = setter;
        }

        @SuppressWarnings("unchecked") // Same configuration, same index, written only by this getter.
        void restore(R robot, Object value) {
            try {
                setter.accept(robot, (T) value);
            } catch (ForceStopException e) {
                throw e;
            } catch (RuntimeException e) {
                throw new IllegalStateException("Couldn't restore handoff value " + name + ": " + e.getMessage(), e);
            }
        }
    }

    /** Published only once, after the auto has stopped writing it. */
    static final class Snapshot {
        final Object key;
        final Class<? extends OpMode> source;
        final MatchStatePolicy policy;
        final double maxAgeSeconds;
        final Class<?> robotType;
        final Alliance alliance;
        final Object[] values;
        long sampledNanos;
        double autoRunSeconds;
        boolean routineCompleted;
        int interveningOpModes;
        String problem = "no completed auto loop";

        Snapshot(MatchStateConfig<?> config, Class<? extends OpMode> source, Robot robot) {
            this.key = config.key;
            this.source = source;
            this.policy = config.policy;
            this.maxAgeSeconds = config.maxAgeSeconds;
            this.robotType = robot.getClass();
            this.alliance = robot.getAlliance();
            this.values = new Object[config.fields.size()];
        }

        String invalidReason(double age) {
            if (problem != null) return problem;
            if (age < 0 || age > maxAgeSeconds) {
                return String.format(Locale.US, "expired (%.1f s old)", age);
            }
            return null;
        }
    }

    void sample(R robot, Snapshot snapshot, long now) {
        for (int i = 0; i < fields.size(); i++) {
            Field<R, ?> field = fields.get(i);
            Object value;
            try {
                value = field.getter.apply(robot);
            } catch (ForceStopException e) {
                throw e;
            } catch (RuntimeException e) {
                snapshot.problem = field.name + " read failed: " + e;
                return;
            }
            String problem = invalidValue(value);
            if (problem != null) {
                snapshot.problem = "invalid " + field.name + " (" + problem + ")";
                return;
            }
            snapshot.values[i] = value;
        }
        snapshot.sampledNanos = now;
        snapshot.problem = null;
    }

    private static String invalidValue(Object value) {
        if (value == null) return "null";
        if (value instanceof Double || value instanceof Float) {
            return Double.isFinite(((Number) value).doubleValue()) ? null : value.toString();
        }
        if (value.getClass() == Pose.class) {
            Pose pose = (Pose) value;
            return Double.isFinite(pose.x()) && Double.isFinite(pose.y()) && Double.isFinite(pose.z())
                    && Double.isFinite(pose.yaw()) && Double.isFinite(pose.pitch()) && Double.isFinite(pose.roll())
                            ? null : "non-finite pose";
        }
        if (value instanceof String || value instanceof Enum<?> || value instanceof Boolean
                || value instanceof Character || value instanceof Integer || value instanceof Long
                || value instanceof Short || value instanceof Byte) {
            return null;
        }
        return "unsupported " + value.getClass().getSimpleName();
    }

    String mismatch(Robot robot, Snapshot snapshot) {
        if (snapshot.robotType != robot.getClass() || snapshot.robotType != robotType) return "different robot";
        if (snapshot.alliance != robot.getAlliance()) return "previous auto was " + snapshot.alliance;
        if (snapshot.key != key) return "different handoff";
        return null;
    }

    boolean includesPose() {
        return includesPose;
    }

    void restore(R robot, Snapshot snapshot) {
        for (int i = 0; i < fields.size(); i++) {
            fields.get(i).restore(robot, snapshot.values[i]);
        }
    }
}
