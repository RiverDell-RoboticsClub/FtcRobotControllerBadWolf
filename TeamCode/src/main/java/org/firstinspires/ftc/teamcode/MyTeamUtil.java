package org.firstinspires.ftc.teamcode;
import java.util.List;
import java.util.ArrayList;


import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.GyroSensor;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.robotcore.external.Telemetry;

public class MyTeamUtil {

    static public List<Double> rotate_coordinates(List<Double> target, List<Double> robot_position, GyroSensor imu) {
        double x = (target.get(0) - robot_position.get(0)) * Math.cos(imu.getHeading()) - (target.get(1) - robot_position.get(1)) * Math.sin(imu.getHeading()) + robot_position.get(0);
        double y = (target.get(0) - robot_position.get(0)) * Math.sin(imu.getHeading()) + (target.get(1) - robot_position.get(1)) * Math.cos(imu.getHeading()) + robot_position.get(1);
        List<Double> list = new ArrayList<>();
        list.add(x);
        list.add(y);
        return list;
    }


    static public void drive(double direction_x, double direction_y, double spin, List<DcMotor> wheels) {
        List<Double> powers = new ArrayList<>();
        powers.add((direction_y + direction_x + spin) / 2);
        powers.add((direction_y - direction_x + spin) / 2);
        powers.add((direction_y - direction_x - spin) / 2);
        powers.add((direction_y + direction_x - spin) / 2);
        double max = Math.max(Math.abs(powers.get(0)), Math.abs(powers.get(1)));
        max = Math.max(max, Math.abs(powers.get(2)));
        max = Math.max(max, Math.abs(powers.get(3)));
        if (max > 1.0) {
            for (int i = 0; i <= 3; i++) {
                powers.set(i, powers.get(i) / max);
            }
        }
        for (int i = 0; i <= 3; i++) {
            wheels.get(i).setPower(powers.get(i));
        }
    }

    static public void motor_direction_and_power(DcMotorEx motor, DcMotorSimple.Direction direction, double power) {
        motor.setDirection(direction);
        motor.setPower(power);
    }

    static public void all_the_if_statements(DcMotorEx motor, boolean gamepad_condition_one, boolean gamepad_condition_two) {
        if (gamepad_condition_one && !gamepad_condition_two) {
            motor_direction_and_power(motor, DcMotorSimple.Direction.REVERSE, 1);
        } else if (gamepad_condition_two && !gamepad_condition_one) {
            motor_direction_and_power(motor, DcMotorSimple.Direction.FORWARD, 1);
        } else if (!gamepad_condition_one && !gamepad_condition_two) {
            motor_direction_and_power(motor, DcMotorSimple.Direction.FORWARD, 0);
        }
    }

    static public void get_to_target(List<Double> target, List<Double> robot_position, double target_angle, List<DcMotor> wheels, GyroSensor imu) {
        spin_to_face(target, robot_position, wheels, imu);
        while ((rotate_coordinates(target, robot_position, imu).get(1)) != 0) {
            drive(0, 1, 0, wheels);
        }
        drive(0, 0, 0, wheels);
        while (imu.getHeading() != target_angle) {
            drive(0, 0, Math.signum(target_angle - imu.getHeading()), wheels);
        }
    }


    //SarahChun<3
    static public void spin_to_face(List<Double> target, List<Double> robot_position, List<DcMotor> wheels, GyroSensor imu) {
        double ready_target = rotate_coordinates(target, robot_position, imu).get(0);
        while (ready_target != 0) {
            drive(0, 0, Math.signum(ready_target - imu.getHeading()), wheels);
            ready_target = rotate_coordinates(target, robot_position, imu).get(0);
        }
        drive(0, 0, 0, wheels);
    }

    static public void move_servos(List<Servo> flowers) {
        if (flowers.get(0).getPosition() != 0) {
            flowers.get(0).setPosition(0);
            flowers.get(1).setPosition(1);
        } else if (flowers.get(0).getPosition() != 1) {
            flowers.get(0).setPosition(1);
            flowers.get(1).setPosition(0);
        }
    }

    static public void openMotorGate(Telemetry telemetry, double targetVelocity, double currentVelocity, double gate_open_position, Servo gate) {
        if ((currentVelocity > targetVelocity - 50) && (currentVelocity < targetVelocity + 50)) {
            gate.setPosition(gate_open_position);
        }
    }
}
