package com.asuralabs.pdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import org.json.JSONException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;

/** All documents of the app, newest first. Kept in the app's private folder. */
final class Store {
    static final int MAX_SIDE = 2300;
    private static List<Doc> docs;

    private Store() {}

    static File dir(Context c) { return new File(c.getFilesDir(), "docs"); }

    static synchronized List<Doc> all(Context c) {
        if (docs == null) {
            docs = new ArrayList<>();
            File[] f = dir(c).listFiles();
            if (f != null) for (File d : f) {
                Doc x = Doc.read(d);
                if (x != null) docs.add(x);
                else if (System.currentTimeMillis() - d.lastModified() > 86_400_000L) Img.clearDir(d);
            }
            docs.sort((a, b) -> Long.compare(b.created, a.created));
        }
        return new ArrayList<>(docs);
    }

    static synchronized void reload() { docs = null; }

    static Doc get(Context c, String id) {
        for (Doc d : all(c)) if (d.id.equals(id)) return d;
        return null;
    }

    static Doc create(Context c, String name) throws IOException {
        Doc d = new Doc(new File(dir(c), UUID.randomUUID().toString()));
        if (!d.dir.mkdirs()) throw new IOException("mkdir");
        d.name = name;
        d.created = System.currentTimeMillis();
        return d;
    }

    static synchronized void save(Context c, Doc d) throws IOException, JSONException {
        Img.writeText(new File(d.dir, "meta.json"), d.meta().toString());
        all(c);
        synchronized (Store.class) { if (!docs.contains(d)) docs.add(0, d); }
    }

    static void delete(Context c, Doc d) {
        all(c);
        synchronized (Store.class) { docs.remove(d); }
        Reminders.remove(c, d.id);
        Img.clearDir(d.dir);
    }

    /** Pages changed: the PDF this came from and the saved translations no longer match. */
    static void changed(Context c, Doc d) throws IOException, JSONException {
        d.original().delete();
        d.changed();
        File[] f = d.dir.listFiles((x, n) -> n.startsWith("tr-"));
        if (f != null) for (File x : f) x.delete();
        save(c, d);
    }

    static String addPage(Doc d, Bitmap b) throws IOException {
        String p = Doc.newPage();
        Img.save(b, d.image(p), 86);
        synchronized (d) { d.pages.add(p); }
        return p;
    }

    static void addPhoto(Context c, Doc d, Uri u) throws IOException {
        Bitmap b = Img.load(c, u, MAX_SIDE);
        addPage(d, b);
        b.recycle();
    }

    interface Progress { void at(int done, int all); }

    static void addPdf(Context c, Doc d, Uri u) throws IOException { addPdf(c, d, u, (n, all) -> {}); }

    /** Draws every page to a picture. Two helpers write the files, so drawing does not have to wait. */
    static void addPdf(Context c, Doc d, Uri u, Progress progress) throws IOException {
        File tmp = File.createTempFile("import", ".pdf", c.getCacheDir());
        List<Future<?>> jobs = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        // At most three large pictures are in memory at once.
        Semaphore room = new Semaphore(3);
        long t = android.os.SystemClock.elapsedRealtime();
        try {
            try (InputStream in = c.getContentResolver().openInputStream(u); OutputStream out = new FileOutputStream(tmp)) {
                if (in == null) throw new IOException("empty");
                Img.copy(in, out);
            }
            boolean first = d.pages.isEmpty();
            try (ParcelFileDescriptor fd = ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY); PdfRenderer r = new PdfRenderer(fd)) {
                int all = r.getPageCount();
                if (all == 0) throw new IOException("no pages");
                for (int i = 0; i < all; i++) {
                    room.acquireUninterruptibly();
                    Bitmap b;
                    try (PdfRenderer.Page p = r.openPage(i)) {
                        float s = MAX_SIDE / (float) Math.max(p.getWidth(), p.getHeight());
                        b = Bitmap.createBitmap(Math.max(1, Math.round(p.getWidth() * s)), Math.max(1, Math.round(p.getHeight() * s)), Bitmap.Config.ARGB_8888);
                        new Canvas(b).drawColor(Color.WHITE);
                        p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                    }
                    String id = Doc.newPage();
                    ids.add(id);
                    jobs.add(App.ENCODER.submit(() -> {
                        try { Img.save(b, d.image(id), 86); } finally { b.recycle(); room.release(); }
                        return null;
                    }));
                    progress.at(i + 1, all);
                }
            }
            for (Future<?> j : jobs) j.get();
            synchronized (d) { d.pages.addAll(ids); }
            android.util.Log.i("Paperklar", "opened " + ids.size() + " pages in " + (android.os.SystemClock.elapsedRealtime() - t) + " ms");
            if (first && !tmp.renameTo(d.original())) Img.copyFile(tmp, d.original());
        } catch (ExecutionException | InterruptedException e) {
            throw new IOException(e);
        } finally {
            for (Future<?> j : jobs) try { j.get(); } catch (ExecutionException | InterruptedException ignored) { }
            tmp.delete();
        }
    }

    /** A copy of some pages, with their text, as a new document. */
    static Doc copyOf(Context c, Doc from, List<String> pages, String name) throws IOException, JSONException {
        Doc d = create(c, name);
        copyPages(from, pages, d);
        save(c, d);
        return d;
    }

    static void copyPages(Doc from, List<String> pages, Doc to) throws IOException {
        for (String p : pages) {
            String n = Doc.newPage();
            Img.copyFile(from.image(p), to.image(n));
            if (from.isRead(p)) Img.copyFile(from.textFile(p), to.textFile(n));
            to.pages.add(n);
        }
    }
}
