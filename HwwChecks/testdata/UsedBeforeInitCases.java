/*
 * Test cases for HWW's "used before INIT" check, in both its forms: the build check in HwwChecks
 * and the lint rule in HwwLint. This file is NOT part of any build, and most of it is deliberately
 * wrong: don't copy from it.
 *
 * To use it after changing either check:
 *   1. Copy this file to TeamCode/src/main/java/org/firstinspires/ftc/teamcode/checkcases/.
 *   2. Build check: run gradlew :TeamCode:compileDebugJavaWithJavac. It must fail with one
 *      "is null until INIT" error on every line marked EXPECT below, once each, and on no other
 *      line.
 *   3. Lint rule: comment out the annotationProcessor line in TeamCode/build.gradle (lint needs the
 *      code to compile), run gradlew :TeamCode:lintDebug, and look for HwwUsedBeforeInit in
 *      TeamCode/build/reports/lint-results-debug.txt: again every EXPECT line and no other.
 *   4. Delete the copy and put the annotationProcessor line back.
 */
package org.firstinspires.ftc.teamcode.checkcases;

import org.firstinspires.ftc.teamcode.commands.Command;
import org.firstinspires.ftc.teamcode.core.BlueAlliance;
import org.firstinspires.ftc.teamcode.core.Display;
import org.firstinspires.ftc.teamcode.core.OpModeCore;
import org.firstinspires.ftc.teamcode.core.RedAlliance;
import org.firstinspires.ftc.teamcode.core.Robot;
import org.firstinspires.ftc.teamcode.core.RobotAuto;
import org.firstinspires.ftc.teamcode.core.RobotContext;
import org.firstinspires.ftc.teamcode.core.RobotTeleOp;
import org.firstinspires.ftc.teamcode.core.TeleOpCore;
import org.firstinspires.ftc.teamcode.hardware.SmartMotor;
import org.firstinspires.ftc.teamcode.utilities.Pose;

import java.util.function.Supplier;

public class UsedBeforeInitCases {
    public static class DemoBot extends Robot {
        public final SmartMotor motor = hardware().motor("lift");   // fine: a robot is built at INIT

        public DemoBot(RobotContext context) {
            super(context);
            display().show("Motor", motor::getPosition);              // fine
        }

        public Command spin() {
            return Command.build().onStart(() -> motor.setPower(1)).requires(motor);
        }

        @Override public Pose getPose() { return new Pose(0, 0, 0); }
        @Override public void setPose(Pose pose) { }
    }

    public abstract static class Shared extends RobotTeleOp<DemoBot> {
        SmartMotor direct = hardware.motor("lift");                              // EXPECT
        Command spin = robot.spin();                                             // EXPECT
        Supplier<Pose> pose = robot::getPose;                                    // EXPECT
        Command viaThis = this.robot.spin();                                     // EXPECT
        Command viaSuper = super.robot.spin();                                   // EXPECT
        Command fine = Command.build().onUpdate(() -> robot.motor.setPower(gamepad1.leftStickY));
        Command anonymous = new Command() {
            @Override public void update() { robot.motor.setPower(gamepad1.rightTrigger); }
            @Override public boolean isDone() { return false; }
        };
        static Supplier<String> staticField = () -> "fine";
        double plain = 3;
        private Command good;
        private final SmartMotor fixed = hardware.motor("fixed");                // EXPECT
        protected Command longOne = robot.spin().withTimeout(2).then(robot.spin()).then(robot.spin()).withTimeout(9);   // EXPECT, once

        {
            display.show("Loops", () -> 1);                                      // EXPECT
        }

        Shared() {
            double stick = gamepad1.leftStickY;                                  // EXPECT
            String hardware = "a local variable called hardware";
            System.out.println(hardware);
        }

        @Override
        protected void onInitialize() {
            good = robot.spin();
            display.show("Stick", () -> gamepad2.leftStickX);
        }

        public static class Red extends Shared implements RedAlliance {
            boolean pressed = gamepad2.aPressed();                               // EXPECT
        }

        public static class Blue extends Shared implements BlueAlliance { }
    }

    public abstract static class Auto extends RobotAuto<DemoBot> {
        Command routineField = robot.spin().withTimeout(2);                      // EXPECT
        @Override protected Pose startPose() { return robot.getPose(); }
        @Override protected Command routine() { return robot.spin(); }
    }

    public static class Plain extends TeleOpCore {
        SmartMotor lift = hardware.motor("lift");                                // EXPECT
        Display.Entry entry = display.put("Mode", "idle");                       // EXPECT
        String display2 = "fine";
        @Override protected void onTick() { lift.setPower(gamepad1.leftStickY); }
    }

    public static class OwnField extends OpModeCore {
        private final String robot = "the team's own field called robot";
        String copy = robot;                                                     // fine: not HWW's
    }

    public static class NotAnOpMode {
        Object hardware = new Object();
        Object copy = hardware;                                                  // fine
    }

    public static class Suppressed extends TeleOpCore {
        @SuppressWarnings("HwwUsedBeforeInit")
        SmartMotor lift = hardware.motor("lift");                                // fine: turned off on the field
        SmartMotor other = hardware.motor("other");                              // EXPECT
    }

    @SuppressWarnings("HwwUsedBeforeInit")
    public static class SuppressedClass extends TeleOpCore {
        SmartMotor lift = hardware.motor("lift");                                // fine: turned off on the class

        SuppressedClass() {
            display.put("Mode", "idle");                                         // fine: turned off on the class
        }
    }
}
