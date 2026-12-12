package org.firstinspires.ftc.teamcode.HelperFiles;

import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

@Config
public class HiveTracker {

    public static double ODOM_INCHES_PER_COUNT = 0.001979;
    public static boolean INVERT_DRIVE_ODOMETRY = false;
    public static boolean INVERT_STRAFE_ODOMETRY = true;
    public static double DRIVE_POD_LEFT_OFFSET = 0;
    public static double STRAFE_POD_FORWARD_OFFSET = 0;
    public static double TURRET_FORWARD_OFFSET = 0;
    public static double TURRET_LEFT_OFFSET = 0;
    public static double HIVE_SMOOTHING = 0.3;
    public static double HIVE_RELEARN_TIME = 1.0;
    public static double HIVE_RELEARN_JUMP = 12;
    public static double MEMORY_MAX_DISTANCE = 120;

    private final DcMotor driveEncoder;
    private final DcMotor strafeEncoder;
    private final IMU imu;
    private final ElapsedTime loopTimer = new ElapsedTime();
    private final ElapsedTime sinceSeen = new ElapsedTime();

    private double x = 0;
    private double y = 0;
    private double heading = 0;
    private double yawRate = 0;

    private double lastDrive;
    private double lastStrafe;
    private double lastYaw;

    private boolean hiveKnown = false;
    private double hiveX = 0;
    private double hiveY = 0;
    private String hiveCell = "";
    private double distanceSinceSeen = 0;
    private double sideX = 0;
    private double sideY = 0;

    public HiveTracker(HardwareMap hardwareMap, IMU imu) {
        driveEncoder = hardwareMap.get(DcMotor.class, "Front Left Drive");
        strafeEncoder = hardwareMap.get(DcMotor.class, "Back Left Drive");
        this.imu = imu;

        lastDrive = readDrive();
        lastStrafe = readStrafe();
        lastYaw = readYaw();
    }

    private double readDrive() {
        return driveEncoder.getCurrentPosition() * (INVERT_DRIVE_ODOMETRY ? -1 : 1) * ODOM_INCHES_PER_COUNT;
    }

    private double readStrafe() {
        return strafeEncoder.getCurrentPosition() * (INVERT_STRAFE_ODOMETRY ? -1 : 1) * ODOM_INCHES_PER_COUNT;
    }

    private double readYaw() {
        return imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
    }

    public void update() {
        double dt = loopTimer.seconds();
        loopTimer.reset();

        double drive = readDrive();
        double strafe = readStrafe();
        double yaw = readYaw();

        double dHeading = AngleUnit.normalizeDegrees(yaw - lastYaw);
        double dHeadingRad = Math.toRadians(dHeading);
        double dForward = drive - lastDrive + DRIVE_POD_LEFT_OFFSET * dHeadingRad;
        double dLeft = strafe - lastStrafe - STRAFE_POD_FORWARD_OFFSET * dHeadingRad;

        lastDrive = drive;
        lastStrafe = strafe;
        lastYaw = yaw;

        double mid = Math.toRadians(heading) + dHeadingRad / 2;
        double dx = dForward * Math.cos(mid) - dLeft * Math.sin(mid);
        double dy = dForward * Math.sin(mid) + dLeft * Math.cos(mid);
        x += dx;
        y += dy;
        heading = AngleUnit.normalizeDegrees(heading + dHeading);

        if (dt > 0 && dt < 0.5) {
            yawRate = dHeading / dt;
        }

        distanceSinceSeen += Math.hypot(dx, dy);
        if (hiveKnown && distanceSinceSeen > MEMORY_MAX_DISTANCE) {
            forgetHive();
        }
    }

    public void yawWasReset() {
        lastYaw = readYaw();
    }

    private double turretX(double headingDeg) {
        double h = Math.toRadians(headingDeg);
        return x + TURRET_FORWARD_OFFSET * Math.cos(h) - TURRET_LEFT_OFFSET * Math.sin(h);
    }

    private double turretY(double headingDeg) {
        double h = Math.toRadians(headingDeg);
        return y + TURRET_FORWARD_OFFSET * Math.sin(h) + TURRET_LEFT_OFFSET * Math.cos(h);
    }

    public void seeHive(double angleFromRobot, double range, double latency, String cellName) {
        if (range <= 0) return;

        double headingAtFrame = heading - yawRate * latency;
        double direction = Math.toRadians(headingAtFrame + angleFromRobot);
        double newX = turretX(headingAtFrame) + range * Math.cos(direction);
        double newY = turretY(headingAtFrame) + range * Math.sin(direction);

        boolean relearn = !hiveKnown
                || sinceSeen.seconds() > HIVE_RELEARN_TIME
                || !cellName.equals(hiveCell)
                || Math.hypot(newX - hiveX, newY - hiveY) > HIVE_RELEARN_JUMP;

        if (relearn) {
            hiveX = newX;
            hiveY = newY;
        } else {
            hiveX += HIVE_SMOOTHING * (newX - hiveX);
            hiveY += HIVE_SMOOTHING * (newY - hiveY);
        }

        hiveKnown = true;
        hiveCell = cellName;
        distanceSinceSeen = 0;
        sinceSeen.reset();

        double awayX = turretX(heading) - hiveX;
        double awayY = turretY(heading) - hiveY;
        double away = Math.hypot(awayX, awayY);
        if (away > 0) {
            sideX = awayX / away;
            sideY = awayY / away;
        }
    }

    public double getDistancePastHive() {
        if (!hiveKnown) return 0;
        return -((turretX(heading) - hiveX) * sideX + (turretY(heading) - hiveY) * sideY);
    }

    public double getSecondsSinceSeen() { return sinceSeen.seconds(); }

    public void cellTurnedDown(String cellName) {
        if (hiveKnown && cellName.equals(hiveCell)) {
            forgetHive();
        }
    }

    public void forgetHive() {
        hiveKnown = false;
        hiveCell = "";
    }

    public boolean isHiveKnown() { return hiveKnown; }

    public double getAngleToHive() {
        double field = Math.toDegrees(Math.atan2(hiveY - turretY(heading), hiveX - turretX(heading)));
        return AngleUnit.normalizeDegrees(field - heading);
    }

    public double getDistanceToHive() {
        return Math.hypot(hiveX - turretX(heading), hiveY - turretY(heading));
    }

    public double getYawRate() { return yawRate; }

    public double getX() { return x; }

    public double getY() { return y; }

    public double getHeading() { return heading; }

    public void addTelemetry(Telemetry telemetry) {
        telemetry.addData("Robot X / Y", "%.1f / %.1f in", x, y);
        telemetry.addData("Robot Heading", "%.1f deg", heading);
        if (hiveKnown) {
            telemetry.addData("Hive X / Y", "%.1f / %.1f in", hiveX, hiveY);
            telemetry.addData("Hive Distance", "%.1f in", getDistanceToHive());
            telemetry.addData("Hive Cell", hiveCell);
            telemetry.addData("Hive Last Seen", "%.1f s ago, %.0f in driven", sinceSeen.seconds(), distanceSinceSeen);
        }
    }
}
