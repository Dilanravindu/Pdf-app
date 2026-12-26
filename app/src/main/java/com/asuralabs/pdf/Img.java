package com.asuralabs.pdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Pictures and small file helpers. */
final class Img {
    private static final LruCache<String, Bitmap> THUMBS = new LruCache<String, Bitmap>(48 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount() / 1024; }
    };

    private Img() {}

    /** Decodes a picture the right way up and not larger than needed. */
    static Bitmap load(Context c, Uri u, int max) throws IOException {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(), u), (d, info, s) -> limit(d, info, max));
    }

    static Bitmap load(File f, int max) throws IOException {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(f), (d, info, s) -> limit(d, info, max));
    }

    private static void limit(ImageDecoder d, ImageDecoder.ImageInfo info, int max) {
        d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        d.setMutableRequired(true);
        int w = info.getSize().getWidth(), h = info.getSize().getHeight(), m = Math.max(w, h);
        if (m > max) d.setTargetSize(Math.max(1, Math.round(w * (float) max / m)), Math.max(1, Math.round(h * (float) max / m)));
    }

    private static final java.util.concurrent.ConcurrentHashMap<String, int[]> SIZES = new java.util.concurrent.ConcurrentHashMap<>();

    static int[] size(File f) {
        int[] known = SIZES.get(f.getPath());
        if (known != null) return known;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        int[] s = {Math.max(1, o.outWidth), Math.max(1, o.outHeight)};
        if (o.outWidth > 0) SIZES.put(f.getPath(), s);
        return s;
    }

    static void save(Bitmap b, File f, int quality) throws IOException {
        File t = new File(f.getPath() + ".tmp");
        try (OutputStream o = new FileOutputStream(t)) {
            if (!b.compress(Bitmap.CompressFormat.JPEG, quality, o)) throw new IOException("jpeg");
        }
        if (!t.renameTo(f)) throw new IOException("rename");
        forget(f);
    }

    static byte[] jpeg(Bitmap b, int quality) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, quality, o);
        return o.toByteArray();
    }

    static Bitmap turn(Bitmap b, int degrees) {
        Matrix m = new Matrix();
        m.postRotate(degrees);
        return Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
    }

    static void trim() { THUMBS.evictAll(); }

    static int kept() { return THUMBS.size(); }

    static void forget(File f) {
        SIZES.remove(f.getPath());
        for (String k : THUMBS.snapshot().keySet()) if (k.startsWith(f.getPath())) THUMBS.remove(k);
    }

    /** Shows a page picture in a view; the view keeps the shape of the page while it loads. */
    static void into(ImageView v, File f, int max) {
        String key = f.getPath() + "@" + max;
        v.setTag(key);
        Bitmap b = THUMBS.get(key);
        v.setImageBitmap(b);
        if (b != null) return;
        App.POOL.execute(() -> {
            try {
                Bitmap n = load(f, max);
                App.UI.post(() -> { THUMBS.put(key, n); if (key.equals(v.getTag())) v.setImageBitmap(n); });
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                android.util.Log.w("Paperklar", "thumb", e);
            }
        });
    }

    private static final java.util.Set<String> COMING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** A page picture from memory. If it is not there yet it is loaded, and ready runs on the main thread. */
    static Bitmap page(File f, int max, Runnable ready) {
        String key = f.getPath() + "@" + max;
        Bitmap b = THUMBS.get(key);
        if (b != null || !COMING.add(key)) return b;
        App.POOL.execute(() -> {
            try {
                Bitmap n = load(f, max);
                App.UI.post(() -> { THUMBS.put(key, n); ready.run(); });
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                android.util.Log.w("Paperklar", "page", e);
            } finally {
                COMING.remove(key);
            }
        });
        return null;
    }

    static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] b = new byte[64 * 1024];
        int n;
        while ((n = in.read(b)) > 0) out.write(b, 0, n);
    }

    static void copyFile(File a, File b) throws IOException {
        try (InputStream in = new FileInputStream(a); OutputStream out = new FileOutputStream(b)) { copy(in, out); }
    }

    static String readText(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            copy(in, o);
            return new String(o.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    static void writeText(File f, String s) throws IOException {
        File t = new File(f.getPath() + ".tmp");
        try (OutputStream o = new FileOutputStream(t)) { o.write(s.getBytes(StandardCharsets.UTF_8)); }
        if (!t.renameTo(f)) throw new IOException("rename");
    }

    static void clearDir(File d) {
        File[] f = d.listFiles();
        if (f != null) for (File x : f) { if (x.isDirectory()) clearDir(x); else x.delete(); }
        d.delete();
    }
}
