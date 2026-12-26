package com.asuralabs.pdf;

import android.graphics.Bitmap;
import android.os.SystemClock;

import com.asuralabs.pdf.core.Row;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/** Turns page pictures into text, on the phone. */
final class Reader {
    private static TextRecognizer engine;

    private Reader() {}

    /** The pages that hold the facts of a letter. */
    static final int LEAD = 2;
    /** Pages that can still add an amount or a date once they are read. */
    static final int FACTS = 4;
    private static final AtomicLong COUNT = new AtomicLong();

    /** One step of work. Lower rank goes first, so a page someone waits for is read before the rest of a long PDF. */
    private static final class Job implements Runnable, Comparable<Job> {
        final int rank;
        final long number = COUNT.incrementAndGet();
        final Runnable run;

        Job(int rank, Runnable run) { this.rank = rank; this.run = run; }

        @Override public void run() { run.run(); }

        @Override public int compareTo(Job o) { return rank != o.rank ? Integer.compare(rank, o.rank) : Long.compare(number, o.number); }
    }

    private static final ThreadPoolExecutor LINE = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new PriorityBlockingQueue<>());

    static void prepare() { LINE.execute(new Job(0, Reader::warm)); }

    /** Reads only the first pages. That is enough to say what a letter wants. */
    static void lead(Doc d, Base.Done<Boolean> done) {
        LINE.execute(new Job(0, () -> {
            long t = SystemClock.elapsedRealtime();
            boolean ok = true, fresh = false;
            List<String> ps = d.copy();
            for (String p : ps.subList(0, Math.min(LEAD, ps.size()))) {
                if (d.isRead(p)) continue;
                ok &= tryPage(d, p);
                fresh = true;
            }
            if (fresh) android.util.Log.i("Paperklar", "read first pages in " + (SystemClock.elapsedRealtime() - t) + " ms");
            if (ok && d.brief == null) describe(d);
            boolean all = ok;
            App.UI.post(() -> done.run(all));
        }));
    }

    /** Reads every page that has no text yet, then calls done on the main thread. Waiting: someone looks at a spinner. */
    static void all(Doc d, boolean waiting, Base.Done<Boolean> done) {
        AtomicBoolean ok = new AtomicBoolean(true);
        lead(d, first -> { if (!first) ok.set(false); });
        int rank = waiting ? 1 : 2;
        for (String p : d.copy()) if (!d.isRead(p)) LINE.execute(new Job(rank, () -> { if (!d.isRead(p) && !tryPage(d, p)) ok.set(false); }));
        boolean more = d.copy().size() > LEAD && !d.allRead();
        LINE.execute(new Job(rank, () -> {
            if (more && ok.get()) describe(d);
            App.UI.post(() -> done.run(ok.get()));
        }));
    }

    private static void describe(Doc d) {
        if (Store.get(App.me, d.id) == null) return;
        try {
            d.describe();
            Store.save(App.me, d);
        } catch (Exception e) {
            android.util.Log.w("Paperklar", "describe", e);
        }
    }

    private static boolean tryPage(Doc d, String p) {
        if (!d.image(p).exists()) return true;
        try {
            page(d, p);
            return true;
        } catch (Exception | OutOfMemoryError e) {
            android.util.Log.w("Paperklar", "read page", e);
            return false;
        }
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
        long t = SystemClock.elapsedRealtime();
        long made = d.image(p).lastModified();
        Bitmap b = Img.load(d.image(p), Store.MAX_SIDE);
        try {
            List<Row> rows = recognise(b);
            // The page was turned meanwhile: these places would be wrong, also for the black boxes.
            if (d.image(p).lastModified() != made) throw new java.io.IOException("page changed");
            d.saveRows(p, rows);
            android.util.Log.i("Paperklar", "page with " + rows.size() + " rows in " + (SystemClock.elapsedRealtime() - t) + " ms");
        } finally {
            b.recycle();
        }
    }

    static List<Row> recognise(Bitmap b) throws Exception {
        if (engine == null) engine = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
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
        return Row.group(0, lines);
    }
}
