package org.firstinspires.ftc.teamcode.panels;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import com.bylazar.configurables.annotations.Configurable;
import com.bylazar.configurables.annotations.Sorter;

import org.firstinspires.ftc.teamcode.robot.RobotConstants;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShooterGains;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Two copies of our classes, as Sloth makes on the robot. From 33950's PanelsTwinTest. */
public class PanelsSyncTest {

    private static final Class<?>[] PAGES =
            {Shooter1Speed.class, Shooter2Gains.class, Shooter3Feeding.class, Shooter4Hood.class};

    /** Loads its own copy of our classes, and everything else normally. */
    private static final class SecondCopy extends ClassLoader {
        SecondCopy() {
            super(PanelsSyncTest.class.getClassLoader());
        }

        @Override
        protected synchronized Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!name.startsWith("org.firstinspires.ftc.teamcode.")) return super.loadClass(name, resolve);
            Class<?> loaded = findLoadedClass(name);
            if (loaded != null) return loaded;
            try (InputStream in = getResourceAsStream(name.replace('.', '/') + ".class")) {
                if (in == null) throw new ClassNotFoundException(name);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
                return defineClass(name, out.toByteArray(), 0, out.size());
            } catch (IOException e) {
                throw new ClassNotFoundException(name, e);
            }
        }
    }

    private final ClassLoader panels = new SecondCopy();
    private final List<PanelsSync.Link> links = new ArrayList<>();
    private double shootRpm, kP;
    private boolean shotTable;

    @Before
    public void twoCopies() {
        shootRpm = RobotConstants.Shooter.SHOOT_RPM;
        shotTable = RobotConstants.Shooter.SHOT_TABLE_ENABLED;
        kP = ShooterGains.SHOOTER.kP;
        PanelsSync.addLinks(panels, links);
    }

    @After
    public void putBack() {
        RobotConstants.Shooter.SHOOT_RPM = shootRpm;
        RobotConstants.Shooter.SHOT_TABLE_ENABLED = shotTable;
        ShooterGains.SHOOTER.kP = kP;
    }

    private Field inPanels(Class<?> page, String name) throws Exception {
        Class<?> copy = Class.forName(page.getName(), true, panels);
        assertNotSame("two copies, as on the robot", page, copy);
        return copy.getField(name);
    }

    @Test
    public void typedNumbersReachTheRobot() throws Exception {
        inPanels(Shooter1Speed.class, "shootRpm").set(null, 2600.0);
        inPanels(Shooter2Gains.class, "kP").set(null, 0.004);
        inPanels(Shooter4Hood.class, "shotTableOn").set(null, !shotTable);
        PanelsSync.sync(links);
        assertEquals(2600, RobotConstants.Shooter.SHOOT_RPM, 0);
        assertEquals(0.004, ShooterGains.SHOOTER.kP, 0);
        assertEquals(!shotTable, RobotConstants.Shooter.SHOT_TABLE_ENABLED);

        List<String> unsaved = PanelsSync.unsavedChanges(links);
        assertEquals(3, unsaved.size());
        assertTrue(unsaved.contains("Shooter.SHOOT_RPM = 2600.0;"));
        assertTrue(unsaved.contains("SHOOTER.kP = 0.004;"));
    }

    @Test
    public void theAutoTunesResultShowsInPanelsAndStays() throws Exception {
        ShooterGains.SHOOTER.kP = 0.005;
        assertEquals("only that page is sent again",
                Collections.singleton(Shooter2Gains.class.getName()), PanelsSync.sync(links));
        assertEquals(0.005, inPanels(Shooter2Gains.class, "kP").getDouble(null), 0);
        assertTrue(PanelsSync.sync(links).isEmpty());
        assertEquals("the old number must not come back", 0.005, ShooterGains.SHOOTER.kP, 0);
    }

    @Test
    public void aTypingMistakeStaysInsideTheLimits() throws Exception {
        Field page = inPanels(Shooter1Speed.class, "shootRpm");
        page.set(null, 24800.0);
        PanelsSync.sync(links);
        assertEquals(6000, RobotConstants.Shooter.SHOOT_RPM, 0);
        assertEquals("Panels shows what the robot uses", 6000, page.getDouble(null), 0);
        page.set(null, Double.NaN);
        PanelsSync.sync(links);
        assertEquals(6000, RobotConstants.Shooter.SHOOT_RPM, 0);
    }

    /** Changes every single field on every page, so a forgotten or swapped link fails here. */
    @Test
    public void everyFieldIsLinkedAndItsNormalValueIsAllowed() throws Exception {
        PanelsSync.sync(links);
        assertTrue("nothing typed, nothing changed", PanelsSync.unsavedChanges(links).isEmpty());
        for (Class<?> page : PAGES) {
            assertTrue(page.isAnnotationPresent(Configurable.class));
            for (Field f : page.getFields()) {
                assertTrue(f.getName() + " needs a @Sorter", f.isAnnotationPresent(Sorter.class));
                Field typed = inPanels(page, f.getName());
                Object normal = typed.get(null);
                Object other = normal instanceof Boolean ? (Object) !(Boolean) normal
                        : (Object) ((Double) normal == 0 ? 0.001 : (Double) normal * 0.9);
                typed.set(null, other);
                PanelsSync.sync(links);
                assertEquals(f.getName(), 1, PanelsSync.unsavedChanges(links).size());
                typed.set(null, normal);
                PanelsSync.sync(links);
                assertEquals(f.getName(), Collections.emptyList(), PanelsSync.unsavedChanges(links));
            }
        }
    }
}
