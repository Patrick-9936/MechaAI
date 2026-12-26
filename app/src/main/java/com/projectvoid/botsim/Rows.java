package com.projectvoid.botsim;

import android.R;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** List adapter and asset-icon loader for UI rows (was Rows; Rows/Rows/Rows folded in). */
public final class Rows extends BaseAdapter {
    private static final LruCache<String, Bitmap> BITMAP_CACHE = new BitmapCache(6291456);
    private static final ExecutorService ICON_EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private List items;
    private final LruCache<Integer, LinearLayout> rowCache = new LruCache<>(18);

    private static final class BitmapCache extends LruCache<String, Bitmap> {
        BitmapCache(int maxSize) {
            super(maxSize);
        }

        @Override // android.util.LruCache
        protected int sizeOf(String key, Bitmap bitmap) {
            return bitmap.getAllocationByteCount();
        }
    }

    private static void applyBitmap(WeakReference<ImageView> ref, Bitmap bitmap) {
        ImageView imageView = ref.get();
        if (imageView != null) {
            imageView.setImageBitmap(bitmap);
        }
    }

    private static void loadIcon(final WeakReference<ImageView> ref, String str, Context context) {
        if (ref.get() == null) {
            return;
        }
        Bitmap bitmap = BITMAP_CACHE.get(str);
        if (bitmap == null) {
            try {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inJustDecodeBounds = true;
                try (InputStream in = context.getAssets().open(str)) {
                    BitmapFactory.decodeStream(in, null, options);
                }
                options.inJustDecodeBounds = false;
                options.inSampleSize = 1;
                while (true) {
                    int maxSide = Math.max(options.outWidth, options.outHeight);
                    int sample = options.inSampleSize;
                    if (maxSide / sample <= 320) {
                        break;
                    }
                    options.inSampleSize = sample * 2;
                }
                try (InputStream in = context.getAssets().open(str)) {
                    bitmap = BitmapFactory.decodeStream(in, null, options);
                }
                if (bitmap == null) {
                    return;
                }
                bitmap.prepareToDraw();
                BITMAP_CACHE.put(str, bitmap);
            } catch (IOException unused) {
                return;
            }
        }
        final Bitmap loaded = bitmap;
        MAIN_HANDLER.post(new Runnable() {
            @Override
            public void run() {
                Rows.applyBitmap(ref, loaded);
            }
        });
    }

    public static void display(LinearLayout linearLayout, List list) {
        if (linearLayout.getChildCount() == 1 && (linearLayout.getChildAt(0) instanceof ListView)) {
            ListView listView = (ListView) linearLayout.getChildAt(0);
            Rows rows = (Rows) listView.getAdapter();
            boolean equals = rows.items.equals(list);
            rows.items = list;
            rows.rowCache.evictAll();
            rows.notifyDataSetChanged();
            if (equals) {
                return;
            }
            listView.setSelection(0);
            return;
        }
        linearLayout.removeAllViews();
        ListView listView2 = new ListView(linearLayout.getContext());
        Rows rows2 = new Rows();
        rows2.items = list;
        listView2.setDivider(null);
        listView2.setDividerHeight(0);
        listView2.setItemsCanFocus(true);
        listView2.setScrollingCacheEnabled(false);
        listView2.setOverScrollMode(2);
        listView2.setSelector(R.color.transparent);
        listView2.setAdapter((ListAdapter) rows2);
        linearLayout.addView(listView2, new LinearLayout.LayoutParams(-1, -1));
    }

    public static ImageView icon(Context context, final String str, ImageView.ScaleType scaleType) {
        ImageView imageView = new ImageView(context);
        imageView.setScaleType(scaleType);
        Bitmap bitmap = BITMAP_CACHE.get(str);
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
            return imageView;
        }
        final WeakReference<ImageView> weakReference = new WeakReference<>(imageView);
        final Context applicationContext = context.getApplicationContext();
        ICON_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                Rows.loadIcon(weakReference, str, applicationContext);
            }
        });
        return imageView;
    }

    public static void search(Runnable runnable) {
        MAIN_HANDLER.removeCallbacks(runnable);
        MAIN_HANDLER.postDelayed(runnable, 95L);
    }

    @Override // android.widget.BaseAdapter, android.widget.ListAdapter
    public boolean areAllItemsEnabled() {
        return false;
    }

    @Override // android.widget.Adapter
    public int getCount() {
        return this.items.size();
    }

    @Override // android.widget.Adapter
    public Object getItem(int i) {
        return this.items.get(i);
    }

    @Override // android.widget.Adapter
    public long getItemId(int i) {
        return i;
    }

    @Override // android.widget.Adapter
    public View getView(int i, View view, ViewGroup viewGroup) {
        LinearLayout linearLayout = this.rowCache.get(Integer.valueOf(i));
        if (linearLayout != null && linearLayout.getParent() == null) {
            return linearLayout;
        }
        LinearLayout linearLayout2 = new LinearLayout(viewGroup.getContext());
        linearLayout2.setOrientation(1);
        linearLayout2.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
        BrawlerPickerController.bind(viewGroup.getContext(), linearLayout2, getItem(i), i == 0 ? null : getItem(i - 1));
        this.rowCache.put(Integer.valueOf(i), linearLayout2);
        return linearLayout2;
    }

    @Override // android.widget.BaseAdapter, android.widget.ListAdapter
    public boolean isEnabled(int i) {
        return false;
    }
}
