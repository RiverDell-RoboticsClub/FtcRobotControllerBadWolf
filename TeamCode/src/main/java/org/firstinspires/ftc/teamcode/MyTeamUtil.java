package org.firstinspires.ftc.teamcode;

import java.util.List;
import java.util.ArrayList;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;

/**
 * Shared helper functions used by TeleOp and the autos.
 *
 * drive()              — mecanum drive mixing
 * all_the_if_statements() — two-button motor control (intake, transfer)
 * move_servos()        — flower servo toggle
 */
public class MyTeamUtil {

    /**
     * Mecanum drive: mixes forward/strafe/turn into four wheel powers.
     *
     * @param direction_x strafe: +1 = right, -1 = left
     * @param direction_y forward: +1 = forward, -1 = backward
     * @param spin        turn: +1 = clockwise, -1 = counterclockwise
     * @param wheels      motors in order: front-left, back-left, front-right, back-right
     *
     * Each wheel power is a sum of the three inputs. If any wheel would exceed
     * full power (1.0), all four are scaled down by the same factor so the
     * robot keeps driving in the intended direction, just at max speed.
     * (This used to divide every power by 2 first, which capped the robot at
     * half speed for no reason — removed.)
     */
    static public void drive(double direction_x, double direction_y, double spin, List<DcMotor> wheels) {
        List<Double> powers = new ArrayList<>();
        powers.add(direction_y + direction_x + spin); // front-left
        powers.add(direction_y - direction_x + spin); // back-left
        powers.add(direction_y - direction_x - spin); // front-right
        powers.add(direction_y + direction_x - spin); // back-right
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

    /**
     * Two-button motor control, used for intake and transfer:
     *   button one only  -> full power REVERSE
     *   button two only  -> full power FORWARD
     *   neither / both   -> stopped
     * (Both-pressed used to fall through every branch and leave the motor
     * running at whatever power it last had — now it stops.)
     */
    static public void all_the_if_statements(DcMotorEx motor, boolean gamepad_condition_one, boolean gamepad_condition_two) {
        if (gamepad_condition_one && !gamepad_condition_two) {
            motor_direction_and_power(motor, DcMotorSimple.Direction.REVERSE, 1);
        } else if (gamepad_condition_two && !gamepad_condition_one) {
            motor_direction_and_power(motor, DcMotorSimple.Direction.FORWARD, 1);
        } else {
            motor_direction_and_power(motor, DcMotorSimple.Direction.FORWARD, 0);
        }
    }

    //SarahChun<3
    /** Toggles the two flower servos between (0, 1) and (1, 0). */
    static public void move_servos(List<Servo> flowers) {
        if (flowers.get(0).getPosition() != 0) {
            flowers.get(0).setPosition(0);
            flowers.get(1).setPosition(1);
        } else {
            flowers.get(0).setPosition(1);
            flowers.get(1).setPosition(0);
        }
    }
}
