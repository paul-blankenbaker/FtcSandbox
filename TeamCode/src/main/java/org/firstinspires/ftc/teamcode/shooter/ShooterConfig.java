package org.firstinspires.ftc.teamcode.shooter;

import com.acmerobotics.dashboard.config.Config;

@Config
public class ShooterConfig {

    public static RobotChoices ROBOT_CHOICE = RobotChoices.BUZZY;
    public static double SHOOTER_TARGET_RPM = 2790.0;
    public static double SHOOTER_KF_VOLTS = 6.15;
    public static double SHOOTER_KP = 0.007;
    public static double SHOOTER_KD = 0.0;
    // How close actual RPM must be within target RPM to be considered good
    public static double SHOOTER_RPM_TOLERANCE = 150;
    public static double FEEDER_VOLTS = 4.5;

    enum RobotChoices {
        BUZZY, QUEENIE
    }
}
