package org.firstinspires.ftc.teamcode.core;

/** Which alliance an opmode plays for. */
public enum Alliance {
    RED,
    BLUE;

    /**
     * @return {@code red} on the red alliance, {@code blue} on the blue one, e.g.
     * {@code alliance.pick(RED_GOAL_TAG, BLUE_GOAL_TAG)}. For poses, write red's only and use
     * {@code robot.fromRed(pose)}, or {@code robot.drive.fromRed()} for a path.
     */
    public <T> T pick(T red, T blue) {
        return this == RED ? red : blue;
    }

    public Alliance opposite() {
        return this == RED ? BLUE : RED;
    }

    /**
     * @return the alliance {@code opMode} is marked with ({@link RedAlliance} or
     * {@link BlueAlliance}). Throws, naming the opmode and the fix, if it's marked with neither or both.
     */
    static Alliance ofOpMode(Object opMode) {
        boolean red = opMode instanceof RedAlliance;
        boolean blue = opMode instanceof BlueAlliance;
        if (red != blue) {
            return red ? RED : BLUE;
        }
        String name = opMode.getClass().getName();
        name = name.substring(name.lastIndexOf('.') + 1).replace('$', '.');
        throw new IllegalStateException(red
                ? name + " implements both RedAlliance and BlueAlliance; give it one."
                : name + " doesn't say which alliance it plays for. Add implements RedAlliance or implements "
                + "BlueAlliance to it, or override alliance().");
    }
}
