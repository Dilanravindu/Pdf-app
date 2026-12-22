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
        d.brief = null;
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

    static void addPdf(Context c, Doc d, Uri u) throws IOException {
        File tmp = File.createTempFile("import", ".pdf", c.getCacheDir());
        try {
            try (InputStream in = c.getContentResolver().openInputStream(u); OutputStream out = new FileOutputStream(tmp)) {
                if (in == null) throw new IOException("empty");
                Img.copy(in, out);
            }
            boolean first = d.pages.isEmpty();
            try (ParcelFileDescriptor fd = ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY); PdfRenderer r = new PdfRenderer(fd)) {
                if (r.getPageCount() == 0) throw new IOException("no pages");
                for (int i = 0; i < r.getPageCount(); i++) try (PdfRenderer.Page p = r.openPage(i)) {
                    float s = MAX_SIDE / (float) Math.max(p.getWidth(), p.getHeight());
                    Bitmap b = Bitmap.createBitmap(Math.max(1, Math.round(p.getWidth() * s)), Math.max(1, Math.round(p.getHeight() * s)), Bitmap.Config.ARGB_8888);
                    new Canvas(b).drawColor(Color.WHITE);
                    p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                    addPage(d, b);
                    b.recycle();
                }
            }
            if (first) try (InputStream in = new java.io.FileInputStream(tmp); OutputStream out = new FileOutputStream(d.original())) { Img.copy(in, out); }
        } finally {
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
