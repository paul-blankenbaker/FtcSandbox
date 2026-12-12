package org.firstinspires.ftc.teamcode.robots;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.shooter.ShooterSubsystem;

public class Queennie implements ShooterSubsystem {
    private final DcMotorEx shooterMotor;

    private final DcMotor feederMotor;

    public Queennie(HardwareMap hardwareMap) {
        shooterMotor = hardwareMap.get(DcMotorEx.class, "shooter");
        shooterMotor.setDirection(DcMotor.Direction.FORWARD);
        feederMotor = hardwareMap.get(DcMotor.class, "shooterFeed");
        shooterMotor.setDirection(DcMotor.Direction.FORWARD);
    }

    @Override
    public double getShooterRPM() {
        return shooterMotor.getVelocity() / QueenieConfig.SHOOTER_COUNTS_PER_REV * 60.0;
    }

    @Override
    public void setShooterPower(double power) {
        shooterMotor.setPower(power);
    }

    @Override
    public void setFeederPower(double power) {
        feederMotor.setPower(power);
    }
}
