package org.firstinspires.ftc.teamcode.HelperFiles;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

@TeleOp(name = "HIVE TEST", group = "SETUP")
public class HiveTest extends LinearOpMode {

    @Override
    public void runOpMode() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
        AprilTag hive = new AprilTag(hardwareMap, "Webcam 1");

        while (!isStopRequested()) {
            hive.setAllianceFilter(MatchSetup.team);
            hive.update();

            telemetry.addData("Team", MatchSetup.team);
            telemetry.addData("Aiming At", hive.hasTarget() ? hive.getHiveName() : "nothing");
            if (hive.hasTarget()) {
                telemetry.addData("Aim Angle", "%.1f deg", hive.getAngleToHive());
                telemetry.addData("Aim Range", "%.1f in", hive.getRange());
            } else if (hive.getPosition() == AprilTag.Position.DOWN) {
                telemetry.addLine("Only your DOWN cell is visible, not aiming");
            }

            telemetry.addLine();
            telemetry.addLine("All clusters: name | id | team | UP/DOWN | tags | angle | range");
            for (String line : hive.getAllClusters()) {
                telemetry.addLine(line);
            }
            telemetry.update();
        }

        hive.close();
    }
}
