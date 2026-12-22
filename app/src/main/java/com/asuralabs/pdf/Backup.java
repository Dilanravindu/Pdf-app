package com.asuralabs.pdf;

import android.content.Context;
import android.net.Uri;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** All documents and signatures in one zip. The person picks the place, so it can be Google Drive. */
final class Backup {
    private static final String MARK = "kolaya-backup-1";

    private Backup() {}

    static void write(Context c, Uri to) throws IOException {
        try (OutputStream o = c.getContentResolver().openOutputStream(to, "wt")) {
            if (o == null) throw new IOException("no file");
            ZipOutputStream z = new ZipOutputStream(new BufferedOutputStream(o));
            z.putNextEntry(new ZipEntry(MARK));
            z.closeEntry();
            for (String top : new String[]{"docs", "signs"}) add(z, new File(c.getFilesDir(), top), top);
            z.finish();
            z.flush();
        }
    }

    private static void add(ZipOutputStream z, File f, String name) throws IOException {
        if (f.isDirectory()) {
            File[] l = f.listFiles();
            if (l != null) for (File x : l) add(z, x, name + "/" + x.getName());
        } else if (f.isFile() && !name.endsWith(".tmp")) {
            z.putNextEntry(new ZipEntry(name));
            try (InputStream in = new FileInputStream(f)) { Img.copy(in, z); }
            z.closeEntry();
        }
    }

    /** Brings back documents that are not on the phone any more. Returns how many, or -1 for a foreign file. */
    static int read(Context c, Uri from) throws IOException {
        File tmp = new File(c.getFilesDir(), "restore");
        Img.clearDir(tmp);
        try (InputStream in = c.getContentResolver().openInputStream(from)) {
            if (in == null) throw new IOException("no file");
            ZipInputStream z = new ZipInputStream(new BufferedInputStream(in));
            ZipEntry e = z.getNextEntry();
            if (e == null || !e.getName().equals(MARK)) return -1;
            while ((e = z.getNextEntry()) != null) {
                // Only the names this app writes are accepted, so a prepared file cannot write anywhere else.
                if (!e.getName().matches("docs/[0-9a-f-]{36}/[A-Za-z0-9-]{1,40}\\.(json|jpg|pdf|txt)|signs/[0-9]{1,20}\\.png")) continue;
                File f = new File(tmp, e.getName());
                f.getParentFile().mkdirs();
                try (OutputStream o = new FileOutputStream(f)) { Img.copy(z, o); }
            }
            int n = move(new File(tmp, "docs"), Store.dir(c));
            move(new File(tmp, "signs"), new File(c.getFilesDir(), "signs"));
            Store.reload();
            return n;
        } finally {
            Img.clearDir(tmp);
        }
    }

    private static int move(File a, File b) {
        b.mkdirs();
        int n = 0;
        File[] l = a.listFiles();
        if (l != null) for (File x : l) { File to = new File(b, x.getName()); if (!to.exists() && x.renameTo(to)) n++; }
        return n;
    }
}
