
/* Created by Phil Malone. 2023.
    This class illustrates my simplified Odometry Strategy.
    It implements basic straight line motions but with heading and drift controls to limit drift.
    See the readme for a link to a video tutorial explaining the operation and limitations of the code.
 */

package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

/*
 * This OpMode illustrates an autonomous opmode using simple Odometry
 * All robot functions are performed by an external "Robot" class that manages all hardware interactions.
 * Pure Drive or Strafe motions are maintained using two Odometry Wheels.
 * The IMU gyro is used to stabilize the heading during all motions
 */

@Autonomous(name="BIOBUZZ AUTO", group = "AUTO")
public class BIOBUZZ_AUTO extends LinearOpMode
{
    // get an instance of the "Robot" class.
    private SimplifiedOdometryRobot robot = new SimplifiedOdometryRobot(this);

    @Override public void runOpMode()
    {
        // Initialize the robot hardware & Turn on telemetry
        robot.initialize(true);

        AprilTag hive = null;
        try {
            hive = new AprilTag(hardwareMap, "Webcam 1");
        } catch (Exception e) {
            hive = null;
        }

        while (opModeInInit()) {
            if (gamepad1.x || gamepad2.x) {
                BIOBUZZ_TELEOP.team = AprilTag.Alliance.BLUE;
            } else if (gamepad1.b || gamepad2.b) {
                BIOBUZZ_TELEOP.team = AprilTag.Alliance.RED;
            }

            telemetry.addData("TEAM", BIOBUZZ_TELEOP.team);
            telemetry.addData("Change", "X = BLUE, B = RED");

            if (hive != null) {
                hive.setAllianceFilter(BIOBUZZ_TELEOP.team);
                hive.update();
                if (hive.hasTarget()) {
                    telemetry.addData("Hive", "%s (%s)", hive.getHiveName(), hive.getPosition());
                } else {
                    telemetry.addData("Hive", "not seen");
                }
            } else {
                telemetry.addData("Hive", "camera not found");
            }

            telemetry.addData(">", "Touch Play to run Auto");
            telemetry.update();
        }

        if (hive != null) {
            hive.close();
        }

        robot.resetHeading();  // Reset heading to set a baseline for Auto

        // Run Auto if stop was not pressed.
        if (opModeIsActive())
        {
            // Note, this example takes more than 30 seconds to execute, so turn OFF the auto timer.

            // Drive a large rectangle, turning at each corner
            robot.drive(12, 0.70, 0.25); //0.25
            sleep(2000);
        }
    }
}