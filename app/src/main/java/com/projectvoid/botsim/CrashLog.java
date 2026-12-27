package com.projectvoid.botsim;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Date;

/**
 * Minimal crash logger: records the uncaught-exception stack trace to
 * {@code files/last_crash.txt} and {@code Android/data/com.projectvoid.botsim/files/last_crash.txt}
 * (when external storage is available), then delegates to the previous handler so the normal
 * crash dialog / system behaviour is unchanged. All I/O is wrapped so the logger can never make
 * a crash worse.
 */
public final class CrashLog {
    private static volatile boolean installed;

    private CrashLog() {
    }

    public static void install(Context context) {
        if (installed || context == null) {
            return;
        }
        installed = true;
        final Context app = context.getApplicationContext() != null ? context.getApplicationContext() : context;
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override // java.lang.Thread.UncaughtExceptionHandler
            public void uncaughtException(Thread thread, Throwable error) {
                try {
                    StringWriter buffer = new StringWriter();
                    PrintWriter writer = new PrintWriter(buffer);
                    writer.println(new Date().toString() + " thread=" + thread.getName());
                    if (error != null) {
                        error.printStackTrace(writer);
                        Throwable cause = error.getCause();
                        int depth = 0;
                        while (cause != null && cause != error && depth++ < 8) {
                            writer.println("Caused by:");
                            cause.printStackTrace(writer);
                            cause = cause.getCause();
                        }
                    }
                    writer.flush();
                    String text = buffer.toString();
                    File internal = new File(app.getFilesDir(), "last_crash.txt");
                    writeFile(internal, text);
                    File externalDir = app.getExternalFilesDir(null);
                    if (externalDir != null) {
                        writeFile(new File(externalDir, "last_crash.txt"), text);
                    }
                } catch (Throwable ignored) {
                }
                if (previous != null) {
                    previous.uncaughtException(thread, error);
                } else {
                    android.os.Process.killProcess(android.os.Process.myPid());
                    System.exit(10);
                }
            }
        });
    }

    private static void writeFile(File file, String text) {
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(file, false);
            out.write(text.getBytes("UTF-8"));
            out.flush();
        } catch (Throwable ignored) {
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
