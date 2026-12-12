package org.firstinspires.ftc.teamcode;

import static org.firstinspires.ftc.teamcode.HelperFiles.ShooterPID.kD;
import static org.firstinspires.ftc.teamcode.HelperFiles.ShooterPID.kF;
import static org.firstinspires.ftc.teamcode.HelperFiles.ShooterPID.kI;
import static org.firstinspires.ftc.teamcode.HelperFiles.ShooterPID.kP;
import org.firstinspires.ftc.teamcode.HelperFiles.AprilTag;
import org.firstinspires.ftc.teamcode.HelperFiles.HiveTracker;
import org.firstinspires.ftc.teamcode.HelperFiles.MatchSetup;
import org.firstinspires.ftc.teamcode.HelperFiles.ShooterPID;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

import com.qualcomm.robotcore.hardware.NormalizedColorSensor;
import com.qualcomm.robotcore.hardware.NormalizedRGBA;

@Config
@TeleOp(name = "BIOBUZZ TELEOP", group = "TELEOP")

public class BIOBUZZ_TELEOP extends OpMode {
    // This declares the four motors needed
    DcMotor frontLeftDrive;
    DcMotor frontRightDrive;
    DcMotor backLeftDrive;
    DcMotor backRightDrive;
    
    DcMotor intakeMotor;
    DcMotor transferMotor;
    DcMotorEx shooterMotor;
    DcMotorEx turretMotor;

    Servo flowerServo2;
    Servo indicatorLight;
    NormalizedColorSensor colorSensor;
    double intakeSpeed = 1;
    double flower2Pos;
    boolean flowerMoved = false;
    ElapsedTime flowerTimer = new ElapsedTime();

    public static boolean FLOWER_TESTING = false;
    public static double FLOWER_TEST_SPEED = 1;
    public static double FLOWER2_LEFT_TRIGGER_POS = 0.78;
    public static double FLOWER2_RIGHT_TRIGGER_POS = 0.2;

    // This assumes a 6000 RPM motor with 28 ticks per revolution, change these if yours is different
    static final double SHOOTER_MAX_RPM = 6000;
    static final double SHOOTER_TICKS_PER_REV = 28;

    static final double TURRET_MAX_RPM = 312;
    static final double TURRET_TICKS_PER_REV = 1478.675;

    double turretDeg = 0;
    double currentTurretDeg = 0;
    public static double TURRET_MEMORY_SLEW = 150; // deg/s cap when aiming without a live tag

    public static boolean automatic = true;
    public static boolean CAMERA_ON_TURRET = true;
    public static double TURRET_SIGN = 1; //Check
    public static double TURRET_MIN = -80;
    public static double TURRET_MAX = 80;
    public static double WRAP_MARGIN = 5;
    public static double TURRET_kP = 0.02;
    public static double TURRET_kD = 0.0005;
    public static double TURRET_kS = 0.05;
    public static double TURRET_kS_RAMP = 2;
    public static double TURRET_kV = 0.0015;
    public static double TURRET_MAX_POWER = 0.6;
    public static double TURRET_STICK_SPEED = 100;
    public static boolean SHOW_TRACKING = false;
    public static double LIGHT_GREEN = 0.500;
    public static double LIGHT_RED = 0.280;
    public static double LIGHT_ORANGE = 0.333;
    public static double ORANGE_TIME = 1.0; // seconds after last seen to turn light orange

    AprilTag hive;
    HiveTracker tracker;
    boolean turretAiming = false;
    ElapsedTime turretTimer = new ElapsedTime();

    ShooterPID shooterPID = new ShooterPID();

    double shooterTargetRPM = 2725; //2600
    double shooterRPM = 0;
    double shooterPower = 0;
    String colorDetected;

    // This declares the IMU needed to get the current direction the robot is facing
    IMU imu;

    @Override
    public void init() {
        // Sends telemetry to both the Driver Station and FTC Dashboard
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        frontLeftDrive = hardwareMap.get(DcMotor.class, "Front Left Drive");
        frontRightDrive = hardwareMap.get(DcMotor.class, "Front Right Drive");
        backLeftDrive = hardwareMap.get(DcMotor.class, "Back Left Drive");
        backRightDrive = hardwareMap.get(DcMotor.class, "Back Right Drive");
        intakeMotor = hardwareMap.get(DcMotor.class, "Intake Motor");
        transferMotor = hardwareMap.get(DcMotor.class, "Transfer");
        shooterMotor = hardwareMap.get(DcMotorEx.class,"Shooter");
        turretMotor = hardwareMap.get(DcMotorEx.class, "Turret");

        flowerServo2 = hardwareMap.get(Servo.class, "flower2");
        
        colorSensor = hardwareMap.get(NormalizedColorSensor.class, "colorSensor");
        indicatorLight = hardwareMap.get(Servo.class, "color");

        // We set the left motors in reverse which is needed for drive trains where the left
        // motors are opposite to the right ones.
        backLeftDrive.setDirection(DcMotor.Direction.REVERSE);
        backRightDrive.setDirection(DcMotor.Direction.FORWARD);
        frontLeftDrive.setDirection(DcMotor.Direction.REVERSE);
        transferMotor.setDirection(DcMotor.Direction.REVERSE);

        turretMotor.setDirection(DcMotorEx.Direction.FORWARD);
        shooterMotor.setDirection(DcMotorEx.Direction.REVERSE);

        // ShooterPID sets the power itself, so the hub's built in velocity control stays off.
        // The encoder can still be read in this mode.
        shooterMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        shooterMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        frontLeftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        frontRightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        backLeftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        backRightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);


        imu = hardwareMap.get(IMU.class, "imu");
        // This needs to be changed to match the orientation on your robot
        RevHubOrientationOnRobot.LogoFacingDirection logoDirection =
                RevHubOrientationOnRobot.LogoFacingDirection.FORWARD;
        RevHubOrientationOnRobot.UsbFacingDirection usbDirection =
                RevHubOrientationOnRobot.UsbFacingDirection.UP;

        RevHubOrientationOnRobot orientationOnRobot = new
                RevHubOrientationOnRobot(logoDirection, usbDirection);
        imu.initialize(new IMU.Parameters(orientationOnRobot));

        flower2Pos = FLOWER2_LEFT_TRIGGER_POS;
        if (!FLOWER_TESTING) {
            flowerServo2.setPosition(flower2Pos);
        }

        turretMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        turretMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        turretMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        turretMotor.setPower(0);

        hive = new AprilTag(hardwareMap, "Webcam 1");
        tracker = new HiveTracker(hardwareMap, imu);

        indicatorLight.setPosition(0.3);
    }

    @Override
    public void stop() {
        hive.close();
    }

    @Override
    public void loop() {

        updateSensor();

        DefaultControl();

        driveFieldRelative(Math.pow(-gamepad1.left_stick_y, 3), Math.pow(gamepad1.left_stick_x, 3), Math.pow(gamepad1.right_stick_x,3));





        telemetry.addData("Status", "Running");
        telemetry.addData("Team", MatchSetup.team);
        telemetry.addData("Detected", colorDetected);
        telemetry.addData("Shooter Target RPM: ", shooterTargetRPM);
        telemetry.addData("Shooter RPM: ", shooterRPM);
        telemetry.addData("Turret Current Deg: ", currentTurretDeg);
        if (FLOWER_TESTING) {
            telemetry.addData("Flower 2 Position", flowerMoved ? String.format("%.3f", flower2Pos) : "not moved yet");
        }
        telemetry.addData("Hive Seen", hive.hasTarget() ? hive.getHiveName()
                : tracker.isHiveKnown() ? "remembered" : "no");
        if (hive.hasTarget()) {
            telemetry.addData("Hive Angle", "%.1f deg", hive.getAngleToHive());
        }
        if (SHOW_TRACKING) {
            tracker.addTelemetry(telemetry);
        }
        telemetry.update();


    }

    // This routine drives the robot field relative
    private void driveFieldRelative(double forward, double right, double rotate) {
        // First, convert direction being asked to drive to polar coordinates
        double theta = Math.atan2(forward, right);
        double r = Math.hypot(right, forward);

        // Second, rotate angle by the angle the robot is pointing
        theta = AngleUnit.normalizeRadians(theta -
                imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.RADIANS));

        // Third, convert back to cartesian
        double newForward = r * Math.sin(theta);
        double newRight = r * Math.cos(theta);

        // Finally, call the drive method with robot relative forward and right amounts
        drive(newForward, newRight, rotate);

        if (gamepad1.a) {
            imu.resetYaw();
            tracker.yawWasReset();
        }
    }

    public void drive(double forward, double right, double rotate) {
        // This calculates the power needed for *each wheel based on the amount of forward,
        // strafe right, and rotate
        double frontLeftPower = forward + right + rotate;
        double frontRightPower = forward - right - rotate;
        double backRightPower = forward + right - rotate;
        double backLeftPower = forward - right + rotate;

        double maxPower = 1.0;
        double maxSpeed = 1.0; 

        if(gamepad1.right_trigger>0.8){
            maxSpeed=0.5;
        }

        // This is needed to make sure we don't pass > 1.0 to any wheel
        // It allows us to keep all of the motors in proportion to what they should
        // be and not get clipped
        maxPower = Math.max(maxPower, Math.abs(frontLeftPower));
        maxPower = Math.max(maxPower, Math.abs(frontRightPower));
        maxPower = Math.max(maxPower, Math.abs(backRightPower));
        maxPower = Math.max(maxPower, Math.abs(backLeftPower));

        // We multiply by maxSpeed so that it can be set lower for outreaches
        // When a young child is driving the robot, we may not want to allow full
        // speed.
        frontLeftDrive.setPower(maxSpeed * (frontLeftPower / maxPower));
        frontRightDrive.setPower(maxSpeed * (frontRightPower / maxPower));
        backLeftDrive.setPower(maxSpeed * (backLeftPower / maxPower));
        backRightDrive.setPower(maxSpeed * (backRightPower / maxPower));
    }

    public void updateSensor(){
        NormalizedRGBA colors = colorSensor.getNormalizedColors();

        if (colors.red > colors.blue * 1.3 &&
                colors.green > colors.blue * 1.3) {
            colorDetected = "YELLOW";
        } else {
            colorDetected = "WHITE";
        }

        updateLight();
    }

    public void updateLight() {
        boolean atLimit = turretDeg <= TURRET_MIN || turretDeg >= TURRET_MAX;
        boolean outOfRange = tracker.isHiveKnown()
                && Double.isNaN(pickTurretTarget(TURRET_SIGN * tracker.getAngleToHive()));

        if (!turretAiming || atLimit || outOfRange || tracker.getDistancePastHive() > 0) {
            indicatorLight.setPosition(LIGHT_RED);
        } else if (tracker.getSecondsSinceSeen() < ORANGE_TIME) {
            indicatorLight.setPosition(LIGHT_GREEN);
        } else {
            indicatorLight.setPosition(LIGHT_ORANGE);
        }
    }

    public void DefaultControl(){


        //intake
        if (gamepad2.right_bumper || gamepad2.x) {
            intakeMotor.setPower(intakeSpeed);
        } else if (flower2Pos == FLOWER2_RIGHT_TRIGGER_POS) {
            intakeMotor.setPower(intakeSpeed);
        }else if (gamepad2.left_bumper) {
            intakeMotor.setPower(-intakeSpeed);
        } else {
            intakeMotor.setPower(0);
        }



        //transfer

        boolean colorSensorWorking = true;
        if (colorSensorWorking) {
            if (colorDetected == "YELLOW" && !gamepad2.x) {
                transferMotor.setPower(0);
            } else if (colorDetected == "WHITE" && gamepad2.right_bumper) {
                transferMotor.setPower(0.3);
            } else if (gamepad2.x) {
                transferMotor.setPower(1);
            } else if (gamepad2.b){
                transferMotor.setPower(-1);
            }else{
                transferMotor.setPower(0);
            }
        } else {
            if (gamepad2.x){
                transferMotor.setPower(1);
            } else if (gamepad2.b){
                transferMotor.setPower(-1);
            } else {
                transferMotor.setPower(0);
            }
        }


        double flowerDt = Math.min(0.1, flowerTimer.seconds());
        flowerTimer.reset();

        if (FLOWER_TESTING) {
            double trigger = gamepad2.right_trigger - gamepad2.left_trigger;
            if (Math.abs(trigger) > 0.05) {
                flower2Pos = Math.max(0, Math.min(1, flower2Pos + trigger * FLOWER_TEST_SPEED * flowerDt));
                flowerServo2.setPosition(flower2Pos);
                flowerMoved = true;
            }
        } else {
            if (gamepad2.right_trigger > 0.9) {
                flower2Pos = FLOWER2_RIGHT_TRIGGER_POS;
            } else if (gamepad2.left_trigger > 0.9) {
                flower2Pos = FLOWER2_LEFT_TRIGGER_POS;
            }
            flowerServo2.setPosition(flower2Pos);
        }

        turretControl();

        shooterControl();

    }

    public void turretControl(){
        double dt = Math.min(0.1, turretTimer.seconds());
        turretTimer.reset();

        currentTurretDeg = turretMotor.getCurrentPosition() * 360.0 / TURRET_TICKS_PER_REV;
        double speed = turretMotor.getVelocity() * 360.0 / TURRET_TICKS_PER_REV;

        tracker.update();
        hive.setAllianceFilter(MatchSetup.team);
        hive.update();

        if (hive.isNewFrame()) {
            for (String downCell : hive.getOwnDownCells()) {
                tracker.cellTurnedDown(downCell);
            }
        }

        if (hive.hasTarget() && hive.isNewFrame()) {
            double turretAtFrame = currentTurretDeg - speed * hive.getLatency();
            double hiveFromRobot = hive.getAngleToHive();
            if (CAMERA_ON_TURRET) {
                hiveFromRobot += TURRET_SIGN * turretAtFrame;
            }
            tracker.seeHive(hiveFromRobot, hive.getRange(), hive.getLatency(), hive.getHiveName());
        }

        boolean leftStick = Math.abs(gamepad2.left_stick_x) > 0.1;
        boolean rightStick = Math.abs(gamepad2.right_stick_x) > 0.1;

        if (rightStick && !leftStick && !hive.hasTarget()) {
            tracker.forgetHive();
        }

        boolean aiming = automatic && tracker.isHiveKnown();

        double stick = 0;
        if (leftStick) {
            stick = gamepad2.left_stick_x;
        } else if (rightStick && !aiming) {
            stick = gamepad2.right_stick_x;
        }

        turretAiming = aiming && stick == 0;

        double targetSpeed = 0;
        if (stick != 0) {
            targetSpeed = Math.pow(stick, 3) * TURRET_STICK_SPEED;
            turretDeg += targetSpeed * dt;
        } else if (aiming) {
            double pick = pickTurretTarget(TURRET_SIGN * tracker.getAngleToHive());
            boolean reachable = !Double.isNaN(pick);

            if (!reachable) {
                pick = (TURRET_MIN + TURRET_MAX) / 2;   // hive behind us: park in the middle
            }

            if (!hive.hasTarget()) {
                // No live tag: move gently instead of at full power
                double maxStep = TURRET_MEMORY_SLEW * dt;
                pick = turretDeg + Math.max(-maxStep, Math.min(maxStep, pick - turretDeg));
            }

            turretDeg = pick;
            targetSpeed = reachable ? -TURRET_SIGN * tracker.getYawRate() : 0;
        } else if (gamepad2.dpad_left) {
            turretDeg = (TURRET_MIN + TURRET_MAX) / 2;
        }

        if (turretDeg <= TURRET_MIN) {
            turretDeg = TURRET_MIN;
            targetSpeed = Math.max(0, targetSpeed);
        } else if (turretDeg >= TURRET_MAX) {
            turretDeg = TURRET_MAX;
            targetSpeed = Math.min(0, targetSpeed);
        }

        double error = turretDeg - currentTurretDeg;
        double power = TURRET_kV * targetSpeed
                + TURRET_kP * error
                + TURRET_kD * (targetSpeed - speed)
                + TURRET_kS * Math.max(-1, Math.min(1, error / TURRET_kS_RAMP));

        power = Math.max(-TURRET_MAX_POWER, Math.min(TURRET_MAX_POWER, power));
        turretMotor.setPower(power);
    }

    private double pickTurretTarget(double target) {
        double best = Double.NaN;
        for (double option : new double[]{target - 360, target, target + 360}) {
            if (option >= TURRET_MIN - WRAP_MARGIN && option <= TURRET_MAX + WRAP_MARGIN) {
                if (Double.isNaN(best) || Math.abs(option - currentTurretDeg) < Math.abs(best - currentTurretDeg)) {
                    best = option;
                }
            }
        }
        if (Double.isNaN(best)) return Double.NaN;   // unreachable: caller parks in the middle
        return Math.max(TURRET_MIN, Math.min(TURRET_MAX, best));
    }

    public void shooterControl(){
        if (gamepad2.dpad_right){
            shooterTargetRPM = 2725;
        }

        if (gamepad2.dpadUpWasPressed()){
            shooterTargetRPM += 25;
        } else if (gamepad2.dpadDownWasPressed()){
            shooterTargetRPM -= 25;
        }

        shooterTargetRPM = Math.max(0, shooterTargetRPM);
        shooterTargetRPM = Math.min(SHOOTER_MAX_RPM, shooterTargetRPM);

        // getVelocity is in ticks per second, so convert it to revolutions per minute
        // abs so a backwards encoder can't read negative and send the shooter to full power
        shooterRPM = Math.abs(shooterMotor.getVelocity()) * 60 / SHOOTER_TICKS_PER_REV;
        shooterPower = shooterPID.calculate(shooterTargetRPM, shooterRPM);

        shooterMotor.setPower(shooterPower);
    }

    public void testMotor(){
        if(gamepad1.dpad_up){
            frontLeftDrive.setPower(0.8);
        } else {
            frontLeftDrive.setPower(0);
        }

        if(gamepad1.dpad_left){
            frontRightDrive.setPower(0.8);
        } else {
            frontRightDrive.setPower(0);
        }

        if(gamepad1.dpad_down){
            backLeftDrive.setPower(0.8);
        } else {
            backLeftDrive.setPower(0);
        }

        if(gamepad1.dpad_right){
            backRightDrive.setPower(0.8);
        } else {
            backRightDrive.setPower(0);
        }
    }
}