package org.firstinspires.ftc.teamcode.Subsystems;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;
import org.firstinspires.ftc.teamcode.Configurables;
import org.firstinspires.ftc.teamcode.RobotConstants;
import org.firstinspires.ftc.teamcode.Utilities.GeneralUtils;
import org.firstinspires.ftc.teamcode.Utilities.LERP;

public class SubSystemShooter {
    private DcMotorEx flywheel;
    private DcMotorEx intakeMotor;
    private Servo gateLeft;
    private Servo gateRight;
    private Servo angleLeft;
    private Servo angleRight;
    private Servo armLeft;
    private Servo armRight;
    public boolean isReady = false;
    public double targetVelocity = 0;
    public double dtg = 0;
    public boolean enabled = true;

    public SubSystemShooter(HardwareMap hwmap) {
        flywheel = hwmap.get(DcMotorEx.class, "flywheel");
        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        flywheel.setDirection(DcMotorSimple.Direction.REVERSE);

        intakeMotor = hwmap.get(DcMotorEx.class, "intake");

        PIDFCoefficients pidStore = intakeMotor.getPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER);

        pidStore.f = 200;

        intakeMotor.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, pidStore);

        intakeMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        gateLeft = hwmap.get(Servo.class, "gateL");
        gateRight = hwmap.get(Servo.class, "gateR");
        angleLeft = hwmap.get(Servo.class, "angleL");
        angleRight = hwmap.get(Servo.class, "angleR");
        armLeft = hwmap.get(Servo.class, "armL");
        armRight = hwmap.get(Servo.class, "armR");
    }

    public void setIntakeVelocityRPM(double velocity) {intakeMotor.setVelocity(velocity / 60 * 28);}
    public void setIntakePower(double power) {intakeMotor.setPower(power);}

    public void setFlowerArm(boolean up, boolean nudge) {
        armLeft.setPosition((up ? RobotConstants.ShooterConstants.flowerArmLeftUp : RobotConstants.ShooterConstants.flowerArmLeftDown) - (nudge ? 0.04 : 0));
        armRight.setPosition((up ? RobotConstants.ShooterConstants.flowerArmRightUp : RobotConstants.ShooterConstants.flowerArmRightDown) + (nudge ? 0.04 : 0));
//        armLeft.setPosition(up ? Configurables.flowerArmLeftUp : Configurables.flowerArmLeftDown);
//        armRight.setPosition(up ? Configurables.flowerArmRightUp : Configurables.flowerArmRightDown);
    }

    public void setBangBangRPM(double velocity) {
        if (getVelocityRPM() < velocity && enabled) {
            flywheel.setPower(1);
        } else {
            flywheel.setPower(0);
        }
    }

    public void setIntakeBangBangRPM(double velocity) {
        if (getIntakeVelocityRPM() < velocity) {
            intakeMotor.setPower(1);
        } else {
            intakeMotor.setPower(0);
        }
    }

    public double getVelocityRPM() {
        return flywheel.getVelocity() / 28 * 60;
    }
    public double getIntakeVelocityRPM() {return intakeMotor.getVelocity() / 28 * 60 / 5.2;}

    public double getShooterCurrent() {return flywheel.getCurrent(CurrentUnit.AMPS);}

    public void updatePID(double p, double i, double d, double f) {
        PIDFCoefficients pidstore;
        pidstore = flywheel.getPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER);

        pidstore.p = p;
        pidstore.i = i;
        pidstore.d = d;
        pidstore.f = f;

        flywheel.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, pidstore);
    }

    public PIDFCoefficients getPID() {
        return flywheel.getPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER);
    }

    public void gateControl(int gate, boolean up) {
        Servo gateUsed = (gate == 0) ? gateLeft : gateRight;

        gateUsed.setPosition(((gate == 0) ? RobotConstants.ShooterConstants.leftGateLERP.interpolated((up) ? Configurables.gatePosUp : Configurables.gatePosDown) :
                RobotConstants.ShooterConstants.rightGateLERP.interpolated((up) ? Configurables.gatePosUp : Configurables.gatePosDown)) / 100);

//        gateUsed.setPosition(((gate == 0) ? RobotConstants.ShooterConstants.leftGateLERP.interpolated((up) ? 37 : 20) :
//                RobotConstants.ShooterConstants.rightGateLERP.interpolated((up) ? 37 : 20)) / 100);
    }

    public void positionControl(double pos) {
        angleLeft.setPosition(RobotConstants.ShooterConstants.servoOneLERP.interpolated(pos));
        angleRight.setPosition(RobotConstants.ShooterConstants.servoTwoLERP.interpolated(pos));
    }

    public void updateFlywheel(Pose robotPose, Pose goal, boolean inManual) {
        LERP velocityLERP = new LERP(RobotConstants.ShooterConstants.nearDist, Configurables.minVelocity, RobotConstants.ShooterConstants.farDist, Configurables.maxVelocity, false);
        LERP positionLERP = new LERP(RobotConstants.ShooterConstants.nearDist, Configurables.minPosition, RobotConstants.ShooterConstants.farDist, Configurables.maxPosition, true);
        double dtg;

        if (inManual) {
            dtg = Configurables.tunerDTG;
        }
        else {
            dtg = (goal == null) ? 35 : GeneralUtils.getPointsDistance(goal.x(), goal.y(), robotPose.x(), robotPose.y());
        }

        this.dtg = dtg;

        targetVelocity = velocityLERP.interpolated(dtg);

        setBangBangRPM(targetVelocity);
        isReady = (Math.abs(getVelocityRPM() - targetVelocity) <= 50);

        angleLeft.setPosition(RobotConstants.ShooterConstants.servoOneLERP.interpolated(positionLERP.interpolated(dtg)));
        angleRight.setPosition(RobotConstants.ShooterConstants.servoTwoLERP.interpolated(positionLERP.interpolated(dtg)));
    }
}
