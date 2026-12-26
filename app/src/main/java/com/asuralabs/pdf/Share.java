package com.asuralabs.pdf;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;

import androidx.core.content.FileProvider;

import com.asuralabs.pdf.core.PdfWriter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

/** Builds the PDF and hands it to other apps. */
final class Share {
    private static final int[][] STEPS = {{2300, 72}, {2000, 64}, {1700, 58}, {1500, 50}, {1300, 45}, {1100, 40}, {950, 34}, {800, 28}};

    private Share() {}

    private static final java.util.concurrent.atomic.AtomicInteger COUNT = new java.util.concurrent.atomic.AtomicInteger();

    /** A new place for every file. Two sizes may be made at once, and another app may still be reading the last one. */
    static File out(Context c, String name, String ext) {
        File all = new File(c.getCacheDir(), "share"), dir = new File(all, android.os.Process.myPid() + "-" + COUNT.incrementAndGet());
        File[] old = all.listFiles();
        if (old != null) for (File x : old) if (System.currentTimeMillis() - x.lastModified() > 3_600_000L) Img.clearDir(x);
        dir.mkdirs();
        String n = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        if (n.toLowerCase(java.util.Locale.ROOT).endsWith(ext)) n = n.substring(0, n.length() - ext.length());
        if (n.length() > 60) n = n.substring(0, 60).trim();
        return new File(dir, (n.isEmpty() ? "document" : n) + ext);
    }

    /** The document as a PDF not larger than max bytes (0: no limit). Null when it cannot get that small. */
    static File pdf(Context c, Doc d, long max) throws IOException {
        File f = out(c, d.name, ".pdf");
        if (d.original().exists() && (max == 0 || d.original().length() <= max)) {
            Img.copyFile(d.original(), f);
            return f;
        }
        write(d, f, 0, 0);
        if (max == 0 || f.length() <= max) return f;
        for (int[] s : STEPS) {
            write(d, f, s[0], s[1]);
            if (f.length() <= max) return f;
        }
        f.delete();
        return null;
    }

    private static void write(Doc d, File f, int side, int quality) throws IOException {
        PdfWriter w = new PdfWriter(new java.io.BufferedOutputStream(new FileOutputStream(f)));
        List<String> ps = d.copy();
        for (int i = 0; i < ps.size(); i++) {
            File img = d.image(ps.get(i));
            byte[] jpg;
            int[] size;
            if (side == 0) {
                java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream((int) img.length());
                try (java.io.InputStream in = new java.io.FileInputStream(img)) { Img.copy(in, o); }
                jpg = o.toByteArray();
                size = Img.size(img);
            } else {
                Bitmap b = Img.load(img, side);
                jpg = Img.jpeg(b, quality);
                size = new int[]{b.getWidth(), b.getHeight()};
                b.recycle();
            }
            w.page(jpg, size[0], size[1], false, d.rows(ps.get(i), i));
        }
        w.close();
    }

    static Uri uri(Context c, File f) { return FileProvider.getUriForFile(c, c.getPackageName() + ".files", f); }

    static Intent intent(Context c, File f, String type) {
        Uri u = uri(c, f);
        Intent i = new Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, u)
            .putExtra(Intent.EXTRA_SUBJECT, f.getName().replaceAll("\\.\\w+$", "")).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.setClipData(ClipData.newRawUri(null, u));
        return i;
    }

    static void whatsapp(Base a, File f) {
        for (String p : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
            try { a.startActivity(intent(a, f, "application/pdf").setPackage(p)); return; } catch (ActivityNotFoundException ignored) { }
        }
        a.say(R.string.no_app);
    }

    static void email(Base a, File f) {
        Intent i = intent(a, f, "application/pdf");
        i.setSelector(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")));
        try { a.startActivity(i); } catch (ActivityNotFoundException e) { a.say(R.string.no_app); }
    }

    static void any(Base a, File f, String type) { a.startActivity(Intent.createChooser(intent(a, f, type), null)); }
}
