package org.firstinspires.ftc.teamcode;

import static org.firstinspires.ftc.teamcode.ShooterPID.kD;
import static org.firstinspires.ftc.teamcode.ShooterPID.kF;
import static org.firstinspires.ftc.teamcode.ShooterPID.kI;
import static org.firstinspires.ftc.teamcode.ShooterPID.kP;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

import com.qualcomm.robotcore.hardware.NormalizedColorSensor;
import com.qualcomm.robotcore.hardware.NormalizedRGBA;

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

    Servo flowerServo;
    Servo flowerServo2;
    Servo indicatorLight;
    NormalizedColorSensor colorSensor;
    double intakeSpeed = 0.8;
    double servoPos = 0.19;
    double frontFlowerPos = 0.5;

    // This assumes a 6000 RPM motor with 28 ticks per revolution, change these if yours is different
    static final double SHOOTER_MAX_RPM = 6000;
    static final double SHOOTER_TICKS_PER_REV = 28;

    static final double TURRET_MAX_RPM = 312;
    static final double TURRET_TICKS_PER_REV = 1478.675;

    double turretDeg = 0;

    ShooterPID shooterPID = new ShooterPID();

    double shooterTargetRPM = 0; //2600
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
        colorSensor = hardwareMap.get(NormalizedColorSensor.class, "colorSensor");
        indicatorLight = hardwareMap.get(Servo.class, "color");
        turretMotor = hardwareMap.get(DcMotorEx.class, "Turret");

        flowerServo = hardwareMap.get(Servo.class, "flower"); // port 5 expansion hub
        flowerServo2 = hardwareMap.get(Servo.class, "flower2");

        // We set the left motors in reverse which is needed for drive trains where the left
        // motors are opposite to the right ones.
        backLeftDrive.setDirection(DcMotor.Direction.REVERSE);
        backRightDrive.setDirection(DcMotor.Direction.FORWARD);
        frontLeftDrive.setDirection(DcMotor.Direction.REVERSE);
        transferMotor.setDirection(DcMotor.Direction.REVERSE);

        turretMotor.setDirection(DcMotorEx.Direction.FORWARD);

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
                RevHubOrientationOnRobot.LogoFacingDirection.RIGHT;
        RevHubOrientationOnRobot.UsbFacingDirection usbDirection =
                RevHubOrientationOnRobot.UsbFacingDirection.UP;

        RevHubOrientationOnRobot orientationOnRobot = new
                RevHubOrientationOnRobot(logoDirection, usbDirection);
        imu.initialize(new IMU.Parameters(orientationOnRobot));

        flowerServo.setPosition(servoPos);
        flowerServo2.setPosition(frontFlowerPos);

        turretMotor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        turretMotor.setTargetPosition(0);
        turretMotor.setMode(DcMotor.RunMode.RUN_TO_POSITION);
        turretMotor.setPower(0.8);   // must be nonzero or the turret won't move
    }

    @Override
    public void loop() {

        updateSensor();

        DefaultControl();

        driveFieldRelative(Math.pow(-gamepad1.left_stick_y, 3), Math.pow(gamepad1.left_stick_x, 3), Math.pow(gamepad1.right_stick_x,3));


        if(Math.abs(shooterRPM-shooterTargetRPM)<75){
            indicatorLight.setPosition(0.8);
        }  else {
            indicatorLight.setPosition(0.3);
        }

        if(gamepad2.y){
            frontFlowerPos = 0.98;
        } else if (gamepad2.a){
            frontFlowerPos = 0.44;
        }

        //Default no color = 0
//        testMotor();

        telemetry.addData("Status", "Running");
        telemetry.addData("Detected", colorDetected);
        telemetry.addData("Shooter Target RPM: ", shooterTargetRPM);
        telemetry.addData("Shooter RPM: ", shooterRPM);
        telemetry.addData("Shooter Power: ", shooterPower);
        telemetry.addData("Indicator Light: ", indicatorLight.getPosition());
        telemetry.addData("Flower Servo Pos: ", flowerServo2.getPosition());
        telemetry.addData("Turret Target: ", turretMotor.getTargetPosition());
        telemetry.addData("Turret Pos: ", turretMotor.getCurrentPosition());
        telemetry.addData("Turret Deg: ", turretDeg);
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
        double maxSpeed = 0.7;  // make this slower for outreaches

        if(gamepad1.right_trigger>0.8){
            maxSpeed=0.5;
        } else {
            maxSpeed=0.7;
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
    }

    public void DefaultControl(){
        //intake
        if (gamepad2.right_bumper || gamepad2.x) {
            intakeMotor.setPower(intakeSpeed);
        } else if (gamepad2.left_bumper) {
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
                transferMotor.setPower(0.7);
            } else if (gamepad2.x) {
                transferMotor.setPower(1);
            } else if (gamepad2.b){
                transferMotor.setPower(-0.7);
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


        if(gamepad2.right_trigger > 0.9){
            servoPos = 0.775;
        } else if (gamepad2.left_trigger > 0.9){
            servoPos = 0.19;
        }

        if (gamepad1.x) {
            turretDeg += 5;
        }
        else if (gamepad1.y) {
            turretDeg -= 5;
        }

        flowerServo.setPosition(servoPos);
        flowerServo2.setPosition(frontFlowerPos);

        shooterControl();

        turretMotor.setTargetPosition(degreesToTicks(turretDeg));
    }

    public void shooterControl(){
        if(gamepad2.dpad_left){
            shooterTargetRPM = 2400;
        } else if (gamepad2.dpad_right){
            shooterTargetRPM = 2600;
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

    static int degreesToTicks(double degrees) {
        return (int) (degrees / 360.0 * TURRET_TICKS_PER_REV);
    }
}