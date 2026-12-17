package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

@TeleOp(name = "Score")
public class Score extends OpMode {
    private static final double TICKS_PER_INCH = 537.7 / (1.5 * Math.PI);
    private static final int HIGH_TICKS = (int) (28 * TICKS_PER_INCH);

    private enum Step { IDLE, RAISING, RELEASING, LOWERING }

    private DcMotorEx lift;
    private Servo claw;
    private Step step = Step.IDLE;
    private final ElapsedTime timer = new ElapsedTime();

    @Override
    public void init() {
        claw = hardwareMap.get(Servo.class, "claw");
        lift = hardwareMap.get(DcMotorEx.class, "lift");
        lift.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        lift.setTargetPosition(0);
        lift.setTargetPositionTolerance((int) (0.25 * TICKS_PER_INCH));
        lift.setMode(DcMotor.RunMode.RUN_TO_POSITION);
        lift.setPower(1);
    }

    @Override
    public void loop() {
        boolean pressed = gamepad2.yWasPressed();
        switch (step) {
            case IDLE:
                if (pressed) {
                    lift.setTargetPosition(HIGH_TICKS);
                    step = Step.RAISING;
                }
                break;
            case RAISING:
                if (!lift.isBusy()) {
                    claw.setPosition(0.2);
                    timer.reset();
                    step = Step.RELEASING;
                }
                break;
            case RELEASING:
                if (timer.seconds() >= 0.3) {
                    lift.setTargetPosition(0);
                    step = Step.LOWERING;
                }
                break;
            case LOWERING:
                if (!lift.isBusy()) {
                    step = Step.IDLE;
                }
                break;
        }
    }
}
