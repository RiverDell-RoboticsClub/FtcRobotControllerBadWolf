package org.firstinspires.ftc.teamcode.logging;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

public class RobotLoggerTest {

    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void writesARowOnlyWhenOneIsDue() {
        RobotLogger log = logger("Test");
        assertTrue(log.due(0));
        log.writeRow();
        assertFalse(log.due(0.02));
        assertTrue(log.due(0.06));
        log.writeRow();
        log.close();
    }

    @Test
    public void aChangedStateBecomesAnEventAndNanIsEmpty() throws Exception {
        RobotLogger log = logger("Test");
        log.due(0);
        log.add("state", "IDLE");
        log.add("x", Double.NaN);
        log.writeRow();
        log.due(1);
        log.add("state", "a, \"b\"");
        log.add("x", 2);
        log.writeRow();
        log.close();
        List<String> lines = lines("run-0001-Test.csv", 3);
        assertEquals("time_s,longest_loop_ms,state,x,events", lines.get(0));
        assertEquals("0.000,0.000,IDLE,,", lines.get(1));
        assertEquals("1.000,1000.000,\"a, \"\"b\"\"\",2.000,\"state: IDLE -> a, \"\"b\"\"\"", lines.get(2));
        // The live page shows the same thing, as JSON.
        assertTrue(new Gson().toJson(RobotLogger.latest().snapshot()).contains("\"running\":false"));
    }

    @Test
    public void numbersRunsInOrderAndDeletesOnlyOldRuns() throws Exception {
        for (int i = 1; i <= 60; i++) folder.newFile(String.format("run-%04d-Old.csv", i));
        folder.newFile("keep-me.txt");
        RobotLogger log = logger("New");
        log.due(0);
        log.writeRow();
        log.close();
        lines("run-0061-New.csv", 2);
        List<String> runs = RobotLogger.runs(folder.getRoot());
        assertEquals(RobotConstants.Logging.KEEP_RUNS, runs.size());
        assertEquals("run-0061-New.csv", runs.get(0));
        assertTrue(new File(folder.getRoot(), "keep-me.txt").exists());
    }

    @Test
    public void aFolderItCannotUseDoesNotStopTheRobot() throws Exception {
        RobotLogger log = new RobotLogger("Test", new AnyMap(), folder.newFile("not-a-folder"));
        for (int i = 0; i < 5; i++) {
            assertTrue(log.due(i));
            log.writeRow();
        }
        log.close();
    }

    private RobotLogger logger(String name) {
        return new RobotLogger(name, new AnyMap(), folder.getRoot());
    }

    private List<String> lines(String name, int count) throws Exception {
        File file = new File(folder.getRoot(), name);
        for (int i = 0; i < 200; i++) {
            if (file.exists() && Files.readAllLines(file.toPath()).size() >= count) break;
            Thread.sleep(10);
        }
        return Files.readAllLines(file.toPath());
    }

    /** These tests never read a motor. */
    private static class AnyMap extends HardwareMap {
        AnyMap() { super(null, null); }
        @Override public <T> T get(Class<? extends T> type, String name) { return null; }
    }
}
