package com.projectvoid.botsim;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.media.Image;
import android.os.Handler;
import android.os.Looper;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.Executor;

/**
 * MLKit on-device text recognition wrapper plus the fuzzy string utilities used for
 * menu/button matching (OCR digit confusion, normalisation, Levenshtein distance).
 *
 * Public member names are referenced by synthetic callers outside this cluster
 * (OcrReloadWatcher, LobbyController, AutoGrindController): keep a/b/c/d/e/f/close as-is.
 */
public final class TextOcr implements AutoCloseable {
    public final TextRecognizer a = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    /** Main-thread executor so OCR callbacks run on the UI thread (like the original Task default). */
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Executor mainExecutor = new Executor() {
        @Override
        public void execute(Runnable command) {
            mainHandler.post(command);
        }
    };

    /** Levenshtein edit distance. */
    public static int a(String str, String str2) {
        if (str.equals(str2)) {
            return 0;
        }
        int length = str.length();
        int length2 = str2.length();
        if (length == 0) {
            return length2;
        }
        if (length2 == 0) {
            return length;
        }
        int i = length2 + 1;
        int[] prev = new int[i];
        int[] cur = new int[i];
        for (int i2 = 0; i2 <= length2; i2++) {
            prev[i2] = i2;
        }
        for (int i3 = 1; i3 <= length; i3++) {
            cur[0] = i3;
            char c = str.charAt(i3 - 1);
            for (int i4 = 1; i4 <= length2; i4++) {
                int i5 = i4 - 1;
                cur[i4] = Math.min(Math.min(cur[i5] + 1, prev[i4] + 1), prev[i5] + (c == str2.charAt(i5) ? 0 : 1));
            }
            int[] tmp = prev;
            prev = cur;
            cur = tmp;
        }
        return prev[length2];
    }

    /** Maps OCR digit confusions back to letters (0→O, 1→I, 2→Z, 4→A, 5→S, 6→G, 7→T, 8→B). */
    public static String b(String str) {
        if (str == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(str.length());
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            switch (c) {
                case '0':
                    c = 'O';
                    break;
                case '1':
                    c = 'I';
                    break;
                case '2':
                    c = 'Z';
                    break;
                case '4':
                    c = 'A';
                    break;
                case '5':
                    c = 'S';
                    break;
                case '6':
                    c = 'G';
                    break;
                case '7':
                    c = 'T';
                    break;
                case '8':
                    c = 'B';
                    break;
                default:
                    break;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    /** Normalises text for matching: uppercase, strip spaces and punctuation. */
    public static String c(String str) {
        return str == null ? "" : str.toUpperCase(Locale.ROOT).replaceAll("[\\s\\-.&'_/|:!?()\\[\\]]", "");
    }

    /** Similarity in [0,1] = 1 - distance / maxLen. */
    public static float e(String str, String str2) {
        int iMax;
        if (str.equals(str2) || (iMax = Math.max(str.length(), str2.length())) == 0) {
            return 1.0f;
        }
        return 1.0f - (a(str, str2) / iMax);
    }

    /** Converts plane 0 of a MediaProjection RGBA Image into an ARGB_8888 Bitmap (handles row padding). */
    public static Bitmap f(Image image) {
        Image.Plane[] planes = image.getPlanes();
        if (planes.length < 1) {
            return null;
        }
        ByteBuffer buffer = planes[0].getBuffer();
        int width = image.getWidth();
        int height = image.getHeight();
        int pixelStride = planes[0].getPixelStride();
        int rowStride = planes[0].getRowStride() - (pixelStride * width);
        Bitmap padded = Bitmap.createBitmap((rowStride / pixelStride) + width, height, Bitmap.Config.ARGB_8888);
        padded.copyPixelsFromBuffer(buffer.duplicate());
        if (rowStride <= 0) {
            return padded;
        }
        Bitmap cropped = Bitmap.createBitmap(padded, 0, 0, width, height);
        padded.recycle();
        return cropped;
    }

    @Override
    public final void close() {
        try {
            this.a.close();
        } catch (Exception unused) {
        }
    }

    /**
     * Asynchronous recognition; reports a list of OcrToken (text + box + confidence) to the
     * callback on the main thread. Lines and their elements are emitted, skipping lines with
     * null box / null / blank text and elements with null box; on failure an empty list is
     * delivered.
     */
    public final void d(Image image, final BrawlerRequestCallback callback) {
        try {
            Bitmap bitmap = f(image);
            if (bitmap == null) {
                callback.a(new ArrayList());
                return;
            }
            Task task = this.a.process(InputImage.fromBitmap(bitmap, 0));
            task.addOnSuccessListener(mainExecutor, new OnSuccessListener() {
                @Override
                public void c(Object obj) {
                    Text text = (Text) obj;
                    ArrayList<OcrToken> tokens = new ArrayList<>();
                    for (Text.TextBlock block : text.getTextBlocks()) {
                        for (Text.Line line : block.getLines()) {
                            Rect lineBox = line.getBoundingBox();
                            String lineText = line.getText();
                            if (lineBox != null && lineText != null && !lineText.trim().isEmpty()) {
                                tokens.add(new OcrToken(lineText, lineBox, line.getConfidence()));
                            }
                            for (Text.Element element : line.getElements()) {
                                Rect elementBox = element.getBoundingBox();
                                if (elementBox != null) {
                                    tokens.add(new OcrToken(element.getText(), elementBox, element.getConfidence()));
                                }
                            }
                        }
                    }
                    callback.a(tokens);
                }
            });
            task.addOnFailureListener(mainExecutor, new OnFailureListener() {
                @Override
                public void onFailure(Exception exc) {
                    callback.a(new ArrayList());
                }
            });
        } catch (Exception e) {
            callback.a(new ArrayList());
        }
    }
}
