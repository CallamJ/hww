package org.firstinspires.ftc.teamcode.utilities;

import com.qualcomm.robotcore.hardware.DcMotorSimple;

/**
 * Which way a motor or encoder counts: {@code motor.setDirection(Direction.REVERSE)} flips a motor's
 * power and its readings together.
 */
public enum Direction {


    FORWARD(1), REVERSE(-1);

    private int signum;

    Direction(int signum){
        this.signum = signum;
    }


    public DcMotorSimple.Direction toMotorDirection(){
        return this == FORWARD ? DcMotorSimple.Direction.FORWARD : DcMotorSimple.Direction.REVERSE;
    }

    public int toSignum(){
        return signum;
    }
}
