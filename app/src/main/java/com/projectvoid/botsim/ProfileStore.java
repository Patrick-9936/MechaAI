package com.projectvoid.botsim;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;

/**
 * Loads/saves {@link Profile} from SharedPreferences "botsim_profile".
 * (was ProfileStore)
 */
public abstract class ProfileStore {
    public static final boolean SHOW_SMOOTH_MOVEMENT = false;

    public static Profile a(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("botsim_profile", 0);
        Profile profile = new Profile();
        profile.a = prefs.getString("mode", "БРОУЛБОЛ");
        String map = prefs.getString("map", "Super Beach");
        profile.b = map;
        if ("Супер-Бич".equals(map)) {
            profile.b = "Super Beach";
        }
        String brawlers = prefs.getString("brawlers", "");
        ArrayList<String> entries = (brawlers == null || brawlers.isEmpty())
                ? new ArrayList<String>()
                : new ArrayList<String>(Arrays.asList(brawlers.split("\u001f")));
        for (String entry : entries) {
            String[] parts = entry.split("\\|", 3);
            BrawlerPick pick;
            if (parts.length == 3) {
                try {
                    pick = new BrawlerPick(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                } catch (NumberFormatException unused) {
                    pick = new BrawlerPick(parts[0]);
                }
            } else {
                pick = new BrawlerPick(parts[0]);
            }
            profile.c.add(pick);
        }
        profile.e = prefs.getBoolean("autoStart", false);
        profile.f = prefs.getBoolean("keepScreenOn", true);
        profile.g = prefs.getBoolean("showFps", true);
        profile.h = prefs.getBoolean("saveStats", true);
        profile.i = prefs.getBoolean("stealthOverlay", false);
        profile.j = prefs.getInt("joystickSensitivity", 100);
        profile.k = prefs.getInt("actionDelay", 100);
        profile.l = prefs.getString("battleMode", "СРЕДНЯЯ ДИСТАНЦИЯ");
        profile.m = prefs.getString("playstyle", "universal_smart_v5");
        profile.n = "accessibility";
        profile.o = prefs.getInt("menuScale", 0);
        profile.p = prefs.getInt("menuWidthDp", 0);
        profile.q = prefs.getInt("menuHeightDp", 0);
        profile.r = !SHOW_SMOOTH_MOVEMENT ? true : prefs.getBoolean("continuousJoystick", true);
        profile.s = prefs.getBoolean("showTapDebug", false);
        profile.t = prefs.getBoolean("showBotState", false);
        profile.u = prefs.getBoolean("autoClicker", false);
        String pushes = prefs.getString("pushes", "");
        profile.d.addAll((pushes == null || pushes.isEmpty())
                ? new ArrayList<String>()
                : new ArrayList<String>(Arrays.asList(pushes.split("\u001f"))));
        profile.v = prefs.getInt("matches", 0);
        profile.z = prefs.getString("lang", "");
        profile.w = prefs.getInt("wins", 0);
        profile.x = prefs.getInt("losses", 0);
        profile.y = prefs.getLong("totalSeconds", 0L);
        return profile;
    }

    public static void b(Context context, Profile profile) {
        SharedPreferences.Editor editor = context.getSharedPreferences("botsim_profile", 0).edit()
                .putString("mode", profile.a)
                .putString("map", profile.b);
        StringBuilder brawlers = new StringBuilder();
        LinkedHashSet<String> seen = new LinkedHashSet<String>();
        for (Object item : profile.c) {
            BrawlerPick pick = (BrawlerPick) item;
            if (pick != null && pick.a != null && !pick.a.isEmpty() && seen.add(pick.a)) {
                if (brawlers.length() > 0) {
                    brawlers.append("\u001f");
                }
                brawlers.append(pick.a + "|" + pick.b + "|" + pick.c);
            }
        }
        editor.putString("brawlers", brawlers.toString())
                .putBoolean("autoStart", profile.e)
                .putBoolean("keepScreenOn", profile.f)
                .putBoolean("showFps", profile.g)
                .putBoolean("saveStats", profile.h)
                .putBoolean("stealthOverlay", profile.i)
                .putInt("joystickSensitivity", profile.j)
                .putInt("actionDelay", profile.k)
                .putString("battleMode", profile.l)
                .putString("playstyle", profile.m)
                .putString("inputMode", profile.n)
                .putInt("menuScale", profile.o)
                .putInt("menuWidthDp", profile.p)
                .putInt("menuHeightDp", profile.q)
                .putBoolean("continuousJoystick", profile.r)
                .putBoolean("showTapDebug", profile.s)
                .putBoolean("showBotState", profile.t)
                .putBoolean("autoClicker", profile.u);
        StringBuilder pushes = new StringBuilder();
        for (Object item : new LinkedHashSet<Object>(profile.d)) {
            String push = (String) item;
            if (push != null && !push.isEmpty()) {
                if (pushes.length() > 0) {
                    pushes.append("\u001f");
                }
                pushes.append(push);
            }
        }
        editor.putString("pushes", pushes.toString())
                .putInt("matches", profile.v)
                .putString("lang", profile.z)
                .putInt("wins", profile.w)
                .putInt("losses", profile.x)
                .putLong("totalSeconds", profile.y)
                .apply();
    }
}
