package com.projectvoid.botsim;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.WindowManager;

/**
 * Foreground service owning the MediaProjection screen capture. Creates a VirtualDisplay
 * backed by an ImageReader and forwards every frame to the engine ({@link BotEngine}).
 */
public final class CaptureService extends Service {
    public static final int n = 0;
    public MediaProjection a;
    public VirtualDisplay b;
    public ImageReader c;
    public HandlerThread d;
    public Handler e;
    public BotEngine f;
    public DisplayManager g;
    public final CaptureGuard guard = new CaptureGuard(this);
    public CaptureDisplayListener h;
    public int i;
    public int j;
    public int k;
    public long l;
    public boolean m;

    /** (Re)creates the virtual display / ImageReader for the current screen geometry. */
    public final void a() {
        if (this.a == null || this.m) {
            return;
        }
        WindowManager windowManager = (WindowManager) getSystemService("window");
        DisplayMetrics displayMetrics = new DisplayMetrics();
        windowManager.getDefaultDisplay().getRealMetrics(displayMetrics);
        int width = displayMetrics.widthPixels;
        int height = displayMetrics.heightPixels;
        int densityDpi = displayMetrics.densityDpi;
        if (this.c != null && this.b != null && this.i == width && this.j == height && this.k == densityDpi) {
            return;
        }
        this.i = width;
        this.j = height;
        this.k = densityDpi;
        BotState.d = false;
        BotState.d(width >= height ? "ОЖИДАНИЕ КАДРА LANDSCAPE" : "ОЖИДАНИЕ ПОВОРОТА В ИГРУ");
        ImageReader oldReader = this.c;
        final ImageReader reader = ImageReader.newInstance(width, height, 1, 2);
        reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
            @Override // android.media.ImageReader.OnImageAvailableListener
            public final void onImageAvailable(ImageReader imageReader) {
                Image image = imageReader.acquireLatestImage();
                if (image == null) {
                    return;
                }
                try {
                    if (CaptureService.this.guard.a(image)) {
                        CaptureService.this.f.a(image);
                    }
                    image.close();
                    long now = System.currentTimeMillis();
                    if (now - CaptureService.this.l > 400) {
                        CaptureService.this.l = now;
                        BotState.b(CaptureService.this);
                    }
                } catch (Throwable th) {
                    image.close();
                    throw th;
                }
            }
        }, this.e);
        this.c = reader;
        VirtualDisplay virtualDisplay = this.b;
        if (virtualDisplay == null) {
            this.b = this.a.createVirtualDisplay("BotSimCapture", width, height, densityDpi, 1, reader.getSurface(), null, this.e);
        } else {
            virtualDisplay.resize(width, height, densityDpi);
            this.b.setSurface(reader.getSurface());
        }
        if (oldReader != null) {
            oldReader.close();
        }
        BotState.b(this);
    }

    /** Stops capture and releases all resources (idempotent). */
    public final void b() {
        if (this.m) {
            return;
        }
        this.m = true;
        this.guard.f();
        BotState.a = false;
        BotState.b = false;
        BotState.c = "ОЖИДАНИЕ";
        BotAccessibilityService.m();
        if (this.g != null && this.h != null) {
            this.g.unregisterDisplayListener(this.h);
        }
        ImageReader reader = this.c;
        if (reader != null) {
            reader.close();
            this.c = null;
        }
        VirtualDisplay display = this.b;
        if (display != null) {
            display.release();
            this.b = null;
        }
        this.k = 0;
        this.j = 0;
        this.i = 0;
        MediaProjection projection = this.a;
        this.a = null;
        if (projection != null) {
            projection.stop();
        }
        BotState.b(this);
        stopForeground(1);
        this.m = false;
    }

    @Override // android.app.Service
    public final IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public final void onCreate() {
        super.onCreate();
        L10n.a(this);
        ((NotificationManager) getSystemService(NotificationManager.class))
                .createNotificationChannel(new NotificationChannel("capture", "Mecha AI · tg @mechabrawl_ai", 2));
        HandlerThread handlerThread = new HandlerThread("botsim-capture");
        this.d = handlerThread;
        handlerThread.start();
        this.e = new Handler(this.d.getLooper());
        this.f = new BotEngine(this);
        this.g = (DisplayManager) getSystemService(DisplayManager.class);
        this.h = new CaptureDisplayListener(this);
    }

    @Override // android.app.Service
    public final void onDestroy() {
        b();
        BotEngine engine = this.f;
        if (engine != null) {
            engine.close();
            this.f = null;
        }
        HandlerThread handlerThread = this.d;
        if (handlerThread != null) {
            handlerThread.quitSafely();
        }
        super.onDestroy();
    }

    @Override // android.app.Service
    public final int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            return 2;
        }
        if ("capture.stop".equals(intent.getAction())) {
            b();
            stopSelf();
            return 2;
        }
        if ("capture.start".equals(intent.getAction())) {
            int pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
            startForeground(1201, new Notification.Builder(this, "capture")
                    .setSmallIcon(android.R.drawable.presence_video_online)
                    .setContentTitle("Mecha AI: экран подключён · tg @mechabrawl_ai")
                    .setContentText("real creator tg @mechabrawl_ai · кадры обрабатываются на устройстве")
                    .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), pendingFlags))
                    .setOngoing(true)
                    .build());
            int resultCode = intent.getIntExtra("resultCode", 0);
            Intent data = (Intent) intent.getParcelableExtra("data");
            if (resultCode == -1 && data != null && this.a == null) {
                MediaProjection mediaProjection = ((MediaProjectionManager) getSystemService(MediaProjectionManager.class))
                        .getMediaProjection(resultCode, data);
                this.a = mediaProjection;
                OverlayCaptureGuard.e();
                mediaProjection.registerCallback(new ProjectionStopCallback(this), this.e);
                this.g.registerDisplayListener(this.h, this.e);
                a();
                BotState.a = true;
                BotState.c = "ПОТОК ПОДКЛЮЧЁН";
                BotState.b(this);
            }
        }
        return 2;
    }
}
