package org.firstinspires.ftc.teamcode;

import com.bylazar.telemetry.PanelsTelemetry;
import com.bylazar.telemetry.TelemetryManager;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.Subsystems.SubSystemShooter;

@TeleOp
public class Tuner extends LinearOpMode {
    private SubSystemShooter subShooter;
    private TelemetryManager panelsTelemetry = PanelsTelemetry.INSTANCE.getTelemetry();

    public void runOpMode() {
        subShooter = new SubSystemShooter(hardwareMap);

        waitForStart();

        while (opModeIsActive()) {
            subShooter.setBangBangRPM(Configurables.tunerVel);
            subShooter.positionControl(Configurables.tunerPos);
            subShooter.setFlowerArm(true, false);

            if (gamepad2.y) {
                subShooter.gateControl(0, false);
                subShooter.gateControl(1, false);
                subShooter.setIntakePower(Configurables.shootingIntakePower);
            } else {
                subShooter.gateControl(0, true);
                subShooter.gateControl(1, true);
                subShooter.setIntakePower(0.3);
            }

            panelsTelemetry.addData("Requested speed", Configurables.tunerVel);
            panelsTelemetry.addData("Actual speed", subShooter.getVelocityRPM());
        }
    }
}