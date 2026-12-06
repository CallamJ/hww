package org.firstinspires.ftc.teamcode.core;

import com.qualcomm.robotcore.hardware.HardwareMap;
import org.firstinspires.ftc.teamcode.hardware.Hardware;
import org.firstinspires.ftc.teamcode.utilities.FieldSymmetry;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.Objects;

/**
 * Everything on one robot, set up once and shared by every opmode that names it. The framework
 * builds a fresh one for each opmode run, before {@code onInitialize()}:
 * <pre>{@code
 * public class Chip extends PedroRobot {          // or Robot, without Pedro
 *     public final SmartMotor intake;
 *
 *     public Chip(RobotContext context) {
 *         super(context, Constants::create);
 *         intake = hardware().motor("intake");
 *     }
 *
 *     @Override protected FieldSymmetry fieldSymmetry() { return FieldSymmetry.MIRROR_Y; }
 * }
 *
 * public abstract class MainTeleOp extends RobotTeleOp<Chip> { ... }   // robot.intake, robot.drive.lineTo(..)
 * }</pre>
 * A robot class needs a constructor taking a {@link RobotContext}, as above; the framework calls
 * it. A missing device fails here, at INIT, naming the device.
 * <p>
 * Mechanisms take their hardware and work in their own units (a turret's angle, a lift's height).
 * Logic that needs the field, like aiming at a goal, belongs here, where {@link #getPose()} and
 * {@link #getAlliance()} are plain calls, usually as a command that requires the mechanism.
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

    /** Runs every loop after start, before the opmode's {@code onTick()}. */
    public void update() {
    }

    /** The framework's step each loop; {@link PedroRobot} updates its follower first. */
    void frameworkUpdate(boolean started) {
        if (started) {
            update();
        }
    }

    /** @return where the robot is on the field, or null if it doesn't track that. */
    public Pose getPose() {
        return null;
    }

    /** Moves the robot's idea of where it is, e.g. to an auto's start pose. */
    public void setPose(Pose pose) {
    }

    /**
     * How this season's field maps one alliance's half onto the other's, for {@link #fromRed} and
     * {@link #fromBlue}. Override it once in your robot. Null (the default) makes those throw.
     */
    protected FieldSymmetry fieldSymmetry() {
        return null;
    }

    /**
     * @return {@code redPose}, written for the red alliance, on this run's alliance: unchanged on
     * red, mapped by {@link #fieldSymmetry()} on blue. For example
     * {@code startPose() { return robot.fromRed(START); }}. A {@link PedroRobot}'s paths map all
     * their poses at once with {@code robot.drive.fromRed()}.
     */
    public final Pose fromRed(Pose redPose) {
        return forAlliance(Alliance.RED, redPose);
    }

    /**
     * The field heading, in degrees, that red's drivers face from their station: pushing the stick
     * up drives this way in field-centric teleop. For example 90 if they face +y. Override it once
     * in your robot, with {@link #fieldSymmetry()}, which gives blue's. Not set (the default) makes
     * {@link #driverHeading()} throw.
     */
    protected double redDriverHeading() {
        return Double.NaN;
    }

    /** @return the field heading this run's drivers face, in degrees; see {@link #redDriverHeading()}. */
    public final double driverHeading() {
        double red = redDriverHeading();
        if (Double.isNaN(red)) {
            throw new IllegalStateException(getClass().getSimpleName() + " doesn't say which way its drivers face, "
                    + "so field-centric driving can't tell which way is forward. Override redDriverHeading() in "
                    + getClass().getSimpleName() + ", e.g. to return 90 if red's drivers face +y.");
        }
        return fromRed(new Pose(0, 0, red)).heading();
    }

    /** @return {@code bluePose}, written for the blue alliance, on this run's alliance; see {@link #fromRed}. */
    public final Pose fromBlue(Pose bluePose) {
        return forAlliance(Alliance.BLUE, bluePose);
    }

    private Pose forAlliance(Alliance writtenFor, Pose pose) {
        Objects.requireNonNull(pose, "pose");
        FieldSymmetry symmetry = fieldSymmetry();
        if (symmetry == null) {
            throw new IllegalStateException(getClass().getSimpleName() + " doesn't say how the field maps between "
                    + "alliances, so a pose can't be moved to the other side. Override fieldSymmetry() in "
                    + getClass().getSimpleName() + ", e.g. to return FieldSymmetry.MIRROR_Y.");
        }
        return getAlliance() == writtenFor ? pose : symmetry.apply(pose);
    }
}
