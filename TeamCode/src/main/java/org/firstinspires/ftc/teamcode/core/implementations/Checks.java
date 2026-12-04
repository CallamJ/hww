package org.firstinspires.ftc.teamcode.core.implementations;

import org.firstinspires.ftc.teamcode.core.Display;

/**
 * TEMPORARY, for the HWW check opmodes: results in a "Checks" section. PASS and FAIL are decided by
 * the code; LOOK means check it with your own eyes; SKIP says what's needed to run it. Failures also
 * go to the log.
 */
final class Checks {
    private final Display display;
    private final Display.Section section;

    Checks(Display display) {
        this.display = display;
        this.section = display.section("Checks");
    }

    void check(String name, boolean ok, String detail) {
        if (ok) {
            section.put(name, "PASS " + detail);
        } else {
            section.put(name, "FAIL " + detail);
            display.log.error(name + ": " + detail);
        }
    }

    void look(String name, String what) {
        section.put(name, "LOOK " + what);
    }

    void skip(String name, String why) {
        section.put(name, "SKIP " + why);
    }

    void info(String name, String what) {
        section.put(name, what);
    }
}
