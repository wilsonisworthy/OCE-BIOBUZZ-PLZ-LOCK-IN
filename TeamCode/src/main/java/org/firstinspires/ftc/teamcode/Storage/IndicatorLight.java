package org.firstinspires.ftc.teamcode.Storage;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.Servo;

@TeleOp(name = "RGB Light Test", group = "TEST")
public class IndicatorLight extends LinearOpMode {

    @Override
    public void runOpMode() {

        Servo indicatorLight = hardwareMap.get(Servo.class, "color");

        waitForStart();

        while (opModeIsActive()) {

            indicatorLight.setPosition(0.0);
            sleep(2000);

            indicatorLight.setPosition(0.25);
            sleep(2000);

            indicatorLight.setPosition(0.5);
            sleep(2000);

            indicatorLight.setPosition(0.75);
            sleep(2000);

            indicatorLight.setPosition(1.0);
            sleep(2000);
        }
    }
}