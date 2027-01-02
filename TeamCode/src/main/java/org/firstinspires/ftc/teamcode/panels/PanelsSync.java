package org.firstinspires.ftc.teamcode.panels;

import com.bylazar.configurables.Plugin;
import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.robotcore.util.RobotLog;

import org.firstinspires.ftc.teamcode.robot.RobotConstants.Feed;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.Gate;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.Hood;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.Shooter;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShooterGains;
import org.firstinspires.ftc.teamcode.robot.RobotConstants.ShotData;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Makes the numbers typed into Panels reach the robot, every loop, without uploading again.
 * Panels is at http://192.168.43.1:8001. How to use it: docs/Shooter-Tuning-Guide.pdf
 *
 * The real numbers stay in RobotConstants. To put one more on a page: add a field to the page, then
 * one link() line below. The last two numbers are the smallest and largest value allowed.
 *
 * Why this is needed (found and fixed by 33950, BioHORS pull request 211): Sloth, which comes with
 * Pedro's tuners, gives the OpModes their own copy of our classes. Panels edits the other copy, so
 * without this class typing into Panels does NOTHING. Do not just put @Configurable somewhere else.
 */
public final class PanelsSync {

    private static final List<Link> LINKS = new ArrayList<>();

    static {
        // The copy Panels edits is the one its own library can see.
        addLinks(Configurable.class.getClassLoader(), LINKS);
    }

    private PanelsSync() { }

    static void addLinks(ClassLoader panelsLoader, List<Link> links) {
        Page page = new Page(Shooter1Speed.class, panelsLoader, links);
        page.link("shootRpm", Shooter.class, "SHOOT_RPM", 0, 6000);
        page.link("idleRpm", Shooter.class, "IDLE_RPM", 0, 6000);
        page.gain("readyWithinRpm", "rpmTolerance", 1, 500);
        page.link("spinUpTimeoutS", Shooter.class, "SPIN_UP_TIMEOUT_S", 0, 10);
        page.link("boostRpmPerShot", Shooter.class, "BOOST_RPM_PER_SHOT", 0, 1000);
        page.link("boostMaxRpm", Shooter.class, "BOOST_MAX_RPM", 0, 1000);
        page.link("boostSpacingS", Shooter.class, "BOOST_SHOT_SPACING_S", 0, 5);
        page.link("dpadStepRpm", Shooter.class, "RPM_TRIM_STEP", 0, 500);

        page = new Page(Shooter2Gains.class, panelsLoader, links);
        page.gain("kF", "kF", 0, 2);
        page.gain("kS", "kS", 0, 0.5);
        page.gain("kP", "kP", 0, 0.1);
        page.gain("kI", "kI", 0, 0.1);
        page.gain("kD", "kD", 0, 0.01);
        page.gain("bangBangRpm", "bangBangRpm", 0, 6000);
        page.gain("topSpeedTicksPerSec", "ffReferenceMaxTicksPerSec", 500, 5000);
        page.gain("rpmFilter", "rpmFilterAlpha", 0.1, 1);
        page.gain("powerFilter", "powerSmoothingAlpha", 0.1, 1);
        page.link("shooter2Power", Shooter.class, "SHOOTER_2_POWER", 0, 1);

        page = new Page(Shooter3Feeding.class, panelsLoader, links);
        page.link("shootTimeS", Shooter.class, "SHOOT_TIME_S", 0, 10);
        page.link("intakeShootPower", Feed.class, "INTAKE_SHOOT_POWER", 0, 1);
        page.link("transferShootPower", Feed.class, "TRANSFER_SHOOT_POWER", 0, 1);
        page.link("gateOpen", Gate.class, "OPEN", 0, 1);
        page.link("gateClosed", Gate.class, "CLOSED", 0, 1);
        page.link("intakePower", Feed.class, "INTAKE_POWER", 0, 1);
        page.link("transferIntakePower", Feed.class, "TRANSFER_INTAKE_POWER", 0, 1);
        page.link("outtakePower", Feed.class, "OUTTAKE_POWER", 0, 1);

        page = new Page(Shooter4Hood.class, panelsLoader, links);
        page.link("hoodPosition", Hood.class, "DEFAULT_POS", 0, 1);
        page.link("hoodStickSpeed", Hood.class, "TRIM_PER_S", 0, 2);
        page.link("positionAtSteepest", Hood.class, "POS_AT_STEEP", 0, 1);
        page.link("positionAtFlattest", Hood.class, "POS_AT_FLAT", 0, 1);
        page.link("shotTableOn", Shooter.class, "SHOT_TABLE_ENABLED", 0, 1);
        page.link("shotTableSpeedScale", ShotData.class, "RPM_SCALE", 0.5, 1.5);
    }

    /** Typed into Panels: goes to the robot. Changed by the robot (the auto tune): goes to Panels. */
    public static void sync() {
        for (String page : sync(LINKS)) {
            try {
                Plugin.INSTANCE.refreshClass(page);   // Panels does not notice the robot's changes by itself
            } catch (RuntimeException e) {
                RobotLog.ee("PanelsSync", e, "Panels shows an old number");   // never stop the robot for this
            }
        }
    }

    /** Returns the pages where the robot changed a number. */
    static Set<String> sync(List<Link> links) {
        Set<String> changedPages = new LinkedHashSet<>();
        for (Link link : links) {
            if (link.sync()) changedPages.add(link.page.getDeclaringClass().getName());
        }
        return changedPages;
    }

    /** Every number that is different from the code. They are lost when the robot restarts. */
    public static List<String> unsavedChanges() {
        return unsavedChanges(LINKS);
    }

    static List<String> unsavedChanges(List<Link> links) {
        List<String> lines = new ArrayList<>();
        for (Link link : links) {
            Object now = get(link.robot, link.owner);
            if (!now.equals(link.inTheCode)) lines.add(link.name + " = " + now + ";");
        }
        return lines;
    }

    /** One page, in the copy that Panels edits. */
    private static final class Page {
        private final Class<?> page;
        private final List<Link> links;

        Page(Class<?> ours, ClassLoader panelsLoader, List<Link> links) {
            this.links = links;
            try {
                page = Class.forName(ours.getName(), true, panelsLoader);
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }

        /** A number in one of RobotConstants' sections. */
        void link(String pageField, Class<?> section, String name, double min, double max) {
            links.add(new Link(field(page, pageField), field(section, name), null,
                    section.getSimpleName() + "." + name, min, max));
        }

        /** A number in RobotConstants.ShooterGains. */
        void gain(String pageField, String name, double min, double max) {
            links.add(new Link(field(page, pageField), field(ShooterGains.SHOOTER.getClass(), name),
                    ShooterGains.SHOOTER, "SHOOTER." + name, min, max));
        }
    }

    /** One number on a page and the same number in RobotConstants. */
    static final class Link {
        private final Field page;
        private final Field robot;
        private final Object owner;      // null for a static field
        private final String name;
        private final double min;
        private final double max;
        private final Object inTheCode;
        private Object last;

        Link(Field page, Field robot, Object owner, String name, double min, double max) {
            this.page = page;
            this.robot = robot;
            this.owner = owner;
            this.name = name;
            this.min = min;
            this.max = max;
            inTheCode = get(robot, owner);
            last = inTheCode;
        }

        /** True if the robot changed the number on the page. */
        boolean sync() {
            Object typed = get(page, null);
            if (!typed.equals(last)) {
                last = allowed(typed);
                set(robot, owner, last);
            } else {
                last = get(robot, owner);
            }
            if (typed.equals(last)) return false;
            set(page, null, last);
            return true;
        }

        /** Keeps a typing mistake, such as 24800 rpm, inside the limits. */
        private Object allowed(Object typed) {
            if (!(typed instanceof Double)) return typed;   // true or false
            double value = (Double) typed;
            if (Double.isNaN(value)) return last;
            return Math.max(min, Math.min(max, value));
        }
    }

    private static Field field(Class<?> in, String name) {
        try {
            return in.getField(name);
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(in.getSimpleName() + " has no public " + name, e);
        }
    }

    private static Object get(Field field, Object owner) {
        try {
            return field.get(owner);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void set(Field field, Object owner, Object value) {
        try {
            field.set(owner, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
