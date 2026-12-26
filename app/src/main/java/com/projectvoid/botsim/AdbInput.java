package com.projectvoid.botsim;

import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.InputEvent;
import android.view.MotionEvent;
import android.view.WindowManager;
import java.util.ArrayDeque;
import java.util.Locale;
import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuBinderWrapper;
import rikka.shizuku.SystemServiceHelper;

/**
 * ADB/Shizuku touch injector. Injects MotionEvents either through the Shizuku
 * UserService ({@link IShizukuInput}) or directly via the "input" system service binder,
 * and drives multi-pointer gestures with a 4-slot pointer table.
 * (was AdbInput)
 */
public final class AdbInput {
    public static volatile Context J;
    public static volatile AdbInput K;
    public static volatile boolean L;
    public static volatile int P;
    public static Shizuku.UserServiceArgs Q;
    public static InputServiceConnection R;
    public static volatile long S;
    public static volatile boolean T;

    public static final Handler I = new Handler(Looper.getMainLooper());
    public static volatile String M = "";
    public static volatile String N = L10n.c("не активирован");
    public static volatile String O = L10n.c("не привязан");

    public float A;
    public long B;
    public long C;
    public long D;
    public final ArrayDeque E;
    public long F;
    public boolean G;
    public final UiRunnable H;
    public volatile IShizukuInput a;
    public final ShizukuBinderWrapper b;
    public final int c;
    public final String d;
    public int e = 1;
    public int f = 1;
    public volatile int g;
    public volatile boolean h;
    public final PointerSlot i;
    public final PointerSlot j;
    public final PointerSlot k;
    public final PointerSlot l;
    public final PointerSlot[] m;
    public final HandlerThread n;
    public final Handler o;
    public float p;
    public float q;
    public float r;
    public float s;
    public long t;
    public long u;
    public long v;
    public boolean w;
    public float x;
    public float y;
    public float z;

    public AdbInput(ShizukuBinderWrapper binder) {
        PointerSlot slot0 = new PointerSlot(0);
        this.i = slot0;
        PointerSlot slot1 = new PointerSlot(1);
        this.j = slot1;
        PointerSlot slot2 = new PointerSlot(2);
        this.k = slot2;
        PointerSlot slot3 = new PointerSlot(3);
        this.l = slot3;
        this.m = new PointerSlot[]{slot0, slot1, slot2, slot3};
        this.E = new ArrayDeque();
        this.H = new UiRunnable(UiRunnable.ACTION_ADB_TICK, this);
        this.b = binder;
        String label = L10n.c("AOSP таблица");
        int code = -1;
        try {
            Integer txCode = SystemServiceHelper.getTransactionCode(
                    "android.hardware.input.IInputManager$Stub", "injectInputEvent");
            if (txCode != null && txCode.intValue() > 0) {
                code = txCode.intValue();
                label = "device Stub";
            }
        } catch (Throwable th) {
            th.toString();
        }
        if (code <= 0) {
            int sdk = Build.VERSION.SDK_INT;
            code = (sdk >= 35 ? 10 : sdk == 34 ? 9 : sdk == 33 ? 8 : sdk >= 27 ? 7 : 4) + 1;
        }
        this.c = code;
        this.d = label;
        HandlerThread thread = new HandlerThread("adb-touch");
        this.n = thread;
        thread.start();
        this.o = new Handler(thread.getLooper());
    }

    /** Single-pointer MotionEvent helper (center tap self-test). */
    public static MotionEvent A(long downTime, long eventTime, int action, float x, float y) {
        MotionEvent.PointerProperties[] props = {new MotionEvent.PointerProperties()};
        MotionEvent.PointerProperties prop = props[0];
        prop.id = 0;
        prop.toolType = 1;
        MotionEvent.PointerCoords[] coords = {new MotionEvent.PointerCoords()};
        MotionEvent.PointerCoords coord = coords[0];
        coord.x = x;
        coord.y = y;
        coord.pressure = action == 1 ? 0.0f : 1.0f;
        coord.size = 0.02f;
        return MotionEvent.obtain(downTime, eventTime, action, 1, props, coords, 0, 0, 1.0f, 1.0f, 0, 0, 4098, 0);
    }

    /** No-op in this build (kept for API compatibility). */
    public static synchronized void a(Context context) {
    }

    /** Direct binder mode (no Shizuku UserService). */
    public static synchronized void b() {
        if (K != null) {
            return;
        }
        if (!ShizukuState.a()) {
            M = L10n.c("Shizuku не готов");
            N = M;
            return;
        }
        try {
            IBinder systemService = SystemServiceHelper.getSystemService("input");
            if (systemService == null) {
                M = L10n.c("системная служба input недоступна");
                N = M;
                return;
            }
            AdbInput input = new AdbInput(new ShizukuBinderWrapper(systemService));
            if (!input.s()) {
                M = L10n.c("probe не прошёл — нестандартная прошивка?");
                N = M;
                input.o.post(new AdbInputRunnable(input, 0));
                input.n.quitSafely();
                return;
            }
            K = input;
            M = "";
            N = L10n.c("прямой режим · inject code +") + (input.c - 1) + " (" + input.d + ")";
        } catch (Throwable th) {
            M = th.getClass().getSimpleName() + ": " + th.getMessage();
            N = M;
        }
    }

    /** Returns null in this build (kept for API compatibility). */
    public static AdbInput c() {
        return null;
    }

    /** Binds the Shizuku UserService (up to 3 attempts). */
    public static void d(Context context) {
        if (L || P >= 3) {
            return;
        }
        P++;
        L = true;
        O = L10n.c("привязка UserService (попытка ") + P + "/3)…";
        N = O;
        try {
            h(context);
            Shizuku.bindUserService(Q, R);
            I.postDelayed(new AdbBindRunnable(context, 0), 25000L);
        } catch (Throwable th) {
            L = false;
            O = "bindUserService: " + th.getClass().getSimpleName() + ": " + th.getMessage();
            w(context);
        }
    }

    public static float f(int limit, float value) {
        return Math.max(1.0f, Math.min(limit - 2.0f, value));
    }

    public static void h(Context context) {
        Q = new Shizuku.UserServiceArgs(new ComponentName(context.getPackageName(), ShizukuInputService.class.getName()))
                .processNameSuffix("input")
                .daemon(false)
                .debuggable(false)
                .version(P + 10);
        if (R == null) {
            R = new InputServiceConnection();
        }
    }

    public static boolean l() {
        return c() != null;
    }

    public static boolean m() {
        String manufacturer = Build.MANUFACTURER;
        String lower = manufacturer == null ? "" : manufacturer.toLowerCase(Locale.ROOT);
        return lower.contains("xiaomi") || lower.contains("redmi") || lower.contains("poco") || lower.contains("blackshark");
    }

    /** No-op in this build (kept for API compatibility). */
    public static void p() {
    }

    /** Called when the UserService bind failed; retries or falls back to direct binder. */
    public static void w(Context context) {
        if (P < 3 && ShizukuState.a()) {
            I.postDelayed(new AdbBindRunnable(context, 1), 700L);
            return;
        }
        if (K == null) {
            N = L10n.c("UserService недоступен, прямой режим не поднялся");
            b();
        } else {
            N = L10n.c("прямой режим (UserService не ответил)")
                    + (m() ? L10n.c(" · Xiaomi: держите Shizuku без ограничения батареи") : "");
        }
        ShizukuState.b();
    }

    public static String x(Throwable th) {
        while (th.getCause() != null && th.getCause() != th) {
            th = th.getCause();
        }
        return th.getClass().getSimpleName() + ": " + th.getMessage();
    }

    /** Unbinds the UserService and clears state. */
    public static synchronized void z() {
        AdbInput input = K;
        K = null;
        L = false;
        P = 0;
        O = L10n.c("отключён пользователем");
        if (input != null) {
            input.o.post(new AdbInputRunnable(input, 0));
            input.n.quitSafely();
        }
        Shizuku.UserServiceArgs args = Q;
        InputServiceConnection connection = R;
        if (args != null && connection != null) {
            try {
                Shizuku.unbindUserService(args, connection, true);
            } catch (Throwable unused) {
            }
        }
        N = L10n.c("отключён");
    }

    /** Builds a multi-pointer MotionEvent containing all active slots plus {@code slot}. */
    public final MotionEvent e(long downTime, long eventTime, int action, PointerSlot slot, boolean releasing) {
        int count = 0;
        PointerSlot[] slots = this.m;
        for (PointerSlot s : slots) {
            if (s.b || s == slot) {
                count++;
            }
        }
        MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[count];
        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[count];
        int slotIndex = 0;
        int out = 0;
        for (int idx = 0; idx < slots.length; idx++) {
            PointerSlot s = slots[idx];
            if (!s.b && s != slot) {
                continue;
            }
            MotionEvent.PointerProperties prop = new MotionEvent.PointerProperties();
            props[out] = prop;
            prop.id = s.a;
            prop.toolType = 1;
            MotionEvent.PointerCoords coord = new MotionEvent.PointerCoords();
            coords[out] = coord;
            coord.x = s.c;
            coord.y = s.d;
            coord.pressure = (releasing && s == slot) ? 0.0f : 1.0f;
            coord.size = 0.02f;
            if (s == slot) {
                slotIndex = out;
            }
            out++;
        }
        int evAction = action;
        if (evAction == 5 || evAction == 6) {
            evAction |= slotIndex << 8;
        }
        return MotionEvent.obtain(downTime, eventTime, evAction, count, props, coords, 0, 0, 1.0f, 1.0f, 0, 0, 4098, 0);
    }

    /** Places the primary pointer at (x, y) clamped to the screen. */
    public final void g(float x, float y) {
        PointerSlot slot = this.i;
        if (slot.b) {
            return;
        }
        q(slot, f(this.e, x), f(this.f, y));
        this.r = slot.c;
        this.s = slot.d;
        this.p = slot.c;
        this.q = slot.d;
        this.t = SystemClock.uptimeMillis();
    }

    /** Earliest down-time among active pointers and {@code slot}. */
    public final long i(PointerSlot slot) {
        long downTime = slot.e;
        for (PointerSlot other : this.m) {
            if (other.b && other != slot && other.e < downTime) {
                downTime = other.e;
            }
        }
        return downTime;
    }

    /** Sends one InputEvent through the UserService or the direct binder. */
    public final boolean j(InputEvent event, int source) {
        IShizukuInput service = this.a;
        if (service != null) {
            try {
                if (!service.inject(event, source)) {
                    o("inject=false (UserService)");
                    return false;
                }
                this.g = 0;
                this.h = false;
                return true;
            } catch (Throwable th) {
                this.a = null;
                o("UserService: " + x(th));
            }
        }
        if (this.b == null) {
            o(L10n.c("нет транспорта"));
            return false;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken("android.hardware.input.IInputManager");
            if (Build.VERSION.SDK_INT >= 33) {
                data.writeTypedObject(event, 0);
            } else {
                data.writeInt(1);
                event.writeToParcel(data, 0);
            }
            data.writeInt(source);
            this.b.transact(this.c, data, reply, 0);
            reply.readException();
            if (reply.readInt() == 0) {
                o("inject=false (direct)");
                return false;
            }
            this.g = 0;
            this.h = false;
            return true;
        } catch (Throwable th2) {
            o("direct: " + x(th2));
            return false;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    /** Sends an ACTION_MOVE event for the active pointers. */
    public final void k() {
        PointerSlot[] slots = this.m;
        for (PointerSlot slot : slots) {
            if (!slot.b) {
                continue;
            }
            long now = SystemClock.uptimeMillis();
            long downTime = now;
            for (PointerSlot other : slots) {
                if (other.b) {
                    downTime = other.e;
                    break;
                }
            }
            MotionEvent event = e(downTime, now, 2, null, false);
            try {
                j(event, 0);
                return;
            } finally {
                event.recycle();
            }
        }
    }

    public final float n(int limit, float value) {
        return f(limit, Jitter.b(Math.min(this.e, this.f) * 0.008f) + value);
    }

    /** Records an injection failure and updates the status lines. */
    public final void o(String error) {
        M = error;
        this.g++;
        if (this.g == 1 || this.g % 100 == 0) {
            if (m()) {
                L10n.c(" | XIAOMI: включите «Отладка по USB (разрешить симуляцию ввода)» в настройках разработчика!");
            }
        }
        if (this.g == 10) {
            if (BotAccessibilityService.d()) {
                this.h = true;
                N = L10n.c("ОШИБКА ИНЪЕКЦИИ: ") + error;
            } else {
                N = L10n.c("ОШИБКА ИНЪЕКЦИИ (без a11y-фолбэка): ") + error;
            }
            ShizukuState.b();
        }
    }

    /** Presses (or moves) a pointer slot to (x, y). */
    public final void q(PointerSlot slot, float x, float y) {
        long now = SystemClock.uptimeMillis();
        slot.c = x;
        slot.d = y;
        slot.e = now;
        slot.b = true;
        int action = 0;
        for (PointerSlot other : this.m) {
            if (other != slot && other.b) {
                action = 5;
                break;
            }
        }
        MotionEvent event = e(i(slot), now, action, slot, false);
        try {
            j(event, 0);
        } finally {
            event.recycle();
        }
    }

    /** Releases a pointer slot. */
    public final void r(PointerSlot slot) {
        if (!slot.b) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        int action = 1;
        for (PointerSlot other : this.m) {
            if (other != slot && other.b) {
                action = 6;
                break;
            }
        }
        MotionEvent event = e(i(slot), now, action, slot, true);
        slot.b = false;
        try {
            j(event, 0);
        } finally {
            event.recycle();
        }
    }

    /** Probes the input service (getInputDeviceIds transaction). */
    public final boolean s() {
        boolean ok = false;
        if (this.b == null) {
            return false;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken("android.hardware.input.IInputManager");
            if (this.b.transact(2, data, reply, 0)) {
                reply.readException();
                if (reply.createIntArray() != null) {
                    ok = true;
                }
            }
        } catch (Throwable th) {
            th.toString();
            M = "probe: " + th.getClass().getSimpleName();
        } finally {
            data.recycle();
            reply.recycle();
        }
        return ok;
    }

    /** Refreshes cached real screen size. */
    public final void t() {
        Context context = J;
        if (context == null) {
            return;
        }
        WindowManager wm = (WindowManager) context.getSystemService("window");
        if (wm == null) {
            return;
        }
        DisplayMetrics metrics = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(metrics);
        this.e = Math.max(1, metrics.widthPixels);
        this.f = Math.max(1, metrics.heightPixels);
    }

    /** Updates cached screen size only when it changed. */
    public final void u() {
        Context context = J;
        if (context == null) {
            return;
        }
        WindowManager wm = (WindowManager) context.getSystemService("window");
        if (wm == null) {
            return;
        }
        DisplayMetrics metrics = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(metrics);
        int width = metrics.widthPixels;
        if (width == this.e && metrics.heightPixels == this.f) {
            return;
        }
        this.e = Math.max(1, width);
        this.f = Math.max(1, metrics.heightPixels);
    }

    /** Releases all pointers and clears the tap queue. */
    public final void v() {
        r(this.l);
        r(this.k);
        r(this.j);
        r(this.i);
        this.w = false;
        this.E.clear();
        this.G = false;
        this.o.removeCallbacks(this.H);
    }

    /** Updates the joystick target (primary pointer) if it moved noticeably. */
    public final void y(float x, float y) {
        float nx = f(this.e, x);
        float ny = f(this.f, y);
        if (Math.abs(nx - this.p) < 0.5f && Math.abs(ny - this.q) < 0.5f) {
            return;
        }
        PointerSlot slot = this.i;
        this.r = slot.c;
        this.s = slot.d;
        this.p = nx;
        this.q = ny;
        this.t = SystemClock.uptimeMillis();
    }
}
