package dev.cjomaa.hww.core;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import java.util.Objects;

/**
 * Decides what to do with a valid, unexpired auto sample at each user INIT.
 * A policy belongs to the sending {@link MatchStateConfig}. It can run even for opmodes outside
 * HWW, on the SDK event loop. Use only the supplied information and return immediately.
 * <pre>{@code
 * import static dev.cjomaa.hww.core.MatchStatePolicy.Decision.*;
 *
 * // In MatchStateConfig.builder(...):
 * .policy((snapshot, next) -> {
 *     if (snapshot.autoRunSeconds() < 5) return DISCARD.because("short test run");
 *     if (next.is(DiagnosticTeleOp.class)) return KEEP;
 *     return DEFAULT;
 * })
 * }</pre>
 */
@FunctionalInterface
public interface MatchStatePolicy {
    Decision decide(Snapshot snapshot, NextOpMode next);

    /** Facts about the last completed auto loop and the time since then, as of this INIT. */
    final class Snapshot {
        private final Class<? extends OpMode> autoClass;
        private final Alliance alliance;
        private final double ageSeconds;
        private final double autoRunSeconds;
        private final boolean routineCompleted;
        private final int interveningOpModes;

        Snapshot(MatchStateConfig.Snapshot sample, double ageSeconds) {
            this.autoClass = sample.source;
            this.alliance = sample.alliance;
            this.ageSeconds = ageSeconds;
            this.autoRunSeconds = sample.autoRunSeconds;
            this.routineCompleted = sample.routineCompleted;
            this.interveningOpModes = sample.interveningOpModes;
        }

        /** The concrete class selected by the driver for autonomous. */
        public Class<? extends OpMode> autoClass() {
            return autoClass;
        }

        public Alliance alliance() {
            return alliance;
        }

        /** Seconds since sampling. Keeping the sample never restarts this clock. */
        public double ageSeconds() {
            return ageSeconds;
        }

        /** Seconds from scheduling the auto routine through the sampled loop. */
        public double autoRunSeconds() {
            return autoRunSeconds;
        }

        /** Whether the routine finished normally by that loop. A cancellation doesn't count. */
        public boolean routineCompleted() {
            return routineCompleted;
        }

        /** How many earlier user INITs kept the sample. Zero on the first decision. */
        public int interveningOpModes() {
            return interveningOpModes;
        }
    }

    /** The opmode being initialized. No robot or hardware from either run is exposed. */
    final class NextOpMode {
        private final Class<? extends OpMode> type;
        private final boolean canRestore;

        NextOpMode(Class<? extends OpMode> type, boolean canRestore) {
            this.type = type;
            this.canRestore = canRestore;
        }

        /** True for the named class and its subclasses. */
        public boolean is(Class<? extends OpMode> opMode) {
            return opMode.isAssignableFrom(type);
        }

        public Class<? extends OpMode> opModeClass() {
            return type;
        }

        /** True only for a teleop using the same configuration, robot class and alliance. */
        public boolean canRestore() {
            return canRestore;
        }
    }

    /** Return one of these constants, optionally with a short reason for the hub log. */
    final class Decision {
        enum Action { DEFAULT, KEEP, DISCARD, RESTORE }

        /** Restore if eligible, otherwise discard. */
        public static final Decision DEFAULT = new Decision(Action.DEFAULT, null);
        /** Start fresh and reconsider the original sample on the next user INIT. */
        public static final Decision KEEP = new Decision(Action.KEEP, null);
        /** Start fresh and forget the sample. */
        public static final Decision DISCARD = new Decision(Action.DISCARD, null);
        /** Restores the sample for a compatible teleop and discards it if the compatibility check fails. */
        public static final Decision RESTORE = new Decision(Action.RESTORE, null);

        final Action action;
        final String reason;

        private Decision(Action action, String reason) {
            this.action = action;
            this.reason = reason;
        }

        /** A copy with an explanation, e.g. {@code KEEP.because("checking sensors")}. */
        public Decision because(String reason) {
            return new Decision(action, Objects.requireNonNull(reason, "reason"));
        }
    }
}
