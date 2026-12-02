package org.firstinspires.ftc.teamcode.core;

/** Which alliance an opmode plays for. */
public enum Alliance {
    RED,
    BLUE;

    /** @return {@code red} on the red alliance, {@code blue} on the blue one, e.g. {@code alliance.pick(RED_START, BLUE_START)}. */
    public <T> T pick(T red, T blue) {
        return this == RED ? red : blue;
    }

    public Alliance opposite() {
        return this == RED ? BLUE : RED;
    }
}
