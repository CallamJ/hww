package org.firstinspires.ftc.teamcode.core;

import com.qualcomm.robotcore.hardware.HardwareMap;
import org.firstinspires.ftc.teamcode.hardware.Hardware;

/** What a {@link Robot} is built from: this opmode run's hardware, display and alliance. */
public final class RobotContext {
    private final Hardware hardware;
    private final HardwareMap hardwareMap;
    private final Display display;
    private final Alliance alliance;

    RobotContext(Hardware hardware, HardwareMap hardwareMap, Display display, Alliance alliance) {
        this.hardware = hardware;
        this.hardwareMap = hardwareMap;
        this.display = display;
        this.alliance = alliance;
    }

    public Hardware hardware() {
        return hardware;
    }

    /** The SDK hardware map, for libraries that need it, such as Pedro's {@code Constants.create(hardwareMap)}. */
    public HardwareMap hardwareMap() {
        return hardwareMap;
    }

    public Display display() {
        return display;
    }

    public Alliance getAlliance() {
        return alliance;
    }
}
