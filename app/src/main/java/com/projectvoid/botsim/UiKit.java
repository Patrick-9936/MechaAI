package com.projectvoid.botsim;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;

/**
 * UI toolkit: palette, rounded backgrounds, brawler icon lookup/cache and view factories.
 * (was UiKit)
 */
public abstract class UiKit {
    public static Typeface n;
    /** Background (dark navy). */
    public static final int a = Color.rgb(7, 18, 32);
    /** Card background. */
    public static final int b = Color.rgb(18, 43, 68);
    /** Inset/field background. */
    public static final int c = Color.rgb(29, 59, 89);
    /** Accent blue. */
    public static final int d = Color.rgb(57, 185, 255);
    /** Button blue. */
    public static final int e = Color.rgb(22, 105, 191);
    /** Secondary blue. */
    public static final int f = Color.rgb(61, 207, 255);
    /** Green (ok). */
    public static final int g = Color.rgb(76, 219, 149);
    /** Yellow (warning). */
    public static final int h = Color.rgb(255, 189, 70);
    /** Red (error / remove). */
    public static final int i = Color.rgb(255, 86, 119);
    /** Primary text. */
    public static final int j = Color.rgb(247, 250, 255);
    /** Secondary text. */
    public static final int k = Color.rgb(149, 170, 199);
    /** Border. */
    public static final int l = Color.rgb(51, 81, 119);
    /** Bitmap cache keyed by asset path. */
    public static final HashMap m = new HashMap();
    /** Asset directory listing cache. */
    public static final HashMap o = new HashMap();
    /** Resolved brawler icon path cache. */
    public static final HashMap p = new HashMap();

    public static GradientDrawable a(int color, float radiusDp, Context context) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(d(context, radiusDp));
        return drawable;
    }

    public static GradientDrawable b(int color, int strokeColor, float radiusDp, int strokeDp, Context context) {
        GradientDrawable drawable = a(color, radiusDp, context);
        drawable.setStroke(d(context, strokeDp), strokeColor);
        return drawable;
    }

    /**
     * Resolves the asset path for a brawler icon ("ui/icons_brawlers/..."), or null when
     * no matching icon asset exists. Results (including misses) are cached.
     */
    public static String c(Context context, BrawlerMeta meta) {
        String key = meta.a + "|icon";
        synchronized (p) {
            if (p.containsKey(key)) {
                return (String) p.get(key);
            }
            String[] files;
            synchronized (o) {
                files = (String[]) o.get("ui/icons_brawlers");
            }
            if (files == null) {
                try {
                    String[] list = context.getAssets().list("ui/icons_brawlers");
                    if (list == null) {
                        list = new String[0];
                    }
                    String[] normalized = new String[list.length];
                    for (int i = 0; i < list.length; i++) {
                        normalized[i] = list[i].toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
                    }
                    // pairs: [originalName, normalizedName, ...]
                    String[] pairs = new String[list.length * 2];
                    for (int i = 0; i < list.length; i++) {
                        int j = i * 2;
                        pairs[j] = list[i];
                        pairs[j + 1] = normalized[i];
                    }
                    synchronized (o) {
                        o.put("ui/icons_brawlers", pairs);
                    }
                    files = pairs;
                } catch (Exception unused) {
                    return null;
                }
            }
            String norm = meta.a.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
            String[] candidates;
            if ("bo".equals(norm)) {
                candidates = new String[]{"epicbo"};
            } else if ("larrylawrie".equals(norm)) {
                candidates = new String[]{"larrylawrie", "larrylawrie"};
            } else if ("starrnova".equals(norm)) {
                candidates = new String[]{"starrnova", "starrnova"};
            } else if ("glowbert".equals(norm) || "glowy".equals(norm)) {
                candidates = new String[]{"glowbert", "glowy"};
            } else if ("wendy".equals(norm)) {
                candidates = new String[]{"wendy", "wendy"};
            } else if ("nori".equals(norm)) {
                candidates = new String[]{"nori", "nori"};
            } else if ("rt".equals(norm)) {
                candidates = new String[]{"brawlrt", "rtskindefault", "r_t", "rt"};
            } else if ("8bit".equals(norm)) {
                candidates = new String[]{"8bit"};
            } else if ("elprimo".equals(norm)) {
                candidates = new String[]{"elprimo"};
            } else if ("mrp".equals(norm)) {
                candidates = new String[]{"mrp"};
            } else if ("colette".equals(norm)) {
                candidates = new String[]{"colette", "collete"};
            } else {
                candidates = "najia".equals(norm) ? new String[]{"najia", "надя"} : new String[]{norm};
            }
            String found = null;
            for (String candidate : candidates) {
                for (int i = 0; i + 1 < files.length; i += 2) {
                    if (files[i + 1].contains(candidate)) {
                        found = "ui/icons_brawlers/" + files[i];
                        break;
                    }
                }
                if (found != null) {
                    break;
                }
            }
            synchronized (p) {
                p.put(key, found);
            }
            return found;
        }
    }

    public static int d(Context context, float dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    public static Typeface e(Context context) {
        if (n == null) {
            try {
                n = Typeface.createFromAsset(context.getAssets(), "ui/font/Nougat-ExtraBlack.ttf");
            } catch (RuntimeException unused) {
                n = Typeface.DEFAULT_BOLD;
            }
        }
        return n;
    }

    /** Creates an ImageView with the cached asset bitmap, downsampling large icons. */
    public static ImageView f(Context context, String path, ImageView.ScaleType scaleType) {
        Bitmap bitmap;
        ImageView imageView = new ImageView(context);
        imageView.setScaleType(scaleType);
        synchronized (m) {
            if (m.containsKey(path)) {
                bitmap = (Bitmap) m.get(path);
            } else {
                try {
                    InputStream boundsStream = context.getAssets().open(path);
                    try {
                        BitmapFactory.Options bounds = new BitmapFactory.Options();
                        bounds.inJustDecodeBounds = true;
                        BitmapFactory.decodeStream(boundsStream, null, bounds);
                        int sample = 1;
                        int maxSide = Math.max(bounds.outWidth, bounds.outHeight);
                        while (maxSide / (sample * 2) >= 256) {
                            sample *= 2;
                        }
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        options.inSampleSize = sample;
                        InputStream stream = context.getAssets().open(path);
                        Bitmap decoded;
                        try {
                            decoded = BitmapFactory.decodeStream(stream, null, options);
                        } finally {
                            stream.close();
                        }
                        m.put(path, decoded);
                        bitmap = decoded;
                    } finally {
                        boundsStream.close();
                    }
                } catch (Exception unused) {
                    try {
                        InputStream raw = context.getAssets().open(path);
                        Bitmap decoded;
                        try {
                            decoded = BitmapFactory.decodeStream(raw);
                            m.put(path, decoded);
                        } finally {
                            raw.close();
                        }
                        bitmap = decoded;
                    } catch (Exception unused2) {
                        bitmap = null;
                    }
                }
            }
        }
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
        }
        return imageView;
    }

    public static LinearLayout.LayoutParams g(int width, int height, int... margins) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        if (margins.length == 1) {
            int m = margins[0];
            params.setMargins(m, m, m, m);
        }
        if (margins.length == 4) {
            params.setMargins(margins[0], margins[1], margins[2], margins[3]);
        }
        return params;
    }

    public static Button h(MainActivity mainActivity, String text) {
        Button button = new Button(mainActivity);
        j(button, text, c, l, mainActivity);
        return button;
    }

    public static GradientDrawable i(int color, int strokeColor, float radiusDp, Context context) {
        GradientDrawable drawable = a(color, radiusDp, context);
        drawable.setStroke(d(context, 1.0f), strokeColor);
        return drawable;
    }

    public static void j(Button button, String text, int color, int strokeColor, MainActivity mainActivity) {
        button.setText(text);
        button.setTextColor(j);
        button.setTextSize(11.0f);
        button.setTypeface(e(mainActivity));
        button.setGravity(17);
        button.setAllCaps(false);
        button.setBackground(b(color, strokeColor, 13.0f, 1, mainActivity));
        button.setPadding(d(mainActivity, 10.0f), 0, d(mainActivity, 10.0f), 0);
    }

    public static TextView k(Context context, String str, float sizeSp, int color, int gravity, boolean bold) {
        TextView textView = l(context, str, sizeSp, color, bold);
        textView.setGravity(gravity);
        return textView;
    }

    public static TextView l(Context context, String str, float sizeSp, int color, boolean bold) {
        TextView textView = new TextView(context);
        textView.setText(L10n.c(str));
        textView.setTextSize(sizeSp);
        textView.setTextColor(color);
        textView.setGravity(16);
        textView.setTypeface(bold ? e(context) : Typeface.DEFAULT);
        textView.setShadowLayer(d(context, 1.5f), 0.0f, d(context, 1.5f), -872415232);
        return textView;
    }
}
