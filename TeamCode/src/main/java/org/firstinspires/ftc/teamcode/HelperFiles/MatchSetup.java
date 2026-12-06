package org.firstinspires.ftc.teamcode.HelperFiles;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

@TeleOp(name = "TEAM SELECT", group = "SETUP")
public class MatchSetup extends LinearOpMode {

    public static AprilTag.Alliance team = AprilTag.Alliance.RED;

    @Override
    public void runOpMode() {
        while (!isStopRequested()) {
            if (gamepad1.x || gamepad2.x) {
                team = AprilTag.Alliance.BLUE;
            } else if (gamepad1.b || gamepad2.b) {
                team = AprilTag.Alliance.RED;
            }

            telemetry.addData("TEAM", team);
            telemetry.addData("Change", "X = BLUE, B = RED");
            telemetry.update();
        }
    }
}
