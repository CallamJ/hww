package dev.cjomaa.hww.hardware;

/** Something {@link Hardware} runs once per loop, e.g. a {@link PositionControl}. */
interface Updatable {
    void update();
}
