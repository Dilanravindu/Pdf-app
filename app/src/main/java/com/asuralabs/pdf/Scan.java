package com.asuralabs.pdf;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.content.IntentSender;
import android.net.Uri;

import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions;
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning;
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult;

import java.util.ArrayList;
import java.util.List;

/** Google's document scanner and the system's file pickers. */
final class Scan {
    static final int SCAN = 1, PHOTOS = 2, PDF = 3;

    private Scan() {}

    static void start(Base a, int limit) {
        GmsDocumentScannerOptions.Builder o = new GmsDocumentScannerOptions.Builder().setGalleryImportAllowed(true)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG).setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL);
        if (limit > 0) o.setPageLimit(limit);
        GmsDocumentScanning.getClient(o.build()).getStartScanIntent(a).addOnSuccessListener(s -> {
            if (!a.alive()) return;
            try {
                a.startIntentSenderForResult(s, SCAN, null, 0, 0, 0);
            } catch (IntentSender.SendIntentException e) {
                fallback(a);
            }
        }).addOnFailureListener(e -> { android.util.Log.w("Paperklar", "scanner", e); fallback(a); });
    }

    private static void fallback(Base a) {
        if (!a.alive()) return;
        a.say(R.string.err_scan);
        photos(a);
    }

    static void photos(Base a) { pick(a, "image/*", PHOTOS); }

    static void pdf(Base a) { pick(a, "application/pdf", PDF); }

    private static void pick(Base a, String type, int code) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try { a.startActivityForResult(i, code); } catch (android.content.ActivityNotFoundException e) { a.say(R.string.no_app); }
    }

    /** The pictures or files that came back; empty when the person cancelled. */
    static List<Uri> uris(int req, int res, Intent d) {
        List<Uri> out = new ArrayList<>();
        if (res != Activity.RESULT_OK || d == null) return out;
        if (req == SCAN) {
            GmsDocumentScanningResult r = GmsDocumentScanningResult.fromActivityResultIntent(d);
            if (r != null && r.getPages() != null) for (GmsDocumentScanningResult.Page p : r.getPages()) out.add(p.getImageUri());
            return out;
        }
        ClipData c = d.getClipData();
        if (c != null) for (int i = 0; i < c.getItemCount(); i++) { if (c.getItemAt(i).getUri() != null) out.add(c.getItemAt(i).getUri()); }
        else if (d.getData() != null) out.add(d.getData());
        return out;
    }
}
