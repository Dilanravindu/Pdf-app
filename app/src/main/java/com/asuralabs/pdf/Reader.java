package com.asuralabs.pdf;

import android.graphics.Bitmap;

import com.asuralabs.pdf.core.Row;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.ArrayList;
import java.util.List;

/** Turns page pictures into text, on the phone. */
final class Reader {
    private static TextRecognizer engine;

    private Reader() {}

    /** Reads the pages that have no text yet, then calls done on the main thread (true when every page was read). */
    static void ensure(Doc d, Base.Done<Boolean> done) {
        App.READER.execute(() -> {
            boolean ok = true;
            int fresh = 0;
            long t = android.os.SystemClock.elapsedRealtime();
            for (String p : d.copy()) {
                if (d.isRead(p) || !d.image(p).exists()) continue;
                try {
                    page(d, p);
                    fresh++;
                } catch (Exception | OutOfMemoryError e) {
                    android.util.Log.w("Paperklar", "read page", e);
                    ok = false;
                }
            }
            if (fresh > 0) android.util.Log.i("Paperklar", "read " + fresh + " pages in " + (android.os.SystemClock.elapsedRealtime() - t) + " ms");
            if (ok && d.brief == null && Store.get(App.me, d.id) != null) {
                try {
                    d.describe();
                    Store.save(App.me, d);
                } catch (Exception e) {
                    android.util.Log.w("Paperklar", "describe", e);
                }
            }
            boolean all = ok;
            App.UI.post(() -> done.run(all));
        });
    }

    /** Loads the recogniser while the pages are still being opened. Runs on the reader thread. */
    static void warm() {
        if (engine != null) return;
        try {
            engine = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            Bitmap b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
            Tasks.await(engine.process(InputImage.fromBitmap(b, 0)));
        } catch (Exception e) {
            android.util.Log.w("Paperklar", "warm", e);
        }
    }

    static void page(Doc d, String p) throws Exception {
        if (engine == null) engine = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        Bitmap b = Img.load(d.image(p), Store.MAX_SIDE);
        try {
            float w = b.getWidth(), h = b.getHeight();
            Text t = Tasks.await(engine.process(InputImage.fromBitmap(b, 0)));
            List<List<Row.Word>> lines = new ArrayList<>();
            for (Text.TextBlock k : t.getTextBlocks()) for (Text.Line l : k.getLines()) {
                List<Row.Word> ws = new ArrayList<>();
                for (Text.Element e : l.getElements()) {
                    android.graphics.Rect r = e.getBoundingBox();
                    if (r == null || e.getText().trim().isEmpty()) continue;
                    ws.add(new Row.Word(e.getText().trim(), r.left / w, r.top / h, r.right / w, r.bottom / h));
                }
                lines.add(ws);
            }
            d.saveRows(p, Row.group(0, lines));
        } finally {
            b.recycle();
        }
    }
}
