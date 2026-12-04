package org.firstinspires.ftc.teamcode.core.implementations;

import org.firstinspires.ftc.teamcode.core.Alliance;
import org.firstinspires.ftc.teamcode.core.Display;
import org.firstinspires.ftc.teamcode.core.Robot;
import org.firstinspires.ftc.teamcode.core.RobotContext;
import org.firstinspires.ftc.teamcode.utilities.Pose;

/** TEMPORARY, for the HWW check opmodes: a robot with no devices that records what the framework does to it. */
public class CheckRobot extends Robot {
    public final Alliance builtFor;
    public int updates;
    public int poseSets;
    public Pose pose;
    public Runnable onUpdate = () -> { };

    public CheckRobot(RobotContext context) {
        super(context);
        builtFor = getAlliance();
    }

    @Override
    public void update() {
        updates++;
        onUpdate.run();
    }

    @Override
    public Pose getPose() {
        return pose;
    }

    @Override
    public void setPose(Pose pose) {
        this.pose = pose;
        poseSets++;
    }

    /** Display access for the check opmodes. */
    public Display screen() {
        return display();
    }
}
