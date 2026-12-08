
/* Created by Phil Malone. 2023.
    This class illustrates my simplified Odometry Strategy.
    It implements basic straight line motions but with heading and drift controls to limit drift.
    See the readme for a link to a video tutorial explaining the operation and limitations of the code.
 */

package org.firstinspires.ftc.teamcode;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.NormalizedColorSensor;
import com.qualcomm.robotcore.hardware.NormalizedRGBA;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.HelperFiles.ShooterPID;
import org.firstinspires.ftc.teamcode.HelperFiles.SimplifiedOdometryRobot;

/*
 * This OpMode illustrates an autonomous opmode using simple Odometry
 * All robot functions are performed by an external "Robot" class that manages all hardware interactions.
 * Pure Drive or Strafe motions are maintained using two Odometry Wheels.
 * The IMU gyro is used to stabilize the heading during all motions
 */

@Config
@Autonomous(name="BIOBUZZ AUTO", group = "AUTO")
public class BIOBUZZ_AUTO extends LinearOpMode
{
    public static double SHOOT_RPM = 2600;
    public static double READY_TOLERANCE = 75;
    public static double SHOT_DROP_RPM = 150;
    public static double TRANSFER_POWER = 1;
    public static double INTAKE_POWER = 0.8;
    public static double EMPTY_TIME = 2.0;
    public static double SPINUP_TIMEOUT = 3;
    public static double SHOOT_TIMEOUT = 8;

    static final double SHOOTER_TICKS_PER_REV = 28;

    // get an instance of the "Robot" class.
    private SimplifiedOdometryRobot robot = new SimplifiedOdometryRobot(this);

    DcMotor intakeMotor;
    DcMotor transferMotor;
    DcMotorEx shooterMotor;
    DcMotorEx turretMotor;
    Servo flowerServo2;
    NormalizedColorSensor colorSensor;

    ShooterPID shooterPID = new ShooterPID();
    double shooterRPM = 0;
    int shotsFired = 0;

    @Override public void runOpMode()
    {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        // Initialize the robot hardware & Turn on telemetry
        robot.initialize(true);
        initShooter();

        // Wait for driver to press start
        telemetry.addData(">", "Touch Play to run Auto");
        telemetry.update();

        waitForStart();

        robot.resetHeading();  // Reset heading to set a baseline for Auto

        // Run Auto if stop was not pressed.
        if (opModeIsActive())
        {
            robot.drive(12, 0.70, 0.25); //0.25
            shootAll();
        }
    }

    private void initShooter() {
        intakeMotor = hardwareMap.get(DcMotor.class, "Intake Motor");
        transferMotor = hardwareMap.get(DcMotor.class, "Transfer");
        shooterMotor = hardwareMap.get(DcMotorEx.class, "Shooter");
        turretMotor = hardwareMap.get(DcMotorEx.class, "Turret");
        flowerServo2 = hardwareMap.get(Servo.class, "flower2");
        colorSensor = hardwareMap.get(NormalizedColorSensor.class, "colorSensor");

        transferMotor.setDirection(DcMotor.Direction.REVERSE);

        shooterMotor.setDirection(DcMotorEx.Direction.REVERSE);
        shooterMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        shooterMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        turretMotor.setDirection(DcMotorEx.Direction.FORWARD);
        turretMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        turretMotor.setTargetPosition(0);
        turretMotor.setMode(DcMotor.RunMode.RUN_TO_POSITION);
        turretMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        if (!BIOBUZZ_TELEOP.FLOWER_TESTING) {
            flowerServo2.setPosition(BIOBUZZ_TELEOP.FLOWER2_LEFT_TRIGGER_POS);
        }
    }

    public void shootAll() {
        ElapsedTime totalTimer = new ElapsedTime();
        ElapsedTime emptyTimer = new ElapsedTime();
        boolean feeding = false;
        boolean shotArmed = false;
        shotsFired = 0;
        shooterPID.reset();
        turretMotor.setPower(0.5);

        while (opModeIsActive() && totalTimer.seconds() < SHOOT_TIMEOUT) {
            updateShooter(SHOOT_RPM);

            boolean atSpeed = Math.abs(shooterRPM - SHOOT_RPM) < READY_TOLERANCE;
            if (atSpeed) {
                shotArmed = true;
            } else if (shotArmed && shooterRPM < SHOOT_RPM - SHOT_DROP_RPM) {
                shotsFired++;
                shotArmed = false;
            }

            if (atSpeed || totalTimer.seconds() > SPINUP_TIMEOUT) {
                feeding = true;
            }

            if (feeding) {
                transferMotor.setPower(TRANSFER_POWER);
                intakeMotor.setPower(INTAKE_POWER);
            }

            boolean ballSeen = ballAtTop();
            if (!feeding || ballSeen) {
                emptyTimer.reset();
            }

            telemetry.addData("Shooter Target RPM: ", SHOOT_RPM);
            telemetry.addData("Shooter RPM: ", shooterRPM);
            telemetry.addData("Feeding", feeding);
            telemetry.addData("Ball At Top", ballSeen);
            telemetry.addData("Shots Fired", shotsFired);
            telemetry.addData("Empty For", emptyTimer.seconds());
            telemetry.update();

            if (emptyTimer.seconds() > EMPTY_TIME) {
                break;
            }
        }

        transferMotor.setPower(0);
        intakeMotor.setPower(0);
        shooterMotor.setPower(0);
        shooterPID.reset();
    }

    private void updateShooter(double targetRPM) {
        shooterRPM = Math.abs(shooterMotor.getVelocity()) * 60 / SHOOTER_TICKS_PER_REV;
        shooterMotor.setPower(shooterPID.calculate(targetRPM, shooterRPM));
    }

    private boolean ballAtTop() {
        NormalizedRGBA colors = colorSensor.getNormalizedColors();
        return colors.red > colors.blue * 1.3 && colors.green > colors.blue * 1.3;
    }
}
