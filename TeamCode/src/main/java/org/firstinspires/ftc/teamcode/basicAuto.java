
package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.util.ElapsedTime;

@Disabled
@Autonomous(name = "Basic Auto", group = "AUTO")
public class basicAuto extends LinearOpMode {

    DcMotor frontLeftDrive;
    DcMotor frontRightDrive;
    DcMotor backLeftDrive;
    DcMotor backRightDrive;

    DcMotor transferMotor;
    DcMotorEx shooterMotor;
    DcMotorEx intakeMotor;

    static final double SHOOTER_RPM = 2575;
    static final double TICKS_PER_REV = 28;

    static final double SPINUP_TOLERANCE = 150;
    static final double SHOT_RPM_DROP = 300;

    static final double MAX_SHOOTER_POWER = 1.0;
    static final double MIN_SHOOTER_POWER = 0.0;

    static final double SPINUP_TIMEOUT = 5.0;
    static final double SHOT_TIMEOUT = 5.0;
    static final double RECOVERY_TIMEOUT = 3.0;

    ShooterPID shooterPID = new ShooterPID();

    @Override
    public void runOpMode() {

        // HARDWARE INITIALIZATION

        frontLeftDrive = hardwareMap.get(
                DcMotor.class, "Front Left Drive");

        frontRightDrive = hardwareMap.get(
                DcMotor.class, "Front Right Drive");

        backLeftDrive = hardwareMap.get(
                DcMotor.class, "Back Left Drive");

        backRightDrive = hardwareMap.get(
                DcMotor.class, "Back Right Drive");

        transferMotor = hardwareMap.get(
                DcMotor.class, "Transfer");

        shooterMotor = hardwareMap.get(
                DcMotorEx.class, "Shooter");

        intakeMotor = hardwareMap.get(
                DcMotorEx.class, "Intake Motor");


        // MOTOR DIRECTIONS

        frontLeftDrive.setDirection(DcMotor.Direction.REVERSE);
        frontRightDrive.setDirection(DcMotor.Direction.FORWARD);
        backLeftDrive.setDirection(DcMotor.Direction.FORWARD);
        backRightDrive.setDirection(DcMotor.Direction.REVERSE);

        transferMotor.setDirection(DcMotor.Direction.REVERSE);


        // DRIVE MOTOR BRAKING

        frontLeftDrive.setZeroPowerBehavior(
                DcMotor.ZeroPowerBehavior.BRAKE);

        frontRightDrive.setZeroPowerBehavior(
                DcMotor.ZeroPowerBehavior.BRAKE);

        backLeftDrive.setZeroPowerBehavior(
                DcMotor.ZeroPowerBehavior.BRAKE);

        backRightDrive.setZeroPowerBehavior(
                DcMotor.ZeroPowerBehavior.BRAKE);


        // SHOOTER SETUP
        // Custom PID controls motor power, so use open-loop motor mode.

        shooterMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        shooterMotor.setZeroPowerBehavior(
                DcMotor.ZeroPowerBehavior.FLOAT);


        telemetry.addData("Status", "Ready");
        telemetry.update();

        waitForStart();

        if (!opModeIsActive()) return;


        ElapsedTime timer = new ElapsedTime();
        ElapsedTime dropTimer = new ElapsedTime();

        int ballsShot = 0;

        boolean shooterReady = false;
        boolean allBallsShot = false;


        // STEP 1: START INTAKE AND SPIN UP SHOOTER

        intakeMotor.setPower(1);

        timer.reset();

        while (opModeIsActive()
                && timer.seconds() < SPINUP_TIMEOUT) {

            // Apply custom PID control
            updateShooterPID();

            intakeMotor.setPower(1);

            double rpm = getShooterRPM();

            telemetry.addData("Status", "Spinning Up");
            telemetry.addData("Target RPM", SHOOTER_RPM);
            telemetry.addData("Current RPM", rpm);
            telemetry.addData("PID Power",
                    shooterMotor.getPower());

            telemetry.update();

            if (rpm >= SHOOTER_RPM - SPINUP_TOLERANCE) {
                shooterReady = true;
                break;
            }

            idle();
        }


        // STEP 2: SHOOT THREE BALLS

        if (shooterReady && opModeIsActive()) {

            transferMotor.setPower(1);

            for (int ball = 1; ball <= 3; ball++) {

                boolean shotDetected = false;
                boolean dropStarted = false;

                // Start shot timeout
                timer.reset();

                // WAIT FOR BALL TO CAUSE RPM DROP

                while (opModeIsActive()
                        && timer.seconds() < SHOT_TIMEOUT) {

                    updateShooterPID();

                    intakeMotor.setPower(1);

                    double rpm = getShooterRPM();

                    telemetry.addData(
                            "Status", "Feeding Ball");

                    telemetry.addData("Ball", ball);

                    telemetry.addData(
                            "Shooter RPM", rpm);

                    telemetry.addData(
                            "Target RPM", SHOOTER_RPM);

                    telemetry.addData(
                            "Transfer", "RUNNING");

                    telemetry.update();


                    // Require a brief sustained RPM drop
                    if (rpm <= SHOOTER_RPM - SHOT_RPM_DROP) {

                        if (!dropStarted) {
                            dropTimer.reset();
                            dropStarted = true;
                        }

                        if (dropTimer.seconds() >= 0.08) {
                            shotDetected = true;
                            break;
                        }

                    } else {
                        dropStarted = false;
                    }

                    idle();
                }


                // STOP IF SHOT WAS NOT DETECTED

                if (!shotDetected) {

                    telemetry.addData(
                            "ERROR", "Ball " + ball + " not detected");

                    telemetry.update();

                    break;
                }

                ballsShot++;


                // STEP 3: WAIT FOR SHOOTER TO RECOVER

                boolean recovered = false;

                timer.reset();

                while (opModeIsActive()
                        && timer.seconds() < RECOVERY_TIMEOUT) {

                    // PID CONTINUES CONTROLLING SHOOTER
                    updateShooterPID();

                    intakeMotor.setPower(1);

                    double rpm = getShooterRPM();

                    telemetry.addData(
                            "Status", "Shooter Recovering");

                    telemetry.addData(
                            "Balls Shot", ballsShot);

                    telemetry.addData(
                            "Shooter RPM", rpm);

                    telemetry.addData(
                            "Target RPM", SHOOTER_RPM);

                    telemetry.update();


                    if (rpm >= SHOOTER_RPM - SPINUP_TOLERANCE) {

                        recovered = true;
                        break;
                    }

                    idle();
                }


                // STOP IF SHOOTER CANNOT RECOVER

                if (!recovered) {

                    telemetry.addData(
                            "ERROR", "Shooter failed to recover");

                    telemetry.update();

                    break;
                }


                telemetry.addData(
                        "Balls Successfully Detected", ballsShot);

                telemetry.update();
            }
        }


        // STEP 4: STOP FEEDING

        transferMotor.setPower(0);
        intakeMotor.setPower(0);

        allBallsShot = (ballsShot == 3);


        // STEP 5: DRIVE ONLY AFTER THREE DETECTED SHOTS

        if (opModeIsActive() && allBallsShot) {

            telemetry.addData(
                    "Status", "3 Balls Shot - Driving");

            telemetry.update();

            frontLeftDrive.setPower(0.5);
            frontRightDrive.setPower(0.5);
            backLeftDrive.setPower(0.5);
            backRightDrive.setPower(0.5);

            sleep(1000);
        }


        // STEP 6: STOP EVERYTHING

        stopDrive();

        transferMotor.setPower(0);
        intakeMotor.setPower(0);
        shooterMotor.setPower(0);


        telemetry.addData(
                "Balls Shot", ballsShot);

        telemetry.addData(
                "Status",
                allBallsShot ? "Finished" : "Shooting Incomplete");

        telemetry.update();
    }


    // CUSTOM PID SHOOTER CONTROL

    private void updateShooterPID() {

        double currentRPM = getShooterRPM();

        double shooterPower = shooterPID.calculate(
                SHOOTER_RPM,
                currentRPM
        );

        // Limit motor power to valid range

        shooterPower = Math.max(
                MIN_SHOOTER_POWER,
                Math.min(MAX_SHOOTER_POWER, shooterPower)
        );

        shooterMotor.setPower(shooterPower);
    }


    // GET CURRENT SHOOTER RPM

    private double getShooterRPM() {

        return Math.abs(shooterMotor.getVelocity())
                * 60.0 / TICKS_PER_REV;
    }


    // STOP DRIVE MOTORS

    private void stopDrive() {

        frontLeftDrive.setPower(0);
        frontRightDrive.setPower(0);
        backLeftDrive.setPower(0);
        backRightDrive.setPower(0);
    }
}
