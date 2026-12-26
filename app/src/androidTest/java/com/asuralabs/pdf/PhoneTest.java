package com.asuralabs.pdf;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Instrumentation;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.pdf.PdfDocument;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.asuralabs.pdf.core.GiroCode;
import com.asuralabs.pdf.core.Letter;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import org.junit.Before;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.MethodSorters;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Predicate;

/** Runs the real app on a phone or emulator with an invented letter. */
@RunWith(AndroidJUnit4.class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class PhoneTest {
    private final Instrumentation ins = InstrumentationRegistry.getInstrumentation();
    private Context c;
    private static final LocalDate DUE = LocalDate.now().plusDays(14);

    @Before public void start() {
        c = ins.getTargetContext();
        App.prefs(c).edit().putString("lang", "si").putBoolean("welcomed", true).putBoolean("terms", true).commit();
    }

    private static String de(LocalDate d) { return d.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")); }

    private File letterPdf() throws Exception {
        String[][] lines = {
            {"Muster Energie GmbH, Musterstraße 1, 80331 München", "26"}, {"", "14"}, {"Herrn", "11"}, {"Alex Muster", "11"}, {"Musterweg 12", "11"}, {"80995 München", "11"}, {"", "20"},
            {"Kundennummer: 4711 0815", "11"}, {"München, " + de(LocalDate.now().minusDays(2)), "11"}, {"", "20"}, {"Mahnung", "16"}, {"", "10"},
            {"Sehr geehrter Herr Muster,", "11"}, {"", "8"}, {"leider konnten wir zu unserer Rechnung vom 12.11.2026 noch keinen", "11"}, {"Zahlungseingang feststellen.", "11"}, {"", "8"},
            {"Offener Betrag 79,20 €", "11"}, {"Mahngebühr 5,00 €", "11"}, {"", "8"}, {"Bitte überweisen Sie den Betrag von 84,20 EUR bis zum " + de(DUE), "11"},
            {"auf unser Konto DE89 3704 0044 0532 0130 00.", "11"}, {"", "8"}, {"Bei Fragen erreichen Sie uns unter 0800 1234567.", "11"}, {"", "14"}, {"Mit freundlichen Grüßen", "11"}, {"Muster Energie GmbH", "11"}};
        PdfDocument d = new PdfDocument();
        PdfDocument.Page p = d.startPage(new PdfDocument.PageInfo.Builder(595, 842, 1).create());
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        float y = 70;
        for (String[] l : lines) {
            float s = Float.parseFloat(l[1]);
            if (l[0].isEmpty()) { y += s; continue; }
            t.setTextSize(s == 26 ? 9 : s);
            t.setFakeBoldText(s == 16);
            p.getCanvas().drawText(l[0], 68, y, t);
            y += s == 26 ? 26 : s * 1.5f;
        }
        d.finishPage(p);
        File f = new File(c.getCacheDir(), "share/Mahnung Muster.pdf");
        f.getParentFile().mkdirs();
        try (OutputStream o = new FileOutputStream(f)) { d.writeTo(o); }
        d.close();
        return f;
    }

    private Doc doc() {
        List<Doc> l = Store.all(c);
        for (Doc d : l) if (d.name.equals("Mahnung Muster")) return d;
        throw new AssertionError("no letter among " + l.size());
    }

    private void waitFor(String what, java.util.concurrent.Callable<Boolean> ok) throws Exception {
        long end = SystemClock.elapsedRealtime() + 60_000;
        while (!ok.call()) {
            if (SystemClock.elapsedRealtime() > end) throw new AssertionError("waited for " + what);
            SystemClock.sleep(200);
        }
    }

    private void shot(String name) throws Exception {
        ins.waitForIdleSync();
        SystemClock.sleep(1300);
        Bitmap b = ins.getUiAutomation().takeScreenshot();
        File d = new File(c.getExternalFilesDir(null), "shots");
        d.mkdirs();
        try (OutputStream o = new FileOutputStream(new File(d, name + ".jpg"))) { b.compress(Bitmap.CompressFormat.JPEG, 80, o); }
    }

    private Activity open(Class<?> k, Doc d) {
        Intent i = new Intent(c, k).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (d != null) i.putExtra("doc", d.id);
        return ins.startActivitySync(i);
    }

    private static View find(View v, Predicate<View> p) {
        if (p.test(v)) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
            View x = find(((ViewGroup) v).getChildAt(i), p);
            if (x != null) return x;
        }
        return null;
    }

    private void click(Activity a, int text) {
        String s = a.getString(text);
        View v = find(a.getWindow().getDecorView(), x -> s.contentEquals(x.getContentDescription() == null ? "" : x.getContentDescription()) && x.hasOnClickListeners());
        assertNotNull("button " + s, v);
        ins.runOnMainSync(v::performClick);
    }

    private void scrollDown(Activity a) {
        View v = find(a.getWindow().getDecorView(), x -> x instanceof ScrollView);
        ins.runOnMainSync(() -> ((ScrollView) v).fullScroll(View.FOCUS_DOWN));
    }

    private void end(Activity a) { ins.runOnMainSync(a::finish); ins.waitForIdleSync(); }

    @Test public void a_openPdfFromAnotherApp() throws Exception {
        for (Doc d : Store.all(c)) Store.delete(c, d);
        Activity w = open(WelcomeActivity.class, null);
        shot("00-welcome");
        end(w);
        Activity e = open(HomeActivity.class, null);
        shot("01-home-empty");
        end(e);
        Uri u = Share.uri(c, letterPdf());
        Activity h = ins.startActivitySync(new Intent(Intent.ACTION_VIEW).setClass(c, HomeActivity.class).setDataAndType(u, "application/pdf").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION));
        waitFor("import", () -> !Store.all(c).isEmpty());
        assertEquals("Mahnung Muster", Store.all(c).get(0).name);
        waitFor("reading", () -> doc().allRead());
        waitFor("short line", () -> doc().brief != null);
        assertEquals("Mahnung, €84.20", doc().brief);
        shot("02-document");
        end(h);
        Activity z = open(DocActivity.class, doc());
        SystemClock.sleep(1200);
        PagesView v = (PagesView) find(z.getWindow().getDecorView(), x -> x instanceof PagesView);
        int[] at = new int[2];
        v.getLocationOnScreen(at);
        float mx = at[0] + v.getWidth() / 2f, my = at[1] + v.getHeight() / 2f;
        pinch(mx, my, 90, 300);
        SystemClock.sleep(900);
        assertTrue("zoomed to " + v.scale, v.scale > 2);
        shot("02b-zoom");
        pinch(mx, my, 300, 60);
        assertEquals("back to the whole page", 1, v.scale, 0.01f);
        long now = SystemClock.uptimeMillis();
        for (int i = 0; i < 2; i++) {
            ins.sendPointerSync(android.view.MotionEvent.obtain(now + i * 140, now + i * 140, android.view.MotionEvent.ACTION_DOWN, mx, my - 200, 0));
            ins.sendPointerSync(android.view.MotionEvent.obtain(now + i * 140, now + i * 140 + 40, android.view.MotionEvent.ACTION_UP, mx, my - 200, 0));
        }
        SystemClock.sleep(900);
        assertEquals("double tap", 2.5f, v.scale, 0.01f);
        shot("02c-doubletap");
        ins.getUiAutomation().setRotation(android.app.UiAutomation.ROTATION_FREEZE_90);
        SystemClock.sleep(1500);
        shot("02d-sideways");
        ins.getUiAutomation().setRotation(android.app.UiAutomation.ROTATION_FREEZE_0);
        SystemClock.sleep(1200);
        end(z);
    }

    /** Two fingers above each other, from one distance to another. */
    private void pinch(float x, float y, float from, float to) {
        android.view.MotionEvent.PointerProperties[] p = {new android.view.MotionEvent.PointerProperties(), new android.view.MotionEvent.PointerProperties()};
        android.view.MotionEvent.PointerCoords[] c = {new android.view.MotionEvent.PointerCoords(), new android.view.MotionEvent.PointerCoords()};
        for (int i = 0; i < 2; i++) { p[i].id = i; p[i].toolType = android.view.MotionEvent.TOOL_TYPE_FINGER; c[i].pressure = c[i].size = 1; }
        long t = SystemClock.uptimeMillis();
        int second = android.view.MotionEvent.ACTION_POINTER_DOWN | 1 << android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT, up = android.view.MotionEvent.ACTION_POINTER_UP | 1 << android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT;
        for (int k = -2; k <= 26; k++) {
            float q = from + (to - from) * Math.max(0, Math.min(24, k)) / 24f;
            c[0].x = c[1].x = x; c[0].y = y - q; c[1].y = y + q;
            int a = k == -2 ? android.view.MotionEvent.ACTION_DOWN : k == -1 ? second : k == 25 ? up : k == 26 ? android.view.MotionEvent.ACTION_UP : android.view.MotionEvent.ACTION_MOVE;
            android.view.MotionEvent e = android.view.MotionEvent.obtain(t, SystemClock.uptimeMillis(), a, k == -2 || k == 26 ? 1 : 2, p, c, 0, 0, 1, 1, 0, 0, android.view.InputDevice.SOURCE_TOUCHSCREEN, 0);
            assertTrue(ins.getUiAutomation().injectInputEvent(e, true));
            e.recycle();
            SystemClock.sleep(12);
        }
    }

    @Test public void b_understand() throws Exception {
        Letter l = doc().letter();
        assertEquals(l.text, Letter.Type.REMINDER, l.type);
        assertEquals(l.text, DUE, l.deadline);
        assertEquals(l.text, new BigDecimal("84.20"), l.amount);
        assertEquals(l.text, "DE89370400440532013000", l.iban);
        assertTrue(l.text, l.sender != null && l.sender.startsWith("Muster Energie"));
        Activity a = open(LetterActivity.class, doc());
        SystemClock.sleep(1500);
        shot("03-letter");
        scrollDown(a);
        shot("04-letter-below");
        end(a);
    }

    /** Not a check, only numbers: how long reading takes and what is still read right at smaller sizes. */
    @Test public void b_z_readingSpeed() throws Exception {
        File f = doc().image(doc().pages.get(0));
        for (int side : new int[]{2300, 2300, 1900, 1600, 1300}) {
            Bitmap b = Img.load(f, side);
            long t = SystemClock.elapsedRealtime();
            Letter l = com.asuralabs.pdf.core.LetterParser.parse(Reader.recognise(b), LocalDate.now());
            android.util.Log.i("Paperklar", "size " + side + ": " + (SystemClock.elapsedRealtime() - t) + " ms, " + l.amount + " " + l.deadline + " " + l.iban + " " + l.sender);
        }
    }

    @Test public void c_translate() throws Exception {
        String s;
        try {
            s = Translate.letter(doc(), "en");
        } catch (Exception e) {
            android.util.Log.w("Paperklar", "translation not possible here", e);
            return;
        }
        android.util.Log.i("Paperklar", "translated: " + s.replace('\n', '|'));
        assertTrue(s, s.contains("84"));
        Activity a = open(LetterActivity.class, doc());
        SystemClock.sleep(1000);
        String b = a.getString(R.string.translate_b, Translate.name(c, "en"));
        View v = find(a.getWindow().getDecorView(), x -> b.contentEquals(x.getContentDescription() == null ? "" : x.getContentDescription()));
        ins.runOnMainSync(v::performClick);
        SystemClock.sleep(1500);
        scrollDown(a);
        shot("05-translated");
        end(a);
    }

    @Test public void d_remind() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 12, 22, 11, 0);
        assertEquals(LocalDateTime.of(2027, 1, 2, 9, 0), Reminders.first(LocalDate.of(2027, 1, 5), 3, now));
        assertEquals(LocalDateTime.of(2026, 12, 23, 9, 0), Reminders.first(LocalDate.of(2026, 12, 24), 3, now));
        Reminders.Item i = new Reminders.Item();
        i.doc = doc().id; i.title = "Muster Energie GmbH"; i.amount = "€84.20"; i.day = DUE; i.before = 3;
        Reminders.put(c, i);
        assertEquals(1, Reminders.all(c).size());
        new Reminders().onReceive(c, new Intent("remind.0.x").putExtra("doc", i.doc));
        waitFor("notification", () -> c.getSystemService(NotificationManager.class).getActiveNotifications().length > 0);
        Activity a = open(HomeActivity.class, null);
        shot("06-home");
        scrollDown(a);
        shot("07-home-below");
        end(a);
    }

    @Test public void e_sign() throws Exception {
        File dir = new File(c.getFilesDir(), "signs");
        dir.mkdirs();
        Bitmap b = Bitmap.createBitmap(420, 200, Bitmap.Config.ARGB_8888);
        Path p = new Path();
        p.moveTo(20, 150);
        p.cubicTo(80, 10, 120, 20, 110, 160);
        p.cubicTo(160, 60, 200, 60, 210, 150);
        p.cubicTo(260, 60, 300, 90, 400, 60);
        Paint k = new Paint(Paint.ANTI_ALIAS_FLAG);
        k.setStyle(Paint.Style.STROKE);
        k.setStrokeWidth(10);
        new Canvas(b).drawPath(p, k);
        try (OutputStream o = new FileOutputStream(new File(dir, "1.png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
        int before = Store.all(c).size();
        Activity a = open(SignActivity.class, doc());
        SystemClock.sleep(1500);
        click(a, R.string.your_signs);
        shot("08-sign");
        click(a, R.string.draw_new);
        shot("09-draw");
        ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
        SystemClock.sleep(600);
        click(a, R.string.done);
        waitFor("signed copy", () -> Store.all(c).size() == before + 1);
        Doc s = Store.all(c).get(0);
        assertTrue(s.name, s.name.startsWith("Mahnung Muster"));
        Bitmap one = Img.load(doc().image(doc().pages.get(0)), 600), two = Img.load(s.image(s.pages.get(0)), 600);
        int blue = 0;
        for (int y = 0; y < two.getHeight(); y++) for (int x = 0; x < two.getWidth(); x++) {
            int q = two.getPixel(x, y);
            if (Color.blue(q) > Color.red(q) + 60) blue++;
        }
        assertTrue("signature in page: " + blue, blue > 60);
        assertEquals(one.getWidth(), two.getWidth());
        SystemClock.sleep(1200);
        shot("10-signed");
        // A signed copy has no PDF behind it; the sharp part comes from the page picture.
        Activity z = open(DocActivity.class, s);
        SystemClock.sleep(1200);
        PagesView v = (PagesView) find(z.getWindow().getDecorView(), x -> x instanceof PagesView);
        int[] at = new int[2];
        v.getLocationOnScreen(at);
        pinch(at[0] + v.getWidth() / 2f, at[1] + v.getHeight() / 2f, 90, 300);
        waitFor("sharp part", () -> v.sharp != null);
        shot("10b-signed-zoom");
        end(z);
    }

    @Test public void f_hide() throws Exception {
        int before = Store.all(c).size();
        Activity a = open(HideActivity.class, doc());
        SystemClock.sleep(2500);
        shot("11-hide");
        click(a, R.string.hide_make);
        waitFor("safe copy", () -> Store.all(c).size() == before + 1);
        Doc s = Store.all(c).get(0);
        assertFalse(s.text(), s.text().replace(" ", "").contains("0532"));
        assertTrue(s.text().contains("Mahnung"));
        Reader.page(s, s.pages.get(0));
        assertFalse("still readable: " + s.text(), s.text().replace(" ", "").contains("0532"));
        SystemClock.sleep(1200);
        shot("12-hidden");
    }

    @Test public void g_sizesAndPdf() throws Exception {
        Doc signed = null;
        for (Doc d : Store.all(c)) if (d.name.startsWith("Mahnung Muster,")) signed = d;
        assertNotNull(signed);
        Doc m = Store.create(c, "Groß / Test: 6 Seiten");
        for (int i = 0; i < 6; i++) Store.copyPages(signed, signed.copy(), m);
        Store.save(c, m);
        File full = Share.pdf(c, m, 0);
        long all = full.length();
        assertFalse(full.getName().contains("/") || full.getName().contains(":"));
        try (ParcelFileDescriptor fd = ParcelFileDescriptor.open(full, ParcelFileDescriptor.MODE_READ_ONLY); PdfRenderer r = new PdfRenderer(fd)) { assertEquals(6, r.getPageCount()); }
        File small = Share.pdf(c, m, 1_000_000);
        assertNotNull(small);
        android.util.Log.i("Paperklar", "sizes " + all + " -> " + small.length());
        assertTrue(small.length() <= 1_000_000);
        Doc back = Store.create(c, "x");
        Store.addPdf(c, back, Uri.fromFile(small));
        assertEquals(6, back.pages.size());
        Reader.page(back, back.pages.get(0));
        assertTrue(back.rows(back.pages.get(0), 0).size() > 8);
        Img.clearDir(back.dir);
        Activity a = open(PagesActivity.class, m);
        shot("13-pages");
        end(a);
        Activity d = ins.startActivitySync(new Intent(c, DocActivity.class).putExtra("doc", m.id).putExtra("do", HomeActivity.SIZE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        SystemClock.sleep(1500);
        shot("14-send");
        end(d);
        Store.delete(c, m);
    }

    @Test public void g_smartName() throws Exception {
        Doc d = Store.create(c, "Scan 22.12.2026");
        d.auto = true;
        Store.copyPages(doc(), doc().copy(), d);
        Store.save(c, d);
        Reader.lead(d, ok -> {});
        waitFor("name", () -> !d.auto);
        assertEquals("Muster Energie GmbH, Mahnung", d.name);
        ins.runOnMainSync(() -> {});
        Activity a = open(DocActivity.class, d);
        android.view.ViewGroup root = (android.view.ViewGroup) a.getWindow().getDecorView();
        View more = find(root, x -> a.getString(R.string.more).contentEquals(x.getContentDescription() == null ? "" : x.getContentDescription()));
        ins.runOnMainSync(more::performClick);
        shot("12b-menu");
        ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
        ins.runOnMainSync(() -> ((Base) a).ask(R.string.delete_q, R.string.delete_note, R.string.delete, () -> {}));
        shot("12c-dialog");
        ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
        end(a);
        Store.delete(c, d);
    }

    /** Printing opens Android's own print screen. */
    @Test public void g_y_print() throws Exception {
        Activity a = open(DocActivity.class, doc());
        SystemClock.sleep(1200);
        click(a, R.string.more);
        SystemClock.sleep(700);
        java.util.List<android.view.accessibility.AccessibilityNodeInfo> l = new java.util.ArrayList<>();
        for (android.view.accessibility.AccessibilityWindowInfo w : windows()) { android.view.accessibility.AccessibilityNodeInfo o = w.getRoot(); if (o != null) l.addAll(o.findAccessibilityNodeInfosByText(a.getString(R.string.m_print))); }
        assertFalse("print in menu", l.isEmpty());
        android.view.accessibility.AccessibilityNodeInfo n = l.get(0);
        while (n != null && !n.isClickable()) n = n.getParent();
        assertTrue(n != null && n.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK));
        waitFor("print screen", () -> { for (android.view.accessibility.AccessibilityWindowInfo w : windows()) { android.view.accessibility.AccessibilityNodeInfo o = w.getRoot(); if (o != null && String.valueOf(o.getPackageName()).contains("printspooler")) return true; } return false; });
        SystemClock.sleep(4000);
        shot("12d-print");
        ins.getUiAutomation().performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK);
        SystemClock.sleep(1000);
        end(a);
    }

    private List<android.view.accessibility.AccessibilityWindowInfo> windows() {
        android.accessibilityservice.AccessibilityServiceInfo i = ins.getUiAutomation().getServiceInfo();
        i.flags |= android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        ins.getUiAutomation().setServiceInfo(i);
        return ins.getUiAutomation().getWindows();
    }

    /** Two sizes chosen quickly after each other must not write into the same file. */
    @Test public void g_z_twoSizesAtOnce() throws Exception {
        Doc d = doc();
        java.util.concurrent.Future<File> a = App.POOL.submit(() -> Share.pdf(c, d, 0)), b = App.POOL.submit(() -> Share.pdf(c, d, 1_000_000));
        assertNotEquals(a.get().getPath(), b.get().getPath());
        for (File f : new File[]{a.get(), b.get()}) {
            assertEquals("Mahnung Muster.pdf", f.getName());
            Share.uri(c, f);
            try (android.os.ParcelFileDescriptor p = android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY); android.graphics.pdf.PdfRenderer r = new android.graphics.pdf.PdfRenderer(p)) { assertEquals(1, r.getPageCount()); }
        }
    }

    /** A date put on the page before its picture has arrived stays on the page. */
    @Test public void e_y_signBeforeLoaded() throws Exception {
        Activity a = open(SignActivity.class, doc());
        PlaceView v = (PlaceView) find(a.getWindow().getDecorView(), x -> x instanceof PlaceView);
        ins.runOnMainSync(() -> {
            v.show(null, new java.util.ArrayList<>());
            find(a.getWindow().getDecorView(), x -> a.getString(R.string.add_date).contentEquals(String.valueOf(x.getContentDescription())) && x.isClickable()).performClick();
            ((SignActivity) a).page(0);
        });
        waitFor("date on the page", () -> v.page != null && v.stamps.size() == 1);
        end(a);
    }

    @Test public void d_y_reminderDetails() {
        LocalDate d = LocalDate.of(2027, 1, 5);
        assertTrue(Reminders.possible(d, d.atTime(8, 0)));
        assertFalse(Reminders.possible(d, d.atTime(10, 0)));
        Reminders.Item i = new Reminders.Item();
        i.doc = "x"; i.title = "Muster Energie"; i.amount = "84.20"; i.day = d; i.before = 3;
        android.app.Notification open = Reminders.note(c, i);
        assertTrue(open.extras.getString("android.title").contains("Muster"));
        App.prefs(c).edit().putBoolean("lock", true).commit();
        android.app.Notification shut = Reminders.note(c, i);
        App.prefs(c).edit().putBoolean("lock", false).commit();
        assertFalse(shut.extras.getString("android.title").contains("Muster"));
        assertFalse(shut.extras.getString("android.text").contains("84"));
    }

    @Test public void m_z_memoryBack() throws Exception {
        Activity a = open(DocActivity.class, Store.all(c).get(0));
        waitFor("page in memory", () -> Img.kept() > 0);
        ins.runOnMainSync(() -> App.me.onTrimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN));
        assertEquals(0, Img.kept());
        end(a);
    }

    @Test public void h_replyAndQr() throws Exception {
        Activity a = open(ReplyActivity.class, null);
        shot("15-replies");
        end(a);
        Bitmap b = ReplyActivity.page("Alex Muster\nMusterweg 12\n80995 München", "Muster Energie GmbH\nMusterstraße 1\n80331 München", "München, " + de(LocalDate.now()),
            com.asuralabs.pdf.core.Templates.subject(com.asuralabs.pdf.core.Templates.Kind.CANCEL, "4711"), com.asuralabs.pdf.core.Templates.body(com.asuralabs.pdf.core.Templates.Kind.CANCEL, ""), "Alex Muster");
        File d = new File(c.getExternalFilesDir(null), "shots");
        d.mkdirs();
        try (OutputStream o = new FileOutputStream(new File(d, "16-reply-page.jpg"))) { Img.load(savedAs(b), 1100).compress(Bitmap.CompressFormat.JPEG, 80, o); }
        String code = GiroCode.build("Muster Energie GmbH", "DE89370400440532013000", new BigDecimal("84.20"), "4711 0815");
        Bitmap q = Qr.make(code, 600);
        int[] px = new int[600 * 600];
        q.getPixels(px, 0, 600, 0, 0, 600, 600);
        assertEquals(code, new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(600, 600, px)))).getText());
    }

    private File savedAs(Bitmap b) throws Exception { File f = new File(c.getCacheDir(), "t.jpg"); Img.save(b, f, 90); return f; }

    @Test public void i_backup() throws Exception {
        File z = new File(c.getCacheDir(), "b.zip");
        assertTrue(z.exists() || z.createNewFile());
        Backup.write(c, Uri.fromFile(z));
        int n = Store.all(c).size();
        String id = doc().id;
        Store.delete(c, doc());
        assertEquals(n - 1, Store.all(c).size());
        assertEquals(1, Backup.read(c, Uri.fromFile(z)));
        assertEquals(n, Store.all(c).size());
        assertNotNull(Store.get(c, id));
        assertEquals(DUE, doc().letter().deadline);
        assertEquals(-1, Backup.read(c, Uri.fromFile(letterPdf())));
    }

    @Test public void j_english() throws Exception {
        App.prefs(c).edit().putString("lang", "en").commit();
        Activity a = open(HomeActivity.class, null);
        shot("17-home-en");
        end(a);
        Activity l = open(LetterActivity.class, doc());
        SystemClock.sleep(1200);
        shot("18-letter-en");
        end(l);
        Activity s = open(SettingsActivity.class, null);
        shot("19-settings");
        end(s);
        App.prefs(c).edit().putString("lang", "si").commit();
    }

    @Test public void k_dark() throws Exception {
        App.prefs(c).edit().putString("look", "dark").commit();
        try {
            Activity a = open(HomeActivity.class, null);
            shot("20-dark-home");
            end(a);
            a = open(DocActivity.class, doc());
            SystemClock.sleep(800);
            shot("21-dark-document");
            Base b = (Base) a;
            ins.runOnMainSync(() -> b.ask(R.string.delete_q, R.string.delete_note, R.string.delete, () -> {}));
            shot("22-dark-dialog");
            ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
            end(a);
            a = ins.startActivitySync(new Intent(c, DocActivity.class).putExtra("doc", doc().id).putExtra("do", HomeActivity.SIZE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            SystemClock.sleep(1200);
            shot("23-dark-send");
            end(a);
            a = open(LetterActivity.class, doc());
            SystemClock.sleep(1500);
            shot("24-dark-letter");
            end(a);
            a = open(SignActivity.class, doc());
            SystemClock.sleep(1500);
            click(a, R.string.your_signs);
            shot("25-dark-sign");
            click(a, R.string.draw_new);
            shot("26-dark-draw");
            ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
            end(a);
            a = open(HideActivity.class, doc());
            SystemClock.sleep(2000);
            shot("27-dark-hide");
            end(a);
            a = open(PagesActivity.class, doc());
            shot("28-dark-pages");
            end(a);
            a = open(SettingsActivity.class, null);
            shot("29-dark-settings");
            end(a);
            a = open(ReplyActivity.class, null);
            click(a, R.string.r_cancel);
            shot("30-dark-form");
            end(a);
            a = open(WelcomeActivity.class, null);
            shot("31-dark-welcome");
            end(a);
        } finally {
            App.prefs(c).edit().putString("look", "phone").commit();
        }
    }

    @Test public void l_terms() throws Exception {
        Activity a = open(SettingsActivity.class, null);
        scrollDown(a);
        shot("32-settings-below");
        ins.runOnMainSync(() -> Legal.terms((Base) a));
        shot("33-terms");
        ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
        ins.runOnMainSync(() -> Legal.translation((Base) a));
        shot("34-translation-note");
        ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
        end(a);
        App.prefs(c).edit().putBoolean("terms", false).commit();
        Activity h = open(HomeActivity.class, null);
        shot("35-ask-once");
        end(h);
        App.prefs(c).edit().putBoolean("terms", true).commit();
    }

    /** Pictures for the store: a tidy list, no notification in the way. */
    @Test public void m_storePictures() throws Exception {
        c.getSystemService(NotificationManager.class).cancelAll();
        Doc main = doc();
        for (Doc d : Store.all(c)) if (d != main) Store.delete(c, d);
        String[][] more = {{"Hausverwaltung Beispiel, Nebenkostenabrechnung", "Nebenkostenabrechnung, €312.40"}, {"Hochschule Beispiel, Rückmeldung", "Rückmeldung, €146.50"}, {"Beispiel GmbH, Entgeltabrechnung", "Entgeltabrechnung"}};
        for (int i = more.length - 1; i >= 0; i--) {
            Doc d = Store.copyOf(c, main, main.copy(), more[i][0]);
            d.brief = more[i][1];
            Store.save(c, d);
        }
        main.name = "Muster Energie GmbH, Mahnung";
        Store.save(c, main);
        for (String lang : new String[]{"en", "si"}) {
            App.prefs(c).edit().putString("lang", lang).commit();
            Activity a = open(HomeActivity.class, null);
            shot("store-" + lang + "-home");
            end(a);
            a = open(LetterActivity.class, main);
            SystemClock.sleep(1500);
            shot("store-" + lang + "-letter");
            end(a);
            a = open(SignActivity.class, main);
            SystemClock.sleep(1500);
            click(a, R.string.your_signs);
            shot("store-" + lang + "-sign");
            end(a);
            a = open(HideActivity.class, main);
            SystemClock.sleep(2000);
            shot("store-" + lang + "-hide");
            end(a);
            a = ins.startActivitySync(new Intent(c, DocActivity.class).putExtra("doc", main.id).putExtra("do", HomeActivity.SIZE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            SystemClock.sleep(1500);
            shot("store-" + lang + "-send");
            end(a);
            App.prefs(c).edit().putString("look", "dark").commit();
            a = open(LetterActivity.class, main);
            SystemClock.sleep(1500);
            shot("store-" + lang + "-dark");
            end(a);
            App.prefs(c).edit().putString("look", "phone").commit();
        }
        App.prefs(c).edit().putString("lang", "si").commit();
    }
}
