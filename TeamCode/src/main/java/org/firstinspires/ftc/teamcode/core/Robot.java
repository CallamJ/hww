package org.firstinspires.ftc.teamcode.core;

import com.qualcomm.robotcore.hardware.HardwareMap;
import org.firstinspires.ftc.teamcode.hardware.Hardware;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.Objects;

/**
 * Everything on one robot, set up once and shared by every opmode that names it. The framework
 * builds a fresh one for each opmode run, before {@code onInitialize()}:
 * <pre>{@code
 * public class Chip extends Robot {
 *     public final Turret turret;
 *     public final Follower follower;
 *
 *     public Chip(RobotContext context) {
 *         super(context);
 *         turret = new Turret(hardware().expansionHub(), ...);
 *         follower = Constants.create(hardwareMap());
 *     }
 *
 *     @Override public void update() { follower.update(); }
 *     @Override public Pose getPose() { return Pose.fromPedro(follower.pose()); }
 *     @Override public void setPose(Pose pose) { follower.setPose(pose.toPedro()); }
 * }
 *
 * public abstract class MainTeleOp extends RobotTeleOp<Chip> { ... }   // robot.turret, robot.follower
 * }</pre>
 * A robot class needs a constructor taking a {@link RobotContext}, as above; the framework calls
 * it. A missing device fails here, at INIT, naming the device.
 */
public abstract class Robot {
    private final RobotContext context;

    protected Robot(RobotContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    protected final Hardware hardware() {
        return context.hardware();
    }

    /** The SDK hardware map, for libraries that need it, such as Pedro's {@code Constants.create(hardwareMap())}. */
    protected final HardwareMap hardwareMap() {
        return context.hardwareMap();
    }

    /** What the robot shows on the Driver Station and Panels; see {@link Display}. */
    protected final Display display() {
        return context.display();
    }

    /** The alliance this opmode run plays for. */
    public final Alliance getAlliance() {
        return context.getAlliance();
    }

    /** Runs every loop after start, before the opmode's {@code onTick()}; e.g. {@code follower.update()}. */
    public void update() {
    }

    /** @return where the robot is on the field, or null if it doesn't track that. */
    public Pose getPose() {
        return null;
    }

    /** Moves the robot's idea of where it is, e.g. to an auto's start pose. */
    public void setPose(Pose pose) {
    }
}
