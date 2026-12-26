package com.projectvoid.botsim;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Watches the Brawl Stars window for native Android alert dialogs (disconnect / reload /
 * retry prompts) and clicks the matching button automatically. Runs a 2 s poll loop as
 * well as reacting to window-state accessibility events.
 */
public final class DialogWatcher {
    private static final long ACTION_COOLDOWN_MS = 2500;
    private static final String GAME_PKG = "com.supercell.brawlstars";
    private static final long POLL_MS = 2000;
    private static final String[][] TABLE = {
            {"idle disconnect", "reload"},
            {"connection lost", "retry login"},
            {"connection error", "try again"},
            {"cannot rejoin", "reload"}
    };
    private static final String[][] TABLE_RU = {
            {"бездейств", "перезайти"},
            {"потерян", "вход"},
            {"ошибка соединения", "попробовать"},
            {"невозможно", "перезайти"}
    };
    private static Context ctx;
    private static Handler handler;
    private static volatile long lastAction;
    private static volatile long lastQuiet;

    public static void start(final AccessibilityService accessibilityService) {
        ctx = accessibilityService.getApplicationContext();
        if (handler != null) {
            return;
        }
        handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(new Runnable() {
            @Override // java.lang.Runnable
            public void run() {
                DialogWatcher.poll(accessibilityService);
                if (DialogWatcher.handler != null) {
                    DialogWatcher.handler.postDelayed(this, DialogWatcher.POLL_MS);
                }
            }
        }, POLL_MS);
        log("WATCHER started");
    }

    public static void stop() {
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
        handler = null;
    }

    public static void onEvent(AccessibilityService accessibilityService, AccessibilityEvent event) {
        CharSequence packageName;
        if (event == null || (packageName = event.getPackageName()) == null || !GAME_PKG.contentEquals(packageName)) {
            return;
        }
        int type = event.getEventType();
        if (type == 32 || type == 2048) {
            check(accessibilityService);
        }
    }

    public static void poll(AccessibilityService accessibilityService) {
        check(accessibilityService);
    }

    private static void check(AccessibilityService accessibilityService) {
        try {
            long now = System.currentTimeMillis();
            if (now - lastAction < ACTION_COOLDOWN_MS) {
                return;
            }
            AccessibilityNodeInfo root = accessibilityService.getRootInActiveWindow();
            if (root == null) {
                return;
            }
            CharSequence packageName = root.getPackageName();
            if (packageName == null || !GAME_PKG.contentEquals(packageName)) {
                root.recycle();
                return;
            }
            List<AccessibilityNodeInfo> titles = root.findAccessibilityNodeInfosByViewId("android:id/alertTitle");
            if (titles != null && !titles.isEmpty()) {
                String titleNorm = norm(titles.get(0).getText());
                String messageNorm = "";
                List<AccessibilityNodeInfo> messages = root.findAccessibilityNodeInfosByViewId("android:id/message");
                if (messages != null && !messages.isEmpty() && messages.get(0).getText() != null) {
                    messageNorm = norm(messages.get(0).getText());
                }
                ArrayList<AccessibilityNodeInfo> buttons = new ArrayList<AccessibilityNodeInfo>();
                String[] buttonIds = {"android:id/button1", "android:id/button2", "android:id/button3"};
                for (int i = 0; i < buttonIds.length; i++) {
                    List<AccessibilityNodeInfo> found = root.findAccessibilityNodeInfosByViewId(buttonIds[i]);
                    if (found != null) {
                        for (AccessibilityNodeInfo node : found) {
                            if (node != null && node.isVisibleToUser()) {
                                buttons.add(node);
                            }
                        }
                    }
                }
                int tableIndex = -1;
                for (int i = 0; i < TABLE.length; i++) {
                    if (titleNorm.contains(TABLE[i][0]) || messageNorm.contains(TABLE[i][0])) {
                        tableIndex = i;
                        break;
                    }
                }
                if (tableIndex < 0) {
                    for (int i = 0; i < TABLE_RU.length; i++) {
                        if (titleNorm.contains(TABLE_RU[i][0]) || messageNorm.contains(TABLE_RU[i][0])) {
                            tableIndex = i;
                            break;
                        }
                    }
                }
                if (tableIndex >= 0) {
                    String targetEn = TABLE[tableIndex][1];
                    String targetRu = TABLE_RU[tableIndex][1];
                    AccessibilityNodeInfo target = null;
                    for (AccessibilityNodeInfo button : buttons) {
                        String label = norm(button.getText());
                        if (label.contains(targetEn) || label.contains(targetRu)) {
                            target = button;
                            break;
                        }
                    }
                    if (target == null && buttons.size() == 1) {
                        target = buttons.get(0);
                    }
                    if (target == null) {
                        for (AccessibilityNodeInfo button : buttons) {
                            if (button.isClickable()) {
                                target = button;
                                break;
                            }
                        }
                    }
                    if (target == null) {
                        log("DIALOG SEEN title=[" + titleNorm + "] msg=[" + messageNorm + "] buttons=" + buttons.size() + " -> NO TARGET");
                    } else {
                        target.performAction(16);
                        lastAction = now;
                        log("DIALOG HIT title=[" + titleNorm + "] msg=[" + messageNorm + "] buttons=" + buttons.size() + " -> CLICK");
                    }
                } else if (!titleNorm.isEmpty()) {
                    StringBuilder labels = new StringBuilder();
                    Iterator<AccessibilityNodeInfo> it = buttons.iterator();
                    while (it.hasNext()) {
                        labels.append('[').append(norm(it.next().getText())).append(']');
                    }
                    log("DIALOG UNKNOWN title=[" + titleNorm + "] msg=[" + messageNorm + "] buttons=" + labels);
                }
                root.recycle();
                return;
            }
            long quietNow = System.currentTimeMillis();
            if (quietNow - lastQuiet > 30000) {
                lastQuiet = quietNow;
                log("game fg, no native dialog");
            }
            root.recycle();
        } catch (Throwable th) {
        }
    }

    private static String norm(CharSequence charSequence) {
        return charSequence == null
                ? ""
                : charSequence.toString().toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9а-яё ]", " ")
                        .replaceAll("\\s+", " ")
                        .trim();
    }

    private static void log(String str) {
        try {
            Log.i("DIALOGWATCH", str);
        } catch (Throwable th) {
        }
        try {
            Context c = ctx;
            File dir = c != null ? c.getExternalFilesDir(null) : null;
            if (dir == null) {
                dir = new File("/sdcard/Android/data/com.projectvoid.botsim/files");
            }
            if (!dir.exists()) {
                dir.mkdirs();
            }
            FileWriter writer = null;
            try {
                writer = new FileWriter(new File(dir, "vd.log"), true);
                writer.write(System.currentTimeMillis() + " DIALOGWATCH " + str + "\n");
                writer.close();
            } catch (Throwable th2) {
                if (writer != null) {
                    try {
                        writer.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable th3) {
        }
    }
}
