package com.projectvoid.botsim;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;

/**
 * Full-screen calibration view shown by {@link CalibrationActivity}: draws a 10x10 grid,
 * the 7 control zone handles (draggable), SAVE / RESET buttons.
 * (was CalibrationOverlayView)
 */
public final class CalibrationOverlayView extends View {
    public final Paint a;
    public final ControlZones b;
    public final int[] c;
    public int d;
    public final CalibrationActivity e;

    public CalibrationOverlayView(CalibrationActivity activity) {
        super(activity);
        this.e = activity;
        this.a = new Paint(1);
        this.b = ControlZones.a(activity);
        this.c = new int[]{UiKit.d, UiKit.i, UiKit.h, UiKit.f, UiKit.g, -6066945, -28849};
        this.d = -1;
        setBackgroundColor(UiKit.a);
    }

    /** Draws one rounded button with centred label. */
    public final void a(Canvas canvas, float x, String label, int color) {
        CalibrationActivity activity = this.e;
        float top = UiKit.d(activity, 18.0f);
        float right = Math.min(getWidth() - UiKit.d(activity, 18.0f), UiKit.d(activity, 114.0f) + x);
        Paint paint = this.a;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        float radius = UiKit.d(activity, 12.0f);
        canvas.drawRoundRect(x, top, right, top + UiKit.d(activity, 44.0f), radius, radius, paint);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(UiKit.j);
        paint.setTextSize(UiKit.d(activity, 11.0f));
        paint.setFakeBoldText(true);
        canvas.drawText(label, (x + right) / 2.0f, top + UiKit.d(activity, 27.0f), paint);
        paint.setFakeBoldText(false);
    }

    /** Moves the active handle to (x, y), clamped to the screen. */
    public final void b(float x, float y) {
        float nx = Math.max(0.03f, Math.min(0.97f, x / getWidth()));
        float ny = Math.max(0.08f, Math.min(0.97f, y / getHeight()));
        int zone = this.d;
        if (zone >= 0) {
            ControlZones zones = this.b;
            switch (zone) {
                case 0:
                    zones.a = nx;
                    zones.b = ny;
                    break;
                case 1:
                    zones.c = nx;
                    zones.d = ny;
                    break;
                case 2:
                    zones.e = nx;
                    zones.f = ny;
                    break;
                case 3:
                    zones.g = nx;
                    zones.h = ny;
                    break;
                case 4:
                    zones.i = nx;
                    zones.j = ny;
                    break;
                case 5:
                    zones.k = nx;
                    zones.l = ny;
                    break;
                case 6:
                    zones.m = nx;
                    zones.n = ny;
                    break;
                default:
                    throw new IllegalArgumentException("Unknown control zone: " + zone);
            }
        }
        invalidate();
    }

    @Override // android.view.View
    public final void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        Paint paint = this.a;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.0f);
        paint.setColor(858669411);
        CalibrationActivity activity = this.e;
        for (int i = 1; i < 10; i++) {
            float x = (getWidth() * i) / 10.0f;
            float y = (getHeight() * i) / 10.0f;
            float top = UiKit.d(activity, 76.0f);
            canvas.drawLine(x, top, x, getHeight(), paint);
            canvas.drawLine(0.0f, y, getWidth(), y, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setColor(UiKit.j);
        paint.setTextSize(UiKit.d(activity, 22.0f));
        paint.setFakeBoldText(true);
        canvas.drawText(L10n.c("Калибровка управления"), UiKit.d(activity, 24.0f), UiKit.d(activity, 36.0f), paint);
        paint.setFakeBoldText(false);
        paint.setColor(UiKit.k);
        paint.setTextSize(UiKit.d(activity, 12.0f));
        canvas.drawText(L10n.c("7 зон · перетащите центры поверх кнопок в игре"), UiKit.d(activity, 24.0f), UiKit.d(activity, 60.0f), paint);
        paint.setColor(UiKit.f);
        paint.setTextSize(UiKit.d(activity, 10.0f));
        canvas.drawText("real creator tg @mechabrawl_ai", UiKit.d(activity, 24.0f), UiKit.d(activity, 76.0f), paint);
        for (int zone = 0; zone < 7; zone++) {
            ControlZones zones = this.b;
            float cx = zones.b(zone) * getWidth();
            float cy = zones.c(zone) * getHeight();
            int color = this.c[zone];
            float radius = Math.min(UiKit.d(activity, 42.0f), Math.min(getWidth(), getHeight()) * 0.065f);
            if (this.d == zone) {
                radius *= 1.16f;
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor((16777215 & color) | (this.d == zone ? 1715749956 : 857874978));
            canvas.drawCircle(cx, cy, radius, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(UiKit.d(activity, this.d == zone ? 3.0f : 2.0f));
            paint.setColor(color);
            canvas.drawCircle(cx, cy, radius, paint);
            canvas.drawCircle(cx, cy, UiKit.d(activity, 6.0f), paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(UiKit.d(activity, zone == 4 ? 9.0f : 10.0f));
            paint.setFakeBoldText(true);
            canvas.drawText(ControlZones.o[zone], cx, (cy - radius) - UiKit.d(activity, 9.0f), paint);
            paint.setFakeBoldText(false);
        }
        a(canvas, getWidth() - UiKit.d(activity, 258.0f), L10n.c("СБРОС"), UiKit.c);
        a(canvas, getWidth() - UiKit.d(activity, 132.0f), L10n.c("СОХРАНИТЬ"), UiKit.e);
    }

    @Override // android.view.View
    public final boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() != 0) {
            if (event.getAction() == 2) {
                b(event.getX(), event.getY());
                return true;
            }
            if (event.getAction() != 1 && event.getAction() != 3) {
                return true;
            }
            this.d = -1;
            invalidate();
            return true;
        }
        float y = event.getY();
        CalibrationActivity activity = this.e;
        float headerHeight = UiKit.d(activity, 75.0f);
        ControlZones zones = this.b;
        if (y < headerHeight && event.getX() >= getWidth() - UiKit.d(activity, 132.0f)) {
            activity.getSharedPreferences("control_profile", 0).edit()
                    .putFloat("moveX", zones.a).putFloat("moveY", zones.b)
                    .putFloat("attackX", zones.c).putFloat("attackY", zones.d)
                    .putFloat("superX", zones.e).putFloat("superY", zones.f)
                    .putFloat("gadgetX", zones.g).putFloat("gadgetY", zones.h)
                    .putFloat("hyperX", zones.i).putFloat("hyperY", zones.j)
                    .putFloat("emoteX", zones.k).putFloat("emoteY", zones.l)
                    .putFloat("sprayX", zones.m).putFloat("sprayY", zones.n)
                    .apply();
            Toast.makeText(activity, L10n.c("Профиль сохранён · tg @mechabrawl_ai"), 0).show();
            activity.finish();
            return true;
        }
        if (event.getY() >= UiKit.d(activity, 75.0f)
                || event.getX() < getWidth() - UiKit.d(activity, 258.0f)
                || event.getX() >= getWidth() - UiKit.d(activity, 132.0f)) {
            float x = event.getX();
            float y2 = event.getY();
            float best = Float.MAX_VALUE;
            int bestZone = 0;
            for (int i = 0; i < 7; i++) {
                float dx = x - (zones.b(i) * getWidth());
                float dy = y2 - (zones.c(i) * getHeight());
                float dist = (dy * dy) + (dx * dx);
                if (dist < best) {
                    bestZone = i;
                    best = dist;
                }
            }
            this.d = bestZone;
            b(event.getX(), event.getY());
            return true;
        }
        zones.a = 0.16f;
        zones.b = 0.76f;
        zones.c = 0.84f;
        zones.d = 0.73f;
        zones.e = 0.91f;
        zones.f = 0.57f;
        zones.g = 0.74f;
        zones.h = 0.52f;
        zones.i = 0.82f;
        zones.j = 0.47f;
        zones.k = 0.94f;
        zones.l = 0.3f;
        zones.m = 0.88f;
        zones.n = 0.3f;
        invalidate();
        Toast.makeText(activity, L10n.c("Зоны сброшены · real creator tg @mechabrawl_ai"), 0).show();
        return true;
    }
}
