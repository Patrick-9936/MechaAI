package com.projectvoid.botsim.protection;

import java.io.BufferedReader;
import java.io.FileReader;

/**
 * Native anti-debug (libvoidshield: nativeAntiDebug) + pure-Java fallback with the same rules.
 * Original behavior: checks /proc/self/status "TracerPid:" and /proc/self/maps markers.
 */
public final class AntiDebug {
    private static final String[] MARKERS = {
            "frida", "gadget", "gum-js-loop", "linjector", "xposed", "libsubstrate"
    };

    private AntiDebug() {}

    /** Prefer JNI library when available; fall back to identical Java checks. */
    public static boolean isDebuggerDetected() {
        if (NativeShield.ensureLoaded()) {
            try {
                return NativeShield.antiDebug();
            } catch (Throwable ignored) {
            }
        }
        return isDebuggerDetectedJava();
    }

    public static boolean isDebuggerDetectedJava() {
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/self/status"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("TracerPid:")) {
                    long pid = Long.parseLong(line.substring(10).trim());
                    if (pid != 0) return true;
                    break;
                }
            }
        } catch (Throwable ignored) {
        }
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/self/maps"))) {
            String line;
            while ((line = br.readLine()) != null) {
                for (String marker : MARKERS) {
                    if (line.contains(marker)) return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
}
