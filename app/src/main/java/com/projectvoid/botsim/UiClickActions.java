package com.projectvoid.botsim;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Iterator;

/**
 * Row click actions:
 * - brawler icon in the overlay queue: toggle the brawler in the queue (adds/removes row);
 * - brawler row in the main picker: toggle selection in {@link MainActivity#e};
 * - input mode row: save input mode and connect/disconnect ADB.
 * (was UiClickActions)
 */
public final class UiClickActions implements View.OnClickListener {
    public static final int MODE_QUEUE_TOGGLE = 3;
    public static final int MODE_PICK_BRAWLER = 2;
    public static final int MODE_INPUT_MODE = 1;

    public final int a;
    public final Object b;
    public final Object c;

    /** Overlay queue brawler toggle (needs the overlay service, not MainActivity). */
    public static UiClickActions forOverlayQueue(OverlayService overlayService, BrawlerMeta meta) {
        return new UiClickActions(MODE_QUEUE_TOGGLE, overlayService, meta);
    }

    /** MainActivity brawler picker row. */
    public UiClickActions(MainActivity mainActivity, BrawlerMeta meta) {
        this(MODE_PICK_BRAWLER, mainActivity, meta);
    }

    /** MainActivity input mode row ("shizuku" / "accessibility"). */
    public UiClickActions(MainActivity mainActivity, String inputMode) {
        this(MODE_INPUT_MODE, mainActivity, inputMode);
    }

    private UiClickActions(int mode, Object context, Object payload) {
        this.a = mode;
        this.b = context;
        this.c = payload;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        switch (this.a) {
            case MODE_INPUT_MODE: {
                MainActivity activity = (MainActivity) this.b;
                String mode = (String) this.c;
                Profile profile = ProfileStore.a(activity);
                profile.n = mode;
                ProfileStore.b(activity, profile);
                BotState.l = true;
                if ("shizuku".equals(mode)) {
                    if (ShizukuState.a()) {
                        AdbInput.a(activity);
                        Toast.makeText(activity, L10n.c(AdbInput.l()
                                ? "Режим ADB (Shizuku) активен"
                                : "Подключаю ADB-ввод… (статус обновится ниже)"), 1).show();
                    } else {
                        Toast.makeText(activity,
                                L10n.c("Нужен запущенный Shizuku и разрешение — нажмите «ПОДКЛЮЧИТЬ SHIZUKU»"), 1).show();
                    }
                } else {
                    AdbInput.z();
                }
                activity.m(4);
                break;
            }
            case MODE_PICK_BRAWLER: {
                MainActivity activity = (MainActivity) this.b;
                BrawlerMeta meta = (BrawlerMeta) this.c;
                ArrayList picks = activity.e;
                BrawlerPick found = null;
                Iterator it = picks.iterator();
                while (it.hasNext()) {
                    BrawlerPick pick = (BrawlerPick) it.next();
                    if (pick.a.equals(meta.b)) {
                        found = pick;
                        break;
                    }
                }
                if (found != null) {
                    picks.remove(found);
                } else {
                    picks.add(new BrawlerPick(meta.b));
                }
                if (activity.b != null) {
                    activity.b.run();
                }
                break;
            }
            case MODE_QUEUE_TOGGLE: {
                OverlayService service = (OverlayService) this.b;
                BrawlerMeta meta = (BrawlerMeta) this.c;
                if (service.n == null) {
                    return;
                }
                int childCount = service.n.getChildCount();
                for (int i = 0; i < childCount; i++) {
                    View child = service.n.getChildAt(i);
                    String tag = (String) child.getTag();
                    if (meta.c.equalsIgnoreCase(tag)) {
                        service.n.removeViewAt(i);
                        service.G.remove(meta.a);
                        service.j();
                        service.l();
                        service.g(UiKit.h, L10n.c("УБРАН: ") + meta.c);
                        return;
                    }
                }
                service.n.addView(service.d(meta.c, -1, -1));
                service.G.add(meta.a);
                service.j();
                service.l();
                service.g(UiKit.g, L10n.c("В ОЧЕРЕДЬ: ") + meta.c);
                break;
            }
            default:
                break;
        }
    }
}
