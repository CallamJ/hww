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
}
