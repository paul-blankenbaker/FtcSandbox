package org.firstinspires.ftc.teamcode.shooter;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.robots.Buzzy;
import org.firstinspires.ftc.teamcode.robots.Queennie;
import org.firstinspires.ftc.teamcode.utils.PowerVoltageCalculator;

@TeleOp(name = "Mr B: Shooter Tune", group = "Robot")
// @Disabled
public class ShooterTuneTelop extends OpMode {
    private ShooterSubsystem shooter;
    private PowerVoltageCalculator voltageCalculator;
    private boolean isShooterRunning;

    private double shooterVolts;
    private double shooterPower;
    private double currentRpm;
    private double previousRpm;
    private int shooterInRangeCount;
    private int shooterLostLockCount;
    private long shooterLostLockTime;
    private long shooterGotLockTime;
    private double currentShooterError;

    private long updateTime;
    private long previousUpdateTime;

    private long updateDeltaTime;


    @Override
    public void init() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        switch (ShooterConfig.ROBOT_CHOICE) {
            case BUZZY:
                shooter = new Buzzy(hardwareMap);
                break;
            case QUEENIE:
                shooter = new Queennie(hardwareMap);
                break;
            default:
                throw new IllegalStateException("Unknown robot choice: " + ShooterConfig.ROBOT_CHOICE);
        }
        voltageCalculator = new PowerVoltageCalculator(hardwareMap.voltageSensor);
    }

    @Override
    public void loop() {
        voltageCalculator.update();

        updateShooterControl();
        updateFeederControl();

        addData(telemetry);
    }

    public void addData(Telemetry telemetry) {
        telemetry.addData("Shooter RPM", "%.1f", currentRpm);
        boolean locked = (shooterInRangeCount > 3);
        telemetry.addData("Shooter Locked", locked);

        telemetry.addData("Shooter RPM Error", "%.0f", currentShooterError, "%.3f");
        telemetry.addData("Shooter Voltage", "%.3f", shooterVolts);
        telemetry.addData("Shooter Power", "%.3f", shooterPower);
        double sps = (updateDeltaTime > 0) ? (1.0e9 / updateDeltaTime) : 0.0;
        telemetry.addData("Samples/Sec", "%.1f", sps);
        telemetry.addData("Shooter In Range Count", shooterInRangeCount);
        double lockTime = locked ? ((shooterGotLockTime - shooterLostLockTime) * 1e-9) : 0.0;
        telemetry.addData("Shooter Time to Lock", "%.3f", lockTime);
        voltageCalculator.addData(telemetry);
    }

    private void updateShooterControl() {
        if (gamepad1.rightBumperWasPressed()) {
            isShooterRunning = !isShooterRunning;
            if (isShooterRunning) {
                shooterLostLockTime = shooterGotLockTime = System.nanoTime();
                shooterInRangeCount = shooterLostLockCount = 0;
                currentShooterError = ShooterConfig.SHOOTER_TARGET_RPM - shooter.getShooterRPM();
            }
        }
        updateTime = System.nanoTime();
        updateDeltaTime = updateTime - previousUpdateTime;
        previousUpdateTime = updateTime;
        previousRpm = currentRpm;
        currentRpm = shooter.getShooterRPM();
        if (isShooterRunning) {
            shooterVolts = computeShooterVolts();
        } else {
            shooterVolts = 0.0;
        }
        shooterPower = voltageCalculator.voltageToPower(shooterVolts);
        shooter.setShooterPower(shooterPower);
    }

    private double computeShooterVolts() {

        // Compute RPM error (how far off target we are)
        currentShooterError = ShooterConfig.SHOOTER_TARGET_RPM - currentRpm;

        if (Math.abs(currentShooterError) <= ShooterConfig.SHOOTER_RPM_TOLERANCE) {
            // To help handle momentary "blips",
            if (shooterLostLockCount >= 3) {
                shooterInRangeCount = 0;
            }
            if (shooterInRangeCount == 0) {
                shooterGotLockTime = updateTime;
            }
            shooterLostLockCount = 0;
            shooterInRangeCount++;

            // Need to think about this. This effectively says that once you've locked onto the
            // target speed, then turn off PID and only put out F (pre-determined volts at target)
//            if (shooterInRangeCount >= 5) {
//                // Once ramped up to speed, just hold steady voltage output
//                setShooterVolts(ShooterConfig.SHOOTER_KF_VOLTS);
//                return;
//            }
        } else {
            // Shooter no longer locked onto good speed, let PID quickly adjust
            if (shooterLostLockCount == 0) {
                shooterLostLockTime = updateTime;
            }
            shooterLostLockCount++;
            // To help handle momentary "blips", don't touch the in range counts until we've
            // had a few lost locks in a row
            if (shooterLostLockCount >= 3) {
                shooterInRangeCount = 0;
            }
        }

        // Also compute previous error to compute derivative
        double previousShooterError = ShooterConfig.SHOOTER_TARGET_RPM - previousRpm;

        double f = ShooterConfig.SHOOTER_KF_VOLTS; // Determine experimentally
        double p = currentShooterError * ShooterConfig.SHOOTER_KP;

        // Compute derivative in terms of change of error per second (maybe we should do it in
        // terms of milliseconds - you need very, very small Kd values)
        double dt = (updateDeltaTime * 1e-9);
        double d = ShooterConfig.SHOOTER_KD * (currentShooterError - previousShooterError) / dt;

        // We don't really want to wait on I in PIDF to accumulate, so we don't use it and leave it at 0
        double i = 0;

        // Join the PIDF terms together to form the final output voltage and range check.
        // When tuning, start with Kp, Kd, and Ki set to 0, get Kf so until the output RPM
        // matches what you want, then introduce some Kp to get there more quickly. You may
        // not need Kd unless you have oscillation issues in order to keep it quick. You
        // shouldn't need I at all as it takes time to accumulate and may be too slow to help
        double volts = p + i + d + f;
        if (volts < 0.0) {
            // Don't allow negative rotation
            volts = 0.0;
        }
        return volts;
    }

    private void updateFeederControl() {
        if (gamepad1.right_trigger_pressed) {
            shooter.setFeederPower(voltageCalculator.voltageToPower(ShooterConfig.FEEDER_VOLTS));
        } else {
            shooter.setFeederPower(0.0);
        }
    }

}
