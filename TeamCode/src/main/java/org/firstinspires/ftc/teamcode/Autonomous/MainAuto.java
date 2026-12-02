package org.firstinspires.ftc.teamcode.Autonomous;

import com.pedropathing.api.Paths;

import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.commands.Commands;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;
import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;
import static com.pedropathing.ivy.pedro.PedroCommands.hold;

import com.qualcomm.hardware.rev.RevBlinkinLedDriver;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;

import org.firstinspires.ftc.teamcode.Configurables;
import org.firstinspires.ftc.teamcode.DriveTestPedro;
import org.firstinspires.ftc.teamcode.RobotConstants;
import org.firstinspires.ftc.teamcode.Subsystems.SubSystemBlinkIn;
import org.firstinspires.ftc.teamcode.Subsystems.SubSystemLimelight;
import org.firstinspires.ftc.teamcode.Subsystems.SubSystemShooter;
import org.firstinspires.ftc.teamcode.pedro.Constants;

import java.util.List;

@Autonomous
public class MainAuto extends LinearOpMode {

    private Follower follower;
    private SubSystemShooter subShooter;
    private SubSystemBlinkIn subBlinkin;
    private SubSystemLimelight subLL;

    private List<String> autoSelector = List.of("No Flower", "Flower", "Garden");
    private int currentIndex = 0;

    private final PoseFactory poseFactory = PoseFactory.degrees();

    private final Pose noFlowerStart = RobotConstants.PositionConstants.noFlowerStart;
    private final Pose noFlowerStart2 = poseFactory.of(58.5, 19, 270);
    private final Pose noFlowerPark = RobotConstants.PositionConstants.noFlowerPark;
    private final Pose noFlowerParkControl1 = poseFactory.of(16.2741, 30.1497, 0);

    private final Pose flowerStart = RobotConstants.PositionConstants.flowerStart;
    private final Pose flowerStart2 = poseFactory.of(60.5, 126.1, 90);
    private final Pose flowerPark = RobotConstants.PositionConstants.flowerPark;

    private final Pose superDuperGardenStart = noFlowerStart.withHeading(180).withY(8.4);
    private final Pose superDuperGardenCollect = superDuperGardenStart.withX(10.5);

    private DriveTestPedro.allianceColors alliance = DriveTestPedro.allianceColors.RED;

    private void updateInitialSettings() {
        if (gamepad1.xWasPressed()) {alliance = (alliance == DriveTestPedro.allianceColors.RED ? DriveTestPedro.allianceColors.BLUE : DriveTestPedro.allianceColors.RED);}

        if (gamepad1.aWasPressed()) {
            currentIndex = (currentIndex + 1) % autoSelector.size();
        } else if (gamepad1.yWasPressed()) {
            currentIndex = (currentIndex - 1 + autoSelector.size()) % autoSelector.size();
        }
    }

    private Command shootSequence() {
        return sequential(
                Commands.waitUntil(() -> subShooter.isReady),
                Commands.instant(() -> subShooter.gateControl(0, false)),
                Commands.instant(() -> subShooter.gateControl(1, false)),
                Commands.waitMs(RobotConstants.ShooterConstants.intakeWait),
                Commands.instant(() -> subShooter.setIntakePower(Configurables.shootingIntakePower)),
                Commands.waitMs(2500),
                Commands.instant(() -> subShooter.setIntakePower(0))
        );
    }

    // Autonomous routine
    public Command noFlowerAutoRoutine() {
        return sequential(
                follow(follower, noFlowerPark2()),
                shootSequence(),
                follow(follower, noFlowerPark()),
                hold(follower, noFlowerPark)
        );
    }

    public Command flowerAutoRoutine() {
        return sequential(
                follow(follower, flowerPark2()),
                shootSequence(),
                follow(follower, flowerPark()),
                hold(follower, flowerPark)
        );
    }

    public Command superDuperGardenAutoRoutine() {
        return sequential(
                follow(follower, noFlowerPark2()),
                shootSequence(),
                follow(follower, superDuperGardenPath1()),
                Commands.instant(() -> subShooter.setIntakePower(Configurables.intakePower)),
                follow(follower, superDuperGardenPath2()),
                Commands.waitMs(250),
                Commands.instant(() -> subShooter.setIntakePower(0)),
                hold(follower, noFlowerStart2),
                Commands.waitMs(Configurables.autoWait),
                Commands.conditional(() -> subLL.canShoot(),
                        sequential(
                                shootSequence(),
                                follow(follower, noFlowerPark())
                        ),
                        follow(follower, noFlowerPark()))
        );
    }

    @Override
    public void runOpMode() {
        Scheduler.reset();
        follower = Constants.create(hardwareMap);
        follower.update();
        subShooter = new SubSystemShooter(hardwareMap);
        subBlinkin = new SubSystemBlinkIn(hardwareMap);
        subLL = new SubSystemLimelight(hardwareMap);

        subShooter.gateControl(0, true);
        subShooter.gateControl(1, true);

        while (opModeInInit()) {
            updateInitialSettings();
            subBlinkin.setPattern(RevBlinkinLedDriver.BlinkinPattern.BLACK);
            telemetry.addData("Alliance", alliance);
            telemetry.addData("Auto", autoSelector.get(currentIndex));
            telemetry.update();
            subShooter.setFlowerArm(true);
        }

        subLL.switchPipeline(alliance);

        Command autoToUse;
        Pose startPose;

        switch(autoSelector.get(currentIndex)) {
            case "Flower":
                autoToUse = flowerAutoRoutine();
                startPose = flowerStart;
            case "No Flower":
                autoToUse = noFlowerAutoRoutine();
                startPose = noFlowerStart;
            case "Garden":
                autoToUse = superDuperGardenAutoRoutine();
                startPose = noFlowerStart;
            default:
                autoToUse = noFlowerAutoRoutine();
                startPose = noFlowerStart;
        }

        follower.setPose(startPose);
        schedule(autoToUse);

        while (opModeIsActive()) {
            follower.update();
            subShooter.updateFlywheel(follower.pose(), RobotConstants.PositionConstants.noFlowerGoal);
            Scheduler.execute();

            telemetry.addData("x", follower.pose().x());
            telemetry.addData("y", follower.pose().y());
            telemetry.addData("heading", follower.pose().heading());

            telemetry.update();
        }
        blackboard.put("Pose", follower.pose());
        blackboard.put("Alliance", alliance);
    }

    public Path noFlowerPark() {
        return Paths.curve(noFlowerStart2, noFlowerParkControl1, noFlowerPark).constant(noFlowerPark);
    }
    public Path noFlowerPark2() {
        return Paths.line(noFlowerStart, noFlowerStart2).constant(noFlowerStart2);
    }

    public Path flowerPark() {
        return Paths.line(flowerStart2, flowerPark).constant(flowerPark);
    }
    public Path flowerPark2() {
        return Paths.line(flowerStart, flowerStart2).constant(flowerStart2);
    }

    public Path superDuperGardenPath1() {
        return Paths.line(noFlowerStart2, superDuperGardenStart).constant(superDuperGardenStart);
    }
    public Path superDuperGardenPath2() {
        return Paths.line(superDuperGardenStart, superDuperGardenCollect).constant(superDuperGardenCollect);
    }
}
