package org.firstinspires.ftc.teamcode.core.implementations;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import dev.cjomaa.hww.core.TeleOpCore;
import dev.cjomaa.hww.hardware.HubPositionControl;
import dev.cjomaa.hww.hardware.SmartServo;
import dev.cjomaa.hww.hardware.gobilda.GoBilda;

@TeleOp(name = "Score")
public class Score extends TeleOpCore {
    private enum Step { IDLE, RAISING, RELEASING, LOWERING }

    private HubPositionControl lift;
    private SmartServo claw;
    private Step step = Step.IDLE;
    private final ElapsedTime timer = new ElapsedTime();

    @Override
    protected void onInitialize() {
        claw = hardware.servo("claw");
        lift = hardware.motor("lift").hubPositionControl()
                .unitsPerTick(GoBilda.yellowJacket(312)
                        .spool(1.5, DistanceUnit.INCH).inchesPerTick())
                .tolerance(0.25)
                .build();
        lift.resetPosition(0);
        lift.setTarget(0);
    }

    @Override
    protected void onTick() {
        switch (step) {
            case IDLE:
                if (gamepad2.yPressed()) {
                    lift.setTarget(28);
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
                    lift.setTarget(0);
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
