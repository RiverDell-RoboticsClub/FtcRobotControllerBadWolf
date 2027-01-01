package org.firstinspires.ftc.teamcode.logging;

import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;
import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.robot.Robot;
import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.Names;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Records everything the robot does. Each run makes one CSV file, which opens in Google Sheets.
 *
 * WATCH IT LIVE: join the robot's Wi-Fi and open http://192.168.43.1:8080/badwolf/log.html
 * The same page downloads old runs. docs/ROBOT-LOGS.md says what every column means.
 *
 * To log something new, add one line next to the other log.add() lines:
 *   log.add("my_number", 12.3);
 * To note something that happened once:
 *   log.event("arm hit the limit");
 */
public final class RobotLogger {

    private static final String[] MOTORS = {Names.FRONT_LEFT, Names.FRONT_RIGHT, Names.BACK_LEFT,
            Names.BACK_RIGHT, Names.INTAKE, Names.TRANSFER, Names.SHOOTER, Names.SHOOTER_2};
    private static final int EVENTS_ON_PAGE = 200;

    /** The run the live page shows. */
    private static volatile RobotLogger latest;

    private final String opModeName;
    private final File folder;
    private final DcMotorEx[] motors = new DcMotorEx[MOTORS.length];
    private final double[] amps = new double[MOTORS.length];
    private int nextAmps = 0;

    private Map<String, String> row = new LinkedHashMap<>();   // the row being filled in
    private volatile Map<String, String> lastRow = new LinkedHashMap<>();
    private final List<String> newEvents = new ArrayList<>();
    private final List<String> pageEvents = Collections.synchronizedList(new ArrayList<>());
    private List<String> columns;   // fixed by the first row

    private double lastRowS = Double.NEGATIVE_INFINITY;
    private double lastLoopS = Double.NaN;
    private double longestLoopS = 0;
    private volatile boolean running = false;
    private volatile String fileName = "";

    // Saving is done by a helper thread, so a slow memory card cannot slow the robot down.
    private ExecutorService saver;
    private FileWriter file;

    public RobotLogger(String opModeName, HardwareMap hardwareMap) {
        this(opModeName, hardwareMap, folder());
    }

    /** The tests use this one to save somewhere else. */
    public RobotLogger(String opModeName, HardwareMap hardwareMap, File folder) {
        this.opModeName = opModeName;
        this.folder = folder;
        for (int i = 0; i < MOTORS.length; i++) {
            motors[i] = hardwareMap.get(DcMotorEx.class, MOTORS[i]);
        }
        Arrays.fill(amps, Double.NaN);
    }

    /** Where the files are on the Control Hub: /sdcard/FIRST/badwolf-logs */
    static File folder() {
        return new File(AppUtil.FIRST_FOLDER, "badwolf-logs");
    }

    static RobotLogger latest() {
        return latest;
    }

    // ----- Use these in an OpMode -----

    /** Call every loop. True when it is time for a new row: then add() everything and call writeRow(). */
    public boolean due(double nowS) {
        if (!RobotConstants.Logging.ENABLED) return false;
        if (!Double.isNaN(lastLoopS)) longestLoopS = Math.max(longestLoopS, nowS - lastLoopS);
        lastLoopS = nowS;
        if (nowS - lastRowS < RobotConstants.Logging.ROW_EVERY_S) return false;
        lastRowS = nowS;

        row = new LinkedHashMap<>();
        add("time_s", nowS);
        add("longest_loop_ms", longestLoopS * 1000);
        longestLoopS = 0;
        return true;
    }

    /** A number. NaN is saved as an empty cell. */
    public void add(String name, double value) {
        boolean usable = !Double.isNaN(value) && !Double.isInfinite(value);
        row.put(name, usable ? String.format(Locale.ROOT, "%.3f", value) : "");
    }

    /** Words, a state, or true / false. Every change is also noted as an event. */
    public void add(String name, Object value) {
        String text = value == null ? "" : value.toString();
        row.put(name, text);
        String before = lastRow.get(name);
        if (before != null && !before.equals(text)) event(name + ": " + before + " -> " + text);
    }

    /** Notes something that happened. It is saved with the next row. */
    public void event(String what) {
        if (RobotConstants.Logging.ENABLED) newEvents.add(what);
    }

    /** Everything the robot itself knows. */
    public void addRobot(Robot robot) {
        add("battery_volts", robot.batteryVolts());

        add("shooter_rpm", robot.shooter.getCurrentRpm());
        add("shooter_target_rpm", robot.shooter.getTargetRpm());
        add("shooter_at_speed", robot.shooter.isAtTarget() ? 1 : 0);
        add("shooter_encoder_fault", robot.shooter.encoderFault());
        add("shooter2_fault", robot.shooter.secondMotorFault());
        add("gate_open", robot.gate.isOpen());
        add("hood_position", robot.hood.position());
        add("flower_bar_down", robot.flowerBar.isDown());

        add("turret_wanted_deg", robot.turret.commandDeg());
        add("turret_estimated_deg", robot.turret.estimatedAngleDeg());
        add("turret_on_target", robot.turret.isOnTarget() ? 1 : 0);
        add("turret_reachable", robot.turret.isReachable());
        add("pinpoint", robot.pinpointStatus());

        // Asking a motor for its current is slow, so ask one motor per row and keep the others' last value.
        amps[nextAmps] = motors[nextAmps].getCurrent(CurrentUnit.AMPS);
        nextAmps = (nextAmps + 1) % motors.length;
        for (int i = 0; i < motors.length; i++) {
            add(MOTORS[i] + "_power", motors[i].getPower());
            add(MOTORS[i] + "_amps", amps[i]);
            // The shooter's speed is above, in rpm.
            if (!MOTORS[i].startsWith(Names.SHOOTER)) add(MOTORS[i] + "_ticks_per_s", motors[i].getVelocity());
        }
    }

    /** What the driver is pressing. */
    public void addGamepad(String name, Gamepad g) {
        add(name + "_left_x", g.left_stick_x);
        add(name + "_left_y", g.left_stick_y);
        add(name + "_right_x", g.right_stick_x);
        add(name + "_right_y", g.right_stick_y);
        add(name + "_left_trigger", g.left_trigger);
        add(name + "_right_trigger", g.right_trigger);
        add(name + "_buttons", buttons(g));
    }

    /** Saves the row. */
    public void writeRow() {
        if (columns == null) begin();
        row.put("events", String.join("; ", newEvents));
        for (String e : newEvents) pageEvents.add(row.get("time_s") + "s  " + e);
        while (pageEvents.size() > EVENTS_ON_PAGE) pageEvents.remove(0);
        newEvents.clear();

        List<String> cells = new ArrayList<>();
        for (String c : columns) cells.add(row.containsKey(c) ? row.get(c) : "");
        save(csvLine(cells));
        lastRow = row;
    }

    /** Call when the OpMode stops. */
    public void close() {
        if (saver == null) return;
        if (!newEvents.isEmpty()) {
            row = new LinkedHashMap<>(lastRow);
            writeRow();
        }
        running = false;
        saver.execute(() -> {
            try {
                if (file != null) file.close();
            } catch (IOException e) {
                // nothing left to save
            }
            file = null;
        });
        saver.shutdown();
        saver = null;
    }

    // ----- For the live page -----

    /** Everything the page needs. Called from the web server's thread. */
    Map<String, Object> snapshot() {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("opMode", opModeName);
        s.put("file", fileName);
        s.put("running", running);
        s.put("values", lastRow);
        synchronized (pageEvents) {
            s.put("events", new ArrayList<>(pageEvents));
        }
        return s;
    }

    // ----- Files -----

    private void begin() {
        columns = new ArrayList<>(row.keySet());
        columns.add("events");
        running = true;
        latest = this;
        saver = Executors.newSingleThreadExecutor();
        String header = csvLine(columns);
        saver.execute(() -> {
            try {
                folder.mkdirs();
                int run = deleteOldRuns() + 1;
                // A run number, because the Control Hub's clock is often wrong.
                String name = String.format(Locale.ROOT, "run-%04d-%s.csv", run, opModeName);
                file = new FileWriter(new File(folder, name));
                file.write(header);
                fileName = name;
            } catch (IOException e) {
                file = null;   // no file, but the robot and the live page still work
            }
        });
    }

    /** Keeps the newest runs so the Control Hub does not fill up. Returns the newest run number. */
    private int deleteOldRuns() {
        List<String> runs = runs(folder);
        for (int i = RobotConstants.Logging.KEEP_RUNS - 1; i < runs.size(); i++) {
            new File(folder, runs.get(i)).delete();
        }
        return runs.isEmpty() ? 0 : runNumber(runs.get(0));
    }

    /** The saved runs, newest first. */
    static List<String> runs(File folder) {
        List<String> runs = new ArrayList<>();
        String[] names = folder.list();
        if (names != null) {
            for (String n : names) if (n.matches("run-\\d+-.*\\.csv")) runs.add(n);
        }
        Collections.sort(runs, (a, b) -> Integer.compare(runNumber(b), runNumber(a)));
        return runs;
    }

    private static int runNumber(String name) {
        return Integer.parseInt(name.split("-")[1]);
    }

    private void save(String line) {
        saver.execute(() -> {
            if (file == null) return;
            try {
                file.write(line);
                file.flush();   // saved now, even if the battery comes out
            } catch (IOException e) {
                file = null;
            }
        });
    }

    private static String csvLine(List<String> cells) {
        StringBuilder line = new StringBuilder();
        for (String cell : cells) {
            if (line.length() > 0) line.append(',');
            boolean quote = cell.contains(",") || cell.contains("\"") || cell.contains("\n");
            line.append(quote ? '"' + cell.replace("\"", "\"\"") + '"' : cell);
        }
        return line.append('\n').toString();
    }

    private static String buttons(Gamepad g) {
        List<String> held = new ArrayList<>();
        if (g.a) held.add("a");
        if (g.b) held.add("b");
        if (g.x) held.add("x");
        if (g.y) held.add("y");
        if (g.left_bumper) held.add("left_bumper");
        if (g.right_bumper) held.add("right_bumper");
        if (g.dpad_up) held.add("dpad_up");
        if (g.dpad_down) held.add("dpad_down");
        if (g.dpad_left) held.add("dpad_left");
        if (g.dpad_right) held.add("dpad_right");
        return held.isEmpty() ? "none" : String.join("+", held);
    }
}
