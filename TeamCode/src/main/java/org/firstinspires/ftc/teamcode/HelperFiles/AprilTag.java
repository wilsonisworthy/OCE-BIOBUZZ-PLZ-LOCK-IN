package org.firstinspires.ftc.teamcode.HelperFiles;

import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Config
public class AprilTag {

    public enum Alliance { RED, BLUE, UNKNOWN }
    public enum Position { UP, DOWN, UNKNOWN }

    public static double CAMERA_RIGHT_OFFSET = 0;
    public static double CAMERA_FORWARD_OFFSET = 0;

    private final AprilTagProcessor aprilTag;
    private final VisionPortal visionPortal;

    private Alliance allianceFilter = null;

    private boolean targetFound = false;
    private String hiveName = "";
    private Alliance alliance = Alliance.UNKNOWN;
    private Position position = Position.UNKNOWN;
    private double angleToHive = 0;
    private double range = 0;
    private double roll = 0;
    private int percentFound = 0;
    private int clustersSeen = 0;
    private boolean newFrame = false;
    private double latency = 0;
    private long lastFrameNanos = 0;

    private final List<String> allClusters = new ArrayList<>();
    private final List<String> ownDownCells = new ArrayList<>();

    public static double TARGET_TIMEOUT = 0.5;
    public static double MAX_LATENCY = 0.3;
    public static int MIN_PERCENT_FOUND = 50;

    public AprilTag(HardwareMap hardwareMap, String webcamName) {
        aprilTag = new AprilTagProcessor.Builder()
                .setOutputUnits(DistanceUnit.INCH, AngleUnit.DEGREES)
                .build();

        visionPortal = new VisionPortal.Builder()
                .setCamera(hardwareMap.get(WebcamName.class, webcamName))
                .addProcessor(aprilTag)
                .build();
    }

    public void setAllianceFilter(Alliance alliance) {
        allianceFilter = alliance;
    }

    public void update() {
        List<AprilTagDetection> detections = aprilTag.getFreshDetections();
        long now = System.nanoTime();

        if (detections == null) {
            newFrame = false;
            if ((now - lastFrameNanos) / 1e9 > TARGET_TIMEOUT) {
                targetFound = false;
            }
            return;
        }

        newFrame = true;
        lastFrameNanos = now;
        targetFound = false;
        clustersSeen = 0;
        allClusters.clear();
        ownDownCells.clear();

        AprilTagClusterDetection best = null;
        boolean ownDownSeen = false;

        for (AprilTagDetection detection : detections) {
            if (!(detection instanceof AprilTagClusterDetection)) continue;
            AprilTagClusterDetection cluster = (AprilTagClusterDetection) detection;
            clustersSeen++;

            if (cluster.metadata == null || cluster.ftcPose == null) continue;

            Alliance clusterAlliance = allianceOf(cluster);
            boolean up = Math.abs(cluster.ftcPose.roll) < 90;

            allClusters.add(String.format(Locale.US, "%s | %s | %s | %d%% | %.1f deg | %.0f in",
                    cluster.metadata.name, clusterAlliance, up ? "UP" : "DOWN",
                    cluster.percentClusterFound, angleOf(cluster), rangeOf(cluster)));

            if (allianceFilter != null && clusterAlliance != allianceFilter) continue;

            if (!up) {
                ownDownSeen = true;
                ownDownCells.add(cluster.metadata.name);
                continue;
            }

            if (cluster.percentClusterFound < MIN_PERCENT_FOUND) continue;

            if (best == null
                    || cluster.percentClusterFound > best.percentClusterFound
                    || (cluster.percentClusterFound == best.percentClusterFound
                        && rangeOf(cluster) < rangeOf(best))) {
                best = cluster;
            }
        }

        if (best == null) {
            position = ownDownSeen ? Position.DOWN : Position.UNKNOWN;
            alliance = Alliance.UNKNOWN;
            return;
        }

        targetFound = true;
        hiveName = best.metadata.name;
        alliance = allianceOf(best);
        percentFound = best.percentClusterFound;
        roll = best.ftcPose.roll;
        position = Position.UP;
        angleToHive = angleOf(best);
        range = rangeOf(best);

        latency = (now - best.frameAcquisitionNanoTime) / 1e9;
        if (latency < 0 || latency > MAX_LATENCY) {
            latency = 0;
        }
    }

    private static double angleOf(AprilTagClusterDetection cluster) {
        double right = cluster.ftcPose.x + CAMERA_RIGHT_OFFSET;
        double forward = cluster.ftcPose.y + CAMERA_FORWARD_OFFSET;
        return Math.toDegrees(Math.atan2(-right, forward));
    }

    private static double rangeOf(AprilTagClusterDetection cluster) {
        double right = cluster.ftcPose.x + CAMERA_RIGHT_OFFSET;
        double forward = cluster.ftcPose.y + CAMERA_FORWARD_OFFSET;
        return Math.hypot(right, forward);
    }

    public List<String> getAllClusters() { return allClusters; }

    public List<String> getOwnDownCells() { return ownDownCells; }

    private static Alliance allianceOf(AprilTagClusterDetection cluster) {
        String name = cluster.metadata.name.toUpperCase();
        if (name.startsWith("R")) return Alliance.RED;
        if (name.startsWith("B")) return Alliance.BLUE;
        return Alliance.UNKNOWN;
    }

    public boolean hasTarget() { return targetFound; }

    public Position getPosition() { return position; }

    public boolean isUp() { return targetFound && position == Position.UP; }

    public Alliance getAlliance() { return alliance; }

    public double getAngleToHive() { return angleToHive; }

    public double getRange() { return range; }

    public String getHiveName() { return hiveName; }

    public int getPercentFound() { return percentFound; }

    public double getRoll() { return roll; }

    public boolean isNewFrame() { return newFrame; }

    public double getLatency() { return latency; }

    public void addTelemetry(Telemetry telemetry) {
        telemetry.addData("Hive clusters seen", clustersSeen);
        if (targetFound) {
            telemetry.addData("Hive", "%s (%s)", hiveName, alliance);
            telemetry.addData("Hive Position", "%s (roll %.1f)", position, roll);
            telemetry.addData("Hive Angle", "%.1f deg", angleToHive);
            telemetry.addData("Hive Range", "%.1f in", range);
            telemetry.addData("Hive Tags Found", "%d%%", percentFound);
        } else {
            telemetry.addData("Hive", "not found");
        }
    }

    public void close() {
        visionPortal.close();
    }
}
