package org.firstinspires.ftc.teamcode.hardware.filters;

/** Transforms a stream of values, one sample per call, e.g. smoothing or rate limiting. */
public interface DataFilter {
	double compute(double value);

	/** Forgets past samples, so the next value starts fresh. */
	default void reset() {
	}

	DataFilter NONE = (value -> value);
}
