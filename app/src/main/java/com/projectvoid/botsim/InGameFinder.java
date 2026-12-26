package com.projectvoid.botsim;

import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.media.Image;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.nio.ByteBuffer;
import java.util.Iterator;
import java.util.List;

/**
 * In-game "find player" automation (was InGameFinder): drives the Brawl Stars friend
 * search UI via accessibility — detects the search icon with template patterns,
 * focuses the editable field, types the query, confirms the found player and
 * navigates back. Entries kept for the engine cluster: reset(), step(AutoGrindController, Image).
 */
public final class InGameFinder {
    public static final int[] PATTERN_A = {0, 0, 0, 0, 0, 0, 0, 14, 60, 77, 56, 13, 0, 0, 0, 0, 0, 0, 0, 0, 0, 8, 130, 232, 254, 255, 253, 227, 111, 6, 0, 0, 0, 0, 0, 0, 9, 182, 255, 255, 255, 255, 255, 255, 254, 160, 16, 25, 0, 0, 0, 1, 139, 255, 255, 243, 164, 127, 172, 247, 255, 255, 121, 41, 0, 0, 0, 26, 238, 255, 239, 64, 17, 24, 16, 81, 245, 255, 229, 39, 0, 0, 0, 86, 255, 255, 131, 26, 46, 46, 45, 24, 159, 255, 254, 75, 0, 0, 0, 115, 255, 255, 79, 45, 46, 46, 46, 43, 106, 255, 255, 96, 0, 0, 0, 101, 255, 255, 99, 44, 46, 46, 46, 42, 127, 255, 255, 85, 0, 0, 0, 52, 251, 255, 198, 34, 45, 46, 45, 37, 215, 255, 247, 47, 0, 0, 0, 6, 194, 255, 254, 178, 61, 40, 68, 192, 255, 255, 176, 27, 0, 0, 18, 119, 204, 255, 255, 255, 251, 244, 252, 255, 255, 230, 46, 41, 0, 21, 194, 255, 255, 224, 219, 255, 255, 255, 255, 255, 209, 53, 31, 46, 2, 169, 255, 255, 255, 145, 21, 104, 169, 187, 167, 97, 22, 31, 46, 46, 6, 218, 255, 255, 226, 37, 8, 2, 1, 2, 1, 2, 10, 13, 13, 13, 1, 108, 239, 214, 46, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 17, 9, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    public static final int[] PATTERN_B = {0, 0, 0, 0, 2, 37, 79, 101, 102, 84, 45, 5, 0, 0, 0, 0, 0, 0, 0, 32, 122, 154, 152, 149, 149, 151, 154, 133, 48, 0, 0, 0, 0, 0, 45, 147, 150, 143, 138, 141, 141, 141, 142, 149, 152, 66, 1, 0, 0, 31, 147, 148, 140, 105, 108, 133, 141, 133, 94, 131, 146, 152, 52, 0, 25, 117, 149, 139, 105, 223, 246, 115, 115, 132, 240, 116, 138, 147, 137, 9, 50, 151, 143, 92, 226, 255, 255, 243, 181, 254, 255, 236, 107, 142, 150, 60, 74, 146, 141, 63, 132, 254, 255, 255, 255, 255, 255, 183, 56, 141, 146, 97, 88, 142, 141, 134, 46, 172, 255, 255, 255, 255, 180, 40, 118, 141, 143, 114, 86, 137, 141, 120, 134, 249, 255, 255, 255, 255, 236, 98, 138, 141, 142, 113, 66, 133, 140, 81, 243, 255, 255, 254, 255, 255, 255, 232, 100, 141, 140, 95, 38, 128, 137, 79, 88, 248, 247, 97, 178, 255, 252, 136, 57, 140, 136, 59, 22, 104, 130, 135, 66, 98, 78, 64, 41, 175, 93, 52, 128, 135, 123, 34, 36, 34, 121, 130, 132, 73, 84, 135, 117, 36, 71, 132, 134, 128, 55, 60, 38, 15, 46, 119, 126, 132, 133, 133, 133, 131, 133, 128, 123, 65, 27, 88, 0, 0, 0, 35, 102, 119, 123, 125, 125, 123, 120, 111, 50, 22, 73, 93, 0, 0, 0, 0, 5, 40, 75, 91, 92, 77, 46, 14, 33, 70, 93, 93};
    public static int state;
    public static int sessionId;
    public static String query;
    public static long stateTime;
    public static long nextActionTime;
    public static float clickX;
    public static float clickY;
    public static int lastResult;
    public static int confirmCount;
    public static int cycles;
    public static long loseTime;
    public static long lastBackTime;
    public static int attempts;
    public static int backCount;
    public static int typeAttempts;
    public static boolean foundFlag;

    public static synchronized void reset() {
        state = 0;
        query = null;
        nextActionTime = 0L;
    }

    /**
     * Pattern search over the right half of the captured frame: builds a 1/8th-height
     * luma image and correlates the 16x16 pattern at five block sizes, returning the
     * best match center packed as (x << 16) | y, or 0.
     */
    public static int e(Image image, int[] pattern) {
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int width = image.getWidth();
        int height = image.getHeight();
        int rowStride = plane.getRowStride();
        int pixelStride = plane.getPixelStride();
        if (width < height || height < 160 || pixelStride < 3) {
            return 0;
        }
        int position = buffer.position();
        int rows = (height + 7) / 8;
        byte[] luma = new byte[rows * width];
        byte[] rowBuf = new byte[((width - 1) * pixelStride) + 3];
        ByteBuffer dup = buffer.duplicate();
        for (int r = 0; r < rows; r++) {
            dup.position((r * rowStride) + position);
            dup.get(rowBuf);
            for (int x = width / 2; x < width; x++) {
                int off = x * pixelStride;
                luma[(r * width) + x] = (byte) (((((rowBuf[off + 1] & 255) * 2) + (rowBuf[off] & 255)) + (rowBuf[off + 2] & 255)) >> 2);
            }
        }
        int step = Math.max(1, height / 420);
        int sum = 0;
        int sumSq = 0;
        for (int v : pattern) {
            sum += v;
            sumSq += v * v;
        }
        double sumD = sum;
        double patternVar = ((double) sumSq) - ((sumD * sumD) / 256.0d);
        int[] blocks = {60, 54, 66, 48, 72};
        double best = 0.79d;
        int bestPacked = 0;
        for (int b = 0; b < 5; b++) {
            int block = (blocks[b] * height) / 1000;
            int[] offsets = new int[16];
            for (int i = 0; i < 16; i++) {
                offsets[i] = (((i * 2) + 1) * block) / 32;
            }
            for (int y = 0; ((double) (y + block)) < ((double) height) * 0.125d; y += step) {
                for (int x = width / 2; ((double) (x + block)) < ((double) width) * 0.94d; x += step) {
                    int half = block / 2;
                    int cy = y + half;
                    int cx = x + half;
                    int centerOff = (cx * pixelStride) + (cy * rowStride) + position;
                    if (pattern == PATTERN_A) {
                        int span = pixelStride * block;
                        if ((buffer.get((span / 4) + centerOff) & 255) < 115 && (buffer.get((span / 3) + centerOff) & 255) < 115) {
                            continue;
                        }
                    }
                    int sI = 0;
                    int sII = 0;
                    int sIB = 0;
                    int k = 0;
                    for (int py = 0; py < 16; py++) {
                        int rowBase = ((y + offsets[py]) * width) + x;
                        for (int px = 0; px < 16; px++) {
                            int val = luma[rowBase + offsets[px]] & 255;
                            sI += val;
                            sII += val * val;
                            sIB += val * pattern[k++];
                        }
                    }
                    double s = sI;
                    double varI = ((double) sII) - ((s * s) / 256.0d);
                    if (varI < 230400.0d) {
                        continue;
                    }
                    double corr = (((double) sIB) - ((s * sumD) / 256.0d)) / Math.sqrt(varI * patternVar);
                    if (corr > best) {
                        best = corr;
                        bestPacked = (cx << 16) | cy;
                    }
                }
            }
        }
        return bestPacked;
    }

    public static boolean c(AccessibilityNodeInfo node) {
        if (node != null) {
            String pkg = node.getPackageName() == null ? "" : node.getPackageName().toString();
            if ("com.supercell.brawlstars".contentEquals(pkg)) {
                return true;
            }
        }
        return false;
    }

    public static boolean h(BotAccessibilityService service, AccessibilityNodeInfo node, int packed, Image image) {
        if (packed == 0 || !c(node)) {
            return false;
        }
        Rect rect = new Rect();
        node.getBoundsInScreen(rect);
        if (rect.width() <= rect.height()) {
            return false;
        }
        float fx = (packed >>> 16) / (float) image.getWidth();
        float fy = (packed & 65535) / (float) image.getHeight();
        Path path = new Path();
        path.moveTo((fx * rect.width()) + rect.left, (fy * rect.height()) + rect.top);
        return service.dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path, 0L, 65L)).build(), null, null);
    }

    /** Locate the result row (green name + blue badge + red-tinted row), packed (x<<16)|y. */
    public static int g(Image image) {
        int width = image.getWidth();
        int height = image.getHeight();
        if (width < height || height < 160) {
            return 0;
        }
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int rowStride = plane.getRowStride();
        int pixelStride = plane.getPixelStride();
        int position = buffer.position();
        int bestCol = 0;
        int bestCount = 0;
        for (int col = width / 8; col < ((double) width) * 0.74d; col += Math.max(1, height / 180)) {
            int count = 0;
            for (int row = 0; row < 20; row++) {
                int idx = (col * pixelStride) + (((((row * 8) + 230) * height) / 1000) * rowStride) + position;
                int r = buffer.get(idx) & 255;
                int gr = buffer.get(idx + 1) & 255;
                int b = buffer.get(idx + 2) & 255;
                if (gr > 123 && gr > r + 55 && gr > b + 55) {
                    count++;
                }
            }
            if (count > bestCount) {
                bestCol = col;
                bestCount = count;
            }
        }
        if (bestCount >= 13) {
            double colD = bestCol;
            double heightD = height;
            if (colD >= 0.31d * heightD && (heightD * 0.4d) + colD < width) {
                int blue = 0;
                for (int row = 0; row < 24; row++) {
                    for (int col = 0; col < 20; col++) {
                        int px = ((((col * 16) + (row < 12 ? 79 : -315)) * height) / 1000) + bestCol;
                        if (px < 0) {
                            return 0;
                        }
                        int idx = (px * pixelStride) + (((((row * 22) + 184) * height) / 1000) * rowStride) + position;
                        int r = buffer.get(idx) & 255;
                        int gr = buffer.get(idx + 1) & 255;
                        int b = buffer.get(idx + 2) & 255;
                        if (b > 115 && b > gr + 40 && b > r + 85) {
                            blue++;
                        }
                    }
                }
                if (blue < 437) {
                    return 0;
                }
                int red = 0;
                for (int row = 1; row <= 9; row++) {
                    for (int col = 0; col < 40; col++) {
                        int px = ((((col * 7) + 120) * height) / 1000) + ((int) (clickX * width));
                        if (px >= width) {
                            break;
                        }
                        int idx = (px * pixelStride) + (((row * height) / 100) * rowStride) + position;
                        int r = buffer.get(idx) & 255;
                        int gr = buffer.get(idx + 1) & 255;
                        int b = buffer.get(idx + 2) & 255;
                        if (r > 150 && r > gr + 70 && r > b + 70) {
                            red++;
                        }
                    }
                }
                if (red < 12) {
                    return 0;
                }
                return ((bestCol - ((height * 16) / 100)) << 16) | ((height * 285) / 1000);
            }
        }
        return 0;
    }

    /** 1 when an application-overlay window is present, 0 when only type-1 windows, else -1. */
    public static int d(BotAccessibilityService service) {
        try {
            List<AccessibilityWindowInfo> windows = service.getWindows();
            if (windows != null && !windows.isEmpty()) {
                try {
                    boolean hasInputMethod = false;
                    for (AccessibilityWindowInfo window : windows) {
                        if (window.getType() != 2) {
                            if (window.getType() == 1) {
                                hasInputMethod = true;
                            }
                        } else {
                            Iterator<AccessibilityWindowInfo> it = windows.iterator();
                            while (it.hasNext()) {
                                it.next().recycle();
                            }
                            return 1;
                        }
                    }
                    int result = hasInputMethod ? 0 : -1;
                    Iterator<AccessibilityWindowInfo> it2 = windows.iterator();
                    while (it2.hasNext()) {
                        it2.next().recycle();
                    }
                    return result;
                } catch (Throwable th) {
                    Iterator<AccessibilityWindowInfo> it3 = windows.iterator();
                    while (it3.hasNext()) {
                        it3.next().recycle();
                    }
                    throw th;
                }
            }
        } catch (RuntimeException unused) {
        }
        return -1;
    }

    /** True when the top part of the screen shows the white search dialog. */
    public static boolean b(Image image) {
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int white = 0;
        int total = 0;
        for (int row = 0; row < 7; row++) {
            for (int col = 0; col < 18; col++) {
                int idx = (plane.getPixelStride() * ((image.getWidth() * ((col * 5) + 5)) / 100))
                        + (plane.getRowStride() * ((image.getHeight() * ((row * 6) + 60)) / 100))
                        + buffer.position();
                int r = buffer.get(idx) & 255;
                int gr = buffer.get(idx + 1) & 255;
                int bl = buffer.get(idx + 2) & 255;
                if (r > 172 && gr > 172 && bl > 172 && Math.max(r, Math.max(gr, bl)) - Math.min(r, Math.min(gr, bl)) < 32) {
                    white++;
                }
                total++;
            }
        }
        return white * 4 > total * 3;
    }

    public static void a(boolean z, long now) {
        foundFlag = z;
        lastBackTime = 0L;
        loseTime = 0L;
        backCount = 0;
        state = 7;
        stateTime = now;
    }

    public static void f(AutoGrindController session, int i2, long now) {
        session.e();
        session.i = System.currentTimeMillis();
        state = i2;
        stateTime = now;
        nextActionTime = now + 280;
    }

    public static synchronized boolean step(AutoGrindController session, Image image) {
        try {
            long now = SystemClock.uptimeMillis();
            try {
                if (!session.k && !session.l) {
                    if (session.f != 3) {
                        return false;
                    }
                    if (query == null || session.e != sessionId) {
                        reset();
                        BrawlerMeta info = session.f();
                        if (info != null && info.b != null) {
                            String q = info.b.trim();
                            query = q;
                            sessionId = session.e;
                            typeAttempts = 0;
                            attempts = 0;
                            cycles = 0;
                            confirmCount = 0;
                            lastResult = 0;
                            foundFlag = false;
                            try {
                                state = (q.isEmpty() || query.length() > 48) ? 6 : 1;
                                stateTime = now;
                            } catch (RuntimeException unused) {
                                return true;
                            }
                        }
                        return false;
                    }
                    if (now < nextActionTime) {
                        return true;
                    }
                    nextActionTime = 125 + now;
                    BotAccessibilityService service = BotAccessibilityService.m;
                    if (service == null) {
                        return true;
                    }
                    AccessibilityNodeInfo root = service.getRootInActiveWindow();
                    try {
                        if (!c(root)) {
                            loseTime = 0L;
                            if (root != null) {
                                root.recycle();
                            }
                            return true;
                        }
                        int windowType = d(service);
                        boolean hasDialog = windowType == 1 || b(image);
                        AccessibilityNodeInfo focus = root.findFocus(1);
                        if (!c(focus) || !focus.isEditable() || !focus.isEnabled() || focus.isPassword() || !focus.isFocused()) {
                            if (focus != null) {
                                focus.recycle();
                            }
                            focus = null;
                        }
                        try {
                            if (state == 1) {
                                if (!hasDialog && focus == null) {
                                    int hit = e(image, PATTERN_A);
                                    if (hit != 0 && h(service, root, hit, image)) {
                                        clickX = (hit >>> 16) / (float) image.getWidth();
                                        clickY = (hit & 65535) / (float) image.getHeight();
                                        attempts++;
                                        long t = SystemClock.uptimeMillis();
                                        state = 2;
                                        stateTime = t;
                                        nextActionTime = t + 150;
                                    } else if (now - stateTime > 2100) {
                                        f(session, 6, now);
                                    }
                                    if (focus != null) {
                                        focus.recycle();
                                    }
                                    root.recycle();
                                    return true;
                                }
                                int hit2 = e(image, PATTERN_A);
                                if (hit2 == 0) {
                                    if (focus != null) {
                                        focus.recycle();
                                    }
                                    root.recycle();
                                    return true;
                                }
                                clickX = (hit2 >>> 16) / (float) image.getWidth();
                                clickY = (hit2 & 65535) / (float) image.getHeight();
                                state = 2;
                                stateTime = now;
                            }
                            int st = state;
                            if (st == 2 || st == 3) {
                                if (focus == null || focus.getText() == null || !query.equalsIgnoreCase(focus.getText().toString().trim())) {
                                    if (focus != null && (typeAttempts < 3)) {
                                        long dt = now - stateTime;
                                        if (dt < 3000) {
                                            if (state == 3 && dt < 550) {
                                                focus.recycle();
                                                root.recycle();
                                                return true;
                                            }
                                            typeAttempts++;
                                            Bundle bundle = new Bundle();
                                            bundle.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", query);
                                            if (focus.performAction(2097152, bundle)) {
                                                state = 3;
                                                stateTime = now;
                                                nextActionTime = now + 200;
                                            } else {
                                                nextActionTime = now + 320;
                                            }
                                            focus.recycle();
                                            root.recycle();
                                            return true;
                                        }
                                    }
                                    int st2 = state;
                                    if (st2 != 3 || focus != null || hasDialog || now - stateTime < 550) {
                                        if (now - stateTime < (st2 == 3 ? 1700 : 3000)) {
                                            if (focus != null) {
                                                focus.recycle();
                                            }
                                            root.recycle();
                                            return true;
                                        }
                                        if (!hasDialog && focus == null && attempts < 2 && typeAttempts == 0) {
                                            state = 1;
                                            stateTime = now;
                                            if (focus != null) {
                                                focus.recycle();
                                            }
                                            root.recycle();
                                            return true;
                                        }
                                        if (focus != null && typeAttempts > 0) {
                                            Bundle clear = new Bundle();
                                            clear.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", "");
                                            focus.performAction(2097152, clear);
                                        }
                                        a(false, now);
                                    } else {
                                        a(true, now);
                                    }
                                } else {
                                    a(true, now);
                                }
                            }
                            int st3 = state;
                            if (st3 != 7 && (hasDialog || (windowType < 0 && focus != null))) {
                                a(st3 == 4, now);
                            }
                            int st4 = state;
                            if (st4 == 7) {
                                boolean z3 = windowType < 0 && focus != null;
                                if (hasDialog || z3) {
                                    loseTime = 0L;
                                    int count = backCount;
                                    if (count == 0 || now - lastBackTime >= 1050) {
                                        if (count < (windowType == 1 ? 3 : 1)
                                                && (windowType == 1 || hasDialog || z3)
                                                && (windowType != 1 || d(service) == 1)) {
                                            service.performGlobalAction(1);
                                            lastBackTime = now;
                                            backCount++;
                                            nextActionTime = now + 300;
                                        }
                                    }
                                    if (focus != null) {
                                        focus.recycle();
                                    }
                                    root.recycle();
                                    return true;
                                }
                                long lose = loseTime;
                                if (lose == 0) {
                                    loseTime = now;
                                    if (focus != null) {
                                        focus.recycle();
                                    }
                                    root.recycle();
                                    return true;
                                }
                                if (now - lose < 300) {
                                    if (focus != null) {
                                        focus.recycle();
                                    }
                                    root.recycle();
                                    return true;
                                }
                                int code = 4;
                                if (!foundFlag) {
                                    code = typeAttempts > 0 ? 5 : 6;
                                }
                                f(session, code, now);
                                if (focus != null) {
                                    focus.recycle();
                                }
                                root.recycle();
                                return true;
                            }
                            if (st4 == 8) {
                                Image.Plane plane = image.getPlanes()[0];
                                ByteBuffer buffer = plane.getBuffer();
                                int height = image.getHeight();
                                int red = 0;
                                for (int row = 395; row < 425; row += 2) {
                                    for (int col = 70; col < 190; col += 3) {
                                        int idx = (plane.getPixelStride() * ((col * height) / 450)) + (plane.getRowStride() * ((row * height) / 450)) + buffer.position();
                                        int r = buffer.get(idx) & 255;
                                        int gr = buffer.get(idx + 1) & 255;
                                        int bl = buffer.get(idx + 2) & 255;
                                        if (r >= 200 && gr >= 140 && gr <= r + 30 && bl < 105) {
                                            red++;
                                        }
                                    }
                                }
                                if (red > 270) {
                                    session.e();
                                    session.f = 4;
                                    if (focus != null) {
                                        focus.recycle();
                                    }
                                    root.recycle();
                                    return true;
                                }
                                if (now - stateTime < 2300) {
                                    if (focus != null) {
                                        focus.recycle();
                                    }
                                    root.recycle();
                                    return true;
                                }
                                confirmCount = 0;
                                state = 4;
                                stateTime = now;
                            }
                            int st5 = state;
                            if (st5 != 4) {
                                if (st5 != 5) {
                                    boolean result = st5 != 6;
                                    if (focus != null) {
                                        focus.recycle();
                                    }
                                    root.recycle();
                                    return result;
                                }
                                int hit3 = e(image, PATTERN_B);
                                float dx = ((hit3 >>> 16) - (clickX * image.getWidth())) / image.getHeight();
                                if (hit3 != 0) {
                                    double dxd = dx;
                                    if (dxd > 0.12d && dxd < 0.39d
                                            && Math.abs(((hit3 & 65535) / (float) image.getHeight()) - clickY) < 0.035d
                                            && h(service, root, hit3, image)) {
                                        f(session, 6, now);
                                        nextActionTime = now + 520;
                                    } else if (now - stateTime > 1200) {
                                        f(session, 6, now);
                                    }
                                } else if (now - stateTime > 1200) {
                                    f(session, 6, now);
                                }
                                if (focus != null) {
                                    focus.recycle();
                                }
                                root.recycle();
                                return true;
                            }
                            session.i = System.currentTimeMillis();
                            int found = g(image);
                            if (found == 0 || cycles >= 2) {
                                confirmCount = 0;
                                if (now - stateTime < 3900) {
                                    if (focus != null) {
                                        focus.recycle();
                                    }
                                    root.recycle();
                                    return false;
                                }
                                f(session, 5, now);
                                if (focus != null) {
                                    focus.recycle();
                                }
                                root.recycle();
                                return true;
                            }
                            if (Math.abs((lastResult >>> 16) - (found >>> 16)) > ((double) image.getHeight()) * 0.04d) {
                                confirmCount = 0;
                            }
                            lastResult = found;
                            int confirm = confirmCount + 1;
                            confirmCount = confirm;
                            if (confirm >= 2 && h(service, root, found, image)) {
                                cycles++;
                                long t2 = SystemClock.uptimeMillis();
                                state = 8;
                                stateTime = t2;
                                nextActionTime = t2 + 230;
                            }
                            if (focus != null) {
                                focus.recycle();
                            }
                            root.recycle();
                            return true;
                        } catch (Throwable th) {
                            if (focus != null) {
                                focus.recycle();
                            }
                            throw th;
                        }
                    } catch (Throwable th2) {
                        if (root != null) {
                            root.recycle();
                        }
                        throw th2;
                    }
                }
                return true;
            } catch (RuntimeException unused2) {
                return true;
            }
        } catch (Throwable th3) {
            throw th3;
        }
    }
}
