package org.firstinspires.ftc.teamcode.Subsystems;

import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.firstinspires.ftc.robotcore.external.navigation.Position;
import org.firstinspires.ftc.teamcode.DriveTest;
import org.firstinspires.ftc.teamcode.DriveTestPedro;
import org.firstinspires.ftc.teamcode.RobotConstants;
import org.firstinspires.ftc.teamcode.Utilities.ZoneDetector;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;

import java.util.List;

public class SubSystemLimelight {
    private Limelight3A limelight;

    public SubSystemLimelight(HardwareMap hwmap) {
        limelight = hwmap.get(Limelight3A.class, "lime");
        limelight.pipelineSwitch(0);
        limelight.start();
    }

    public void switchPipeline(DriveTestPedro.allianceColors alliance) {
        if (alliance == DriveTestPedro.allianceColors.RED) {limelight.pipelineSwitch(0);} else if (alliance == DriveTestPedro.allianceColors.BLUE) {limelight.pipelineSwitch(1);}
    }

    public boolean canShoot() {
        LLResult result = limelight.getLatestResult();
        if (result.getStaleness() > 100) {return true;}
        return (result.isValid());
    }

    public Position hiveTrackerProto() {
        List<LLResultTypes.FiducialResult> results = limelight.getLatestResult().getFiducialResults();

        double sumX = 0;
        double sumY = 0;
        double sumZ = 0;
        int tags = 0;

        for (LLResultTypes.FiducialResult tag : results) {
            Position pos = tag.getTargetPoseRobotSpace().getPosition();

            sumX += pos.x;
            sumY += pos.y;
            sumZ += pos.z;
            tags++;
        }

        if (tags == 4) {
            return new Position(DistanceUnit.CM, sumX/4, sumY/4, sumZ/4, 1); //I don't really care about anything other than xyz, this Position is simply a vessel for my values
        } else {
            return null;
        }
    }
}
