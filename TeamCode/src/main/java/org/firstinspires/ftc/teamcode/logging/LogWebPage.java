package org.firstinspires.ftc.teamcode.logging;

import android.content.Context;

import com.google.gson.Gson;
import com.qualcomm.robotcore.util.WebHandlerManager;

import org.firstinspires.ftc.ftccommon.external.WebHandlerRegistrar;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.Response;

/**
 * Gives the log page its data. The page itself is TeamCode/src/main/assets/badwolf/log.html.
 *
 *   /badwolf/live            what the robot is doing now
 *   /badwolf/runs            the names of the saved runs, newest first
 *   /badwolf/run             the newest run's CSV file
 *   /badwolf/run?name=...    one run's CSV file
 *
 * The robot app finds the method below by itself. You do not need to call it.
 */
public final class LogWebPage {
    private LogWebPage() { }

    private static final Gson GSON = new Gson();

    @WebHandlerRegistrar
    public static void addPages(Context context, WebHandlerManager pages) {
        pages.register("/badwolf/live", session -> {
            RobotLogger log = RobotLogger.latest();
            return json(log == null ? Collections.emptyMap() : log.snapshot());
        });
        pages.register("/badwolf/runs", session -> json(RobotLogger.runs(RobotLogger.folder())));
        pages.register("/badwolf/run", session -> {
            List<String> asked = session.getParameters().get("name");
            return csv(asked == null || asked.isEmpty() ? null : asked.get(0));
        });
    }

    private static Response json(Object data) {
        Response r = NanoHTTPD.newFixedLengthResponse(Response.Status.OK, "application/json", GSON.toJson(data));
        r.addHeader("Cache-Control", "no-cache");
        return r;
    }

    private static Response csv(String name) throws IOException {
        List<String> runs = RobotLogger.runs(RobotLogger.folder());
        if (name == null && !runs.isEmpty()) name = runs.get(0);
        // Only files from the list, so nobody can read the rest of the Control Hub.
        if (name == null || !runs.contains(name)) {
            return NanoHTTPD.newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "No such run");
        }
        Response r = NanoHTTPD.newChunkedResponse(Response.Status.OK, "text/csv",
                new FileInputStream(new File(RobotLogger.folder(), name)));
        r.addHeader("Content-Disposition", "attachment; filename=\"" + name + "\"");
        r.addHeader("Cache-Control", "no-cache");
        return r;
    }
}
