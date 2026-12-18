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
import org.firstinspires.ftc.teamcode.Utilities.DrawRobot;
import org.firstinspires.ftc.teamcode.Utilities.GeneralUtils;
import org.firstinspires.ftc.teamcode.pedro.Constants;

import java.util.List;

@Autonomous
public class MainAuto extends LinearOpMode {

    private Follower follower;
    private SubSystemShooter subShooter;
    private DrawRobot drawUtil = new DrawRobot();
    private SubSystemBlinkIn subBlinkin;
    private SubSystemLimelight subLL;

    private boolean canShoot;
    private boolean tracked;

    private Pose goalPose;

    private List<String> autoSelector = List.of("No Flower", "Flower", "Garden", "Advanced Flower");
    private int currentIndex = 0;

    private final PoseFactory poseFactory = PoseFactory.degrees();

    private final Pose noFlowerStart = RobotConstants.PositionConstants.noFlowerStart;
    private final Pose noFlowerStart2 = poseFactory.of(58.5, 19, 270);
    private final Pose noFlowerPark = RobotConstants.PositionConstants.noFlowerPark;
    private final Pose noFlowerParkControl1 = poseFactory.of(16.2741, 30.1497, 0);

    private final Pose flowerStart = RobotConstants.PositionConstants.flowerStart;
    private final Pose flowerStart2 = poseFactory.of(60.5, 126.1, 90);
    private final Pose flowerPark = RobotConstants.PositionConstants.flowerPark;

    private final Pose superDuperGardenCollect1 = poseFactory.of(12.5, 25, 266);
    private final Pose superDuperGardenCollect2 = superDuperGardenCollect1.withY(15).withX(10.5);
    private final Pose superDuperGardenShoot = poseFactory.of(40, 20, 225);

    private final Pose flowerPrepare = RobotConstants.PositionConstants.flowerPrepare;
    private final Pose flowerIntake = RobotConstants.PositionConstants.flowerIntake;

    private DriveTestPedro.allianceColors alliance = DriveTestPedro.allianceColors.RED;

    private void updateInitialSettings() {
        if (gamepad1.xWasPressed()) {alliance = (alliance == DriveTestPedro.allianceColors.RED ? DriveTestPedro.allianceColors.BLUE : DriveTestPedro.allianceColors.RED);}

        if (gamepad1.aWasPressed()) {
            currentIndex = (currentIndex + 1) % autoSelector.size();
        } else if (gamepad1.yWasPressed()) {
            currentIndex = (currentIndex - 1 + autoSelector.size()) % autoSelector.size();
        }
    }

    private Pose aimToPosition(Pose poseToAimTo) {
        double targetHeading = GeneralUtils.getPointsHeading(poseToAimTo.x(), poseToAimTo.y(), follower.pose().x(), follower.pose().y()) - Math.PI;

        return superDuperGardenShoot.withHeading(targetHeading);
    }

    private Command twitch() {
        return sequential(
                Commands.instant(() -> subShooter.setFlowerArm(false, true)),
                Commands.waitMs(100),
                Commands.instant(() -> subShooter.setFlowerArm(false, false))
        );
    }

    private Command shootSequence() {
        return sequential(
                Commands.waitUntil(() -> subShooter.isReady),
                Commands.instant(() -> subShooter.setIntakePower(0)),
                Commands.instant(() -> subShooter.gateControl(0, false)),
                Commands.instant(() -> subShooter.gateControl(1, false)),
                Commands.waitMs(RobotConstants.ShooterConstants.intakeWait),
                Commands.instant(() -> subShooter.setIntakePower(Configurables.shootingIntakePower)),
                Commands.waitMs(3000),
                Commands.instant(() -> subShooter.setIntakePower(0)),
                Commands.instant(() -> subShooter.gateControl(0, true)),
                Commands.instant(() -> subShooter.gateControl(1, true))
        );
    }

    // Autonomous routine
    public Command noFlowerAutoRoutine() {
        return sequential(
                follow(follower, noFlowerPark()),
                shootSequence(),
                follow(follower, noFlowerPark2()),
                hold(follower, noFlowerPark)
        );
    }

    public Command flowerAutoRoutine() {
        return sequential(
                follow(follower, flowerPark()),
                shootSequence(),
                follow(follower, flowerPark2()),
                hold(follower, flowerPark)
        );
    }

    public Command superDuperGardenAutoRoutine() {
        return sequential(
                follow(follower, noFlowerPark()),
                shootSequence(),
                follow(follower, superDuperGardenPath1()),
                Commands.instant(() -> subShooter.setFlowerArm(false, false)),
                Commands.instant(() -> subShooter.setIntakePower(Configurables.intakePower)),
                follow(follower, superDuperGardenPath2()).raceWith(Commands.waitMs(2000)),
                Commands.waitMs(500),
                Commands.instant(() -> subShooter.setFlowerArm(false, true)),
                Commands.waitMs(500),
                Commands.instant(() -> subShooter.setFlowerArm(false, false)),
                Commands.waitMs(500),
                Commands.instant(() -> subShooter.setIntakePower(0.3)),
                follow(follower, superDuperGardenPath3()),
                Commands.instant(() -> subShooter.setFlowerArm(true, false)),
                Commands.lazy(() -> hold(follower, aimToPosition(goalPose))),
                Commands.waitUntil(() -> (!follower.isBusy())),
                Commands.waitMs(Configurables.autoWait),
                Commands.conditional(() -> canShoot,
                        sequential(
                                shootSequence(),
                                follow(follower, noFlowerPark2())
                        ),
                        sequential(
                                Commands.instant(() -> {goalPose = (goalPose.equals(RobotConstants.PositionConstants.noFlowerGoal) ? RobotConstants.PositionConstants.flowerGoal : RobotConstants.PositionConstants.noFlowerGoal);}),
                                follow(follower, noFlowerPark2())
                        ))
        );
    }

    public Command superDuperFlowerAutoRoutine() {
        return sequential(
                follow(follower, flowerPark()),
                Commands.conditional(() -> canShoot,
                        sequential(
                                Commands.waitMs(2000),
                                shootSequence(),
                                follow(follower, superDuperFlowerPath1()),
                                Commands.instant(() -> subShooter.setFlowerArm(false, false)),
                                Commands.instant(() -> subShooter.setIntakePower(Configurables.intakePower)),
                                follow(follower, superDuperFlowerPath2()),
                                Commands.waitMs(100),
                                twitch(),
                                Commands.waitMs(100),
                                twitch(),
                                Commands.waitMs(100),
                                twitch(),
                                Commands.waitMs(100),
                                twitch(),
                                Commands.waitMs(1500),
                                Commands.instant(() -> subShooter.setIntakePower(0.3)),
                                follow(follower, superDuperFlowerPath3()),
                                Commands.instant(() -> subShooter.setFlowerArm(true, false)),
                                follow(follower, superDuperFlowerPath4()),
                                shootSequence(),
                                follow(follower, flowerPark2())
                        ),
                        sequential(follow(follower, flowerPark2())))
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

        while (opModeInInit()) {
            updateInitialSettings();
            subBlinkin.setPattern(RevBlinkinLedDriver.BlinkinPattern.BLACK);
            telemetry.addData("Alliance", alliance);
            telemetry.addData("Auto", autoSelector.get(currentIndex));
            telemetry.update();
            subShooter.setFlowerArm(true,false);
            subShooter.gateControl(0, true);
            subShooter.gateControl(1, true);
        }

        subLL.switchPipeline(alliance);

        Command autoToUse;
        Pose startPose;

        switch(autoSelector.get(currentIndex)) {
            case "Flower":
                autoToUse = flowerAutoRoutine();
                startPose = flowerStart;
                goalPose = RobotConstants.PositionConstants.flowerGoal;
                break;
            case "No Flower":
                autoToUse = noFlowerAutoRoutine();
                startPose = noFlowerStart;
                goalPose = RobotConstants.PositionConstants.noFlowerGoal;
                break;
            case "Garden":
                autoToUse = superDuperGardenAutoRoutine();
                startPose = noFlowerStart;
                goalPose = RobotConstants.PositionConstants.noFlowerGoal;
                break;
            case "Advanced Flower":
                autoToUse = superDuperFlowerAutoRoutine();
                startPose = flowerStart;
                goalPose = RobotConstants.PositionConstants.flowerGoal;
                break;
            default:
                autoToUse = superDuperGardenAutoRoutine();
                startPose = noFlowerStart;
                goalPose = RobotConstants.PositionConstants.noFlowerGoal;
        }

        follower.setPose(startPose);
        schedule(autoToUse);

        subShooter.setIntakePower(0.3);

        while (opModeIsActive()) {
            follower.update();
            subShooter.updateFlywheel(follower.pose(), goalPose, false);
            canShoot = subLL.canShoot();
            Scheduler.execute();

            telemetry.addData("x", follower.pose().x());
            telemetry.addData("y", follower.pose().y());
            telemetry.addData("heading", Math.toDegrees(follower.pose().heading()));
            telemetry.addData("Can shoot?", canShoot);

            drawUtil.drawRobot(follower.pose().x(), follower.pose().y(), follower.pose().heading(), RobotConstants.PositionConstants.noFlowerGoal, RobotConstants.PositionConstants.flowerGoal, 1);

            telemetry.update();
        }
        blackboard.put("Pose", follower.pose());
        blackboard.put("Alliance", alliance);
    }

    public Path noFlowerPark2() {
        return Paths.curve(noFlowerStart2, noFlowerParkControl1, noFlowerPark).constant(noFlowerPark);
    }
    public Path noFlowerPark() {
        return Paths.line(noFlowerStart, noFlowerStart2).constant(noFlowerStart2);
    }

    public Path flowerPark2() {
        return Paths.line(flowerStart2, flowerPark).constant(flowerPark);
    }
    public Path flowerPark() {
        return Paths.line(flowerStart, flowerStart2).constant(flowerStart2);
    }

    public Path superDuperGardenPath1() {
        return Paths.line(noFlowerStart2, superDuperGardenCollect1).constant(superDuperGardenCollect1);
    }
    public Path superDuperGardenPath2() {
        return Paths.line(superDuperGardenCollect1, superDuperGardenCollect2).constant(superDuperGardenCollect2).with(
                Constants.foresightConfig.maxVelocityConstraint.at(15.0)
        );
    }
    public Path superDuperGardenPath3() {
        return Paths.line(superDuperGardenCollect2, superDuperGardenShoot).constant(superDuperGardenShoot);
    }

    public Path superDuperFlowerPath1() {
        return Paths.line(flowerStart2, flowerPrepare).constant(flowerPrepare);
    }
    public Path superDuperFlowerPath2() {
        return Paths.line(flowerPrepare, flowerIntake).constant(flowerIntake).with(
                Constants.foresightConfig.maxVelocityConstraint.at(18.0),
                Constants.foresightConfig.timeoutConstraint.at(100.0)
        );
    }
    public Path superDuperFlowerPath3() {
        return Paths.line(flowerIntake, flowerPrepare).constant(flowerPrepare);
    }
    public Path superDuperFlowerPath4() {
        return Paths.line(flowerPrepare, flowerStart2).constant(flowerStart2);
    }
}
