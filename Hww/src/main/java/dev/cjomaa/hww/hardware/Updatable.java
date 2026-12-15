package dev.cjomaa.hww.hardware;

/** A component that {@link Hardware} updates once per init or active loop, such as a position control. */
interface Updatable {
    void update();
}
