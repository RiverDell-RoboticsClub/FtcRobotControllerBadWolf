package org.firstinspires.ftc.teamcode.auto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.aim.Alliance;
import org.firstinspires.ftc.teamcode.logging.RobotLogger;
import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.Names;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Runs whole autos on a pretend robot with a pretend clock. */
public class AutoBaseTest {

    private static final double LOOP_S = 0.02;

    @Rule public final TemporaryFolder logs = new TemporaryFolder();

    private final Map<String, Double> power = new HashMap<>();
    private final Map<String, Double> servo = new HashMap<>();
    private final List<String> events = new ArrayList<>();
    private double clock = 0;
    private double stopAtS = 1000;
    private PretendHardwareMap map;

    @Before
    public void buildPretendRobot() {
        map = new PretendHardwareMap();
        for (String n : new String[] {Names.FRONT_LEFT, Names.FRONT_RIGHT, Names.BACK_LEFT, Names.BACK_RIGHT,
                Names.INTAKE, Names.TRANSFER, Names.SHOOTER, Names.SHOOTER_2}) map.devices.put(n, motor(n));
        for (String n : new String[] {Names.TURRET_LEFT, Names.TURRET_RIGHT, Names.HOOD, Names.GATE,
                Names.FLOWER_BAR}) map.devices.put(n, servo(n));
    }

    @Test
    public void shootOpensTheGateFeedsThenStops() {
        TimedAuto auto = timed();
        auto.shoot();
        assertTrue(events.contains("gate " + RobotConstants.Gate.OPEN));
        assertTrue(events.contains("intake 1.0"));
        assertTrue(clock >= RobotConstants.Shooter.SHOOT_TIME_S);
        assertTrue(clock < RobotConstants.Shooter.SHOOT_TIME_S + RobotConstants.Shooter.SPIN_UP_TIMEOUT_S + 0.3);
        assertEquals(RobotConstants.Gate.CLOSED, servo.get(Names.GATE), 0);
        assertEquals(0, power.get(Names.INTAKE), 0);
    }

    @Test
    public void intakeForRunsThenStops() {
        TimedAuto auto = timed();
        auto.intakeFor(1.0);
        auto.loopOnce();
        assertTrue(events.contains("intake 1.0"));
        assertEquals(0, power.get(Names.INTAKE), 0);
        assertEquals(1.0, clock, 0.1);
    }

    @Test
    public void startIntakeKeepsRunningWhileDriving() {
        TimedAuto auto = timed();
        auto.startIntake();
        auto.driveForward(0.5);
        assertEquals(1.0, power.get(Names.INTAKE), 0);
        assertEquals("wheels stop at the end", 0, power.get(Names.FRONT_LEFT), 0);
    }

    @Test
    public void strafeLeftTurnsTheWheelsTheRightWay() {
        timed().strafeLeft(0.1);
        assertTrue(events.contains("frontLeft -0.5"));
        assertTrue(events.contains("backLeft 0.5"));
        assertTrue(events.contains("frontRight 0.5"));
        assertTrue(events.contains("backRight -0.5"));
    }

    @Test
    public void geethaDoesItsStepsInOrder() {
        GeethaOnPretendRobot auto = new GeethaOnPretendRobot();
        prepare(auto);
        auto.runAuto();
        int shot = events.indexOf("gate " + RobotConstants.Gate.OPEN);
        int left = events.indexOf("frontLeft -0.5");
        int back = events.lastIndexOf("frontRight -0.5");
        int leftAgain = events.lastIndexOf("backLeft 0.5");
        assertTrue(0 <= shot && shot < left && left < back && back < leftAgain);
        assertEquals(0, power.get(Names.SHOOTER), 0);
    }

    @Test
    public void pressingStopEndsEveryActionAtOnce() {
        TimedAuto auto = timed();
        stopAtS = 0.5;
        auto.driveForward(10);
        auto.shoot();
        auto.waitSeconds(10);
        auto.driveForward(10);
        assertTrue(clock < 1.0);
        assertEquals(0, power.get(Names.FRONT_LEFT), 0);
    }

    @Test
    public void driveToFollowsAPathToThePosition() {
        PedroAuto auto = pedro(Alliance.RED);
        auto.startAt(PedroAutoBase.position(-60, 60, 0));
        auto.driveTo(PedroAutoBase.position(-40, 36, 90));
        assertPose(auto.follower.here, -40, 36, Math.PI / 2);
        assertEquals(1, auto.follower.paths);
    }

    @Test
    public void blueGoesToTheOppositeSide() {
        PedroAuto auto = pedro(Alliance.BLUE);
        auto.startAt(PedroAutoBase.position(-60, 60, 0));
        assertPose(auto.follower.here, 60, -60, Math.PI);
        auto.curveTo(PedroAutoBase.position(-50, 50, 0), PedroAutoBase.position(-40, 36, 0));
        assertPose(auto.follower.here, 40, -36, Math.PI);
    }

    @Test
    public void turnToOnlyTurns() {
        PedroAuto auto = pedro(Alliance.RED);
        auto.startAt(PedroAutoBase.position(-60, 60, 0));
        auto.turnTo(90);
        assertPose(auto.follower.here, -60, 60, Math.PI / 2);
        assertEquals(0, auto.follower.paths);
    }

    @Test
    public void aStuckPathGivesUp() {
        PedroAuto auto = pedro(Alliance.RED);
        auto.follower.stuck = true;
        auto.driveTo(PedroAutoBase.position(-40, 36, 0));
        assertEquals(RobotConstants.Auto.DRIVE_TIMEOUT_S, clock, 0.2);
        assertFalse(auto.follower.following());
    }

    @Test
    public void losingThePositionStopsThePath() {
        PedroAuto auto = pedro(Alliance.RED);
        auto.follower.stuck = true;
        auto.loseThePositionAtS = 1.0;
        auto.driveTo(PedroAutoBase.position(-40, 36, 0));
        assertEquals(1.0, clock, 0.2);
        assertFalse(auto.follower.following());
        auto.driveTo(PedroAutoBase.position(0, 0, 0));   // skipped
        assertEquals(1, auto.follower.paths);
    }

    @Test
    public void theExampleAutoReachesItsLastPosition() {
        PedroAuto auto = pedro(Alliance.RED);
        auto.runAuto();
        assertPose(auto.follower.here, RobotConstants.Auto.PARK_SPOT.x(), RobotConstants.Auto.PARK_SPOT.y(), 0);
        assertEquals("shoots twice", 2, java.util.Collections.frequency(events, "gate " + RobotConstants.Gate.OPEN));
    }

    @Test
    public void anAutoRecordsItself() throws Exception {
        TimedAuto auto = timed();
        auto.shoot();
        auto.driveForward(0.5);
        auto.log.close();

        File file = new File(logs.getRoot(), "run-0001-TimedAuto.csv");
        List<String> lines = finishedFile(file, 40);
        String all = String.join("\n", lines);
        assertTrue(lines.get(0).startsWith("time_s,longest_loop_ms,alliance,robot_state"));
        assertTrue(all.contains("shoot"));
        assertTrue(all.contains("robot_state: SPINNING_UP -> SHOOTING"));
        assertTrue(all.contains("drive forward 0.50"));
        // Every row has every column. The events with commas are in quotes.
        int columns = lines.get(0).split(",", -1).length;
        for (String line : lines) {
            assertEquals(columns, line.replaceAll("\"[^\"]*\"", "x").split(",", -1).length);
        }
        String copyTo = System.getenv("SAMPLE_LOG");   // to look at a real file by hand
        if (copyTo != null) Files.write(new File(copyTo).toPath(), lines);
    }

    /** The log is saved by another thread, so wait for it. */
    private static List<String> finishedFile(File file, int atLeast) throws Exception {
        for (int i = 0; i < 200; i++) {
            if (file.exists() && Files.readAllLines(file.toPath()).size() >= atLeast) break;
            Thread.sleep(10);
        }
        Thread.sleep(100);
        return Files.readAllLines(file.toPath());
    }

    // ----- Pretend parts -----

    private TimedAuto timed() {
        TimedAuto auto = new TimedAuto();
        prepare(auto);
        return auto;
    }

    private PedroAuto pedro(Alliance alliance) {
        PedroAuto auto = new PedroAuto();
        prepare(auto);
        auto.alliance = alliance;
        return auto;
    }

    private void prepare(AutoBase auto) {
        auto.hardwareMap = map;
        auto.telemetry = (Telemetry) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {Telemetry.class}, (p, m, a) -> m.getReturnType() == boolean.class ? false : null);
        auto.setUp();
        events.clear();
    }

    private static void assertPose(Pose p, double x, double y, double heading) {
        assertEquals(x, p.x(), 1e-6);
        assertEquals(y, p.y(), 1e-6);
        assertEquals(0, org.firstinspires.ftc.teamcode.aim.AimMath.wrap(heading - p.heading()), 0.05);
    }

    private RobotLogger pretendLogger(AutoBase auto) {
        return new RobotLogger(auto.getClass().getSimpleName(), map, logs.getRoot());
    }

    private double tick() {
        return clock;
    }

    private class TimedAuto extends AutoBase {
        @Override public void runAuto() { }
        @Override RobotLogger createLogger() { return pretendLogger(this); }
        @Override boolean running() { return clock < stopAtS; }
        @Override double nowS() { return tick(); }
        @Override void updateDriving() { clock += LOOP_S; }
    }

    private class GeethaOnPretendRobot extends AutonomousGeetha {
        @Override RobotLogger createLogger() { return pretendLogger(this); }
        @Override boolean running() { return clock < stopAtS; }
        @Override double nowS() { return tick(); }
        @Override void updateDriving() { clock += LOOP_S; }
    }

    private class PedroAuto extends ExamplePedroAuto {
        PretendFollower follower;
        double loseThePositionAtS = 1000;
        @Override Follower createFollower() { return follower = new PretendFollower(); }
        @Override RobotLogger createLogger() { return pretendLogger(this); }
        @Override boolean running() { return clock < stopAtS; }
        @Override double nowS() { return tick(); }
        @Override void updateDriving() { super.updateDriving(); clock += LOOP_S; }
        @Override Pose pose() { return clock < loseThePositionAtS ? follower.pose() : null; }
    }

    /** The real one needs a library that only exists on the Control Hub. */
    private static class PretendHardwareMap extends HardwareMap {
        final Map<String, Object> devices = new HashMap<>();

        PretendHardwareMap() { super(null, null); }
        @Override public <T> T get(Class<? extends T> type, String name) {
            T device = tryGet(type, name);
            if (device == null) throw new IllegalArgumentException("missing " + name);
            return device;
        }
        @Override public <T> T tryGet(Class<? extends T> type, String name) {
            return type.cast(devices.get(name));
        }
        @Override public <T> List<T> getAll(Class<? extends T> type) { return new ArrayList<>(); }
    }

    /** Finishes each path after half a second, unless it is stuck. */
    private class PretendFollower extends Follower {
        Pose here = Pose.zero();
        boolean stuck = false;
        int paths = 0;
        private Pose goal;
        private double arriveS;

        PretendFollower() { super(null, null, null); }
        @Override public void follow(Path path) { paths++; goal = path.endPose(); arriveS = clock + 0.5; }
        @Override public void hold(Pose pose) { here = pose; }
        @Override public void stop() { goal = null; }
        @Override public boolean following() { return goal != null; }
        @Override public boolean manual() { return false; }
        @Override public void setPose(Pose pose) { here = pose; }
        @Override public Pose pose() { return here; }
        @Override public void update() {
            if (goal != null && !stuck && clock >= arriveS) { here = goal; goal = null; }
        }
    }

    private DcMotorEx motor(String name) {
        power.put(name, 0.0);
        boolean flywheel = name.equals(Names.SHOOTER) || name.equals(Names.SHOOTER_2);
        return (DcMotorEx) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {DcMotorEx.class},
                (p, m, a) -> {
                    if (m.getName().equals("setPower")) {
                        power.put(name, (Double) a[0]);
                        events.add(name + " " + a[0]);
                    }
                    if (m.getName().equals("getPower")) return power.get(name);
                    if (m.getName().equals("getCurrent")) return 1.5;
                    if (m.getName().equals("getVelocity")) {
                        return flywheel ? RobotConstants.Shooter.SHOOT_RPM * 28 / 60 : 0.0;
                    }
                    if (m.getName().equals("hashCode")) return System.identityHashCode(p);
                    if (m.getName().equals("equals")) return p == a[0];
                    if (m.getName().equals("toString")) return name;
                    return null;
                });
    }

    private Servo servo(String name) {
        return (Servo) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Servo.class},
                (p, m, a) -> {
                    if (m.getName().equals("setPosition")) {
                        servo.put(name, (Double) a[0]);
                        if (name.equals(Names.GATE)) events.add("gate " + a[0]);
                    }
                    if (m.getName().equals("hashCode")) return System.identityHashCode(p);
                    if (m.getName().equals("equals")) return p == a[0];
                    if (m.getName().equals("toString")) return name;
                    return null;
                });
    }
}
