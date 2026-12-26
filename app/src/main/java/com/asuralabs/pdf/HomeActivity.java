package com.asuralabs.pdf;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeActivity extends Base {
    static final int OPEN = 0, LETTER = 1, SIGN = 2, HIDE = 3, SIZE = 4, TEXT = 5, IDCARD = 6;
    private int next = OPEN;
    private LinearLayout list, soon;
    private TextView listTitle;
    private EditText search;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) next = b.getInt("next");
        build();
        if (b == null) incoming(getIntent());
        if (!App.prefs(this).getBoolean("welcomed", false)) {
            if (Store.all(this).isEmpty() && Intent.ACTION_MAIN.equals(getIntent().getAction())) startActivity(new Intent(this, WelcomeActivity.class));
            else App.prefs(this).edit().putBoolean("welcomed", true).apply();
        }
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("next", next); }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); incoming(i); }

    @Override protected void onResume() {
        super.onResume();
        if (stale()) return;
        if (App.unlocked && App.prefs(this).getBoolean("welcomed", false)) terms();
        fill();
    }

    private boolean asked;

    private void terms() {
        if (asked) return;
        asked = true;
        Legal.askOnce(this);
    }

    private void build() {
        LinearLayout c = Ui.col(this);
        c.setPadding(dp(20), dp(16), dp(20), dp(24));

        LinearLayout top = Ui.row(this);
        TextView name = Ui.text(this, getString(R.string.app_name), 28, 800, Ui.INK);
        name.setAccessibilityHeading(true);
        top.addView(name, Ui.share(-2));
        top.addView(Ui.iconButton(this, R.drawable.ic_gear, getString(R.string.settings), Ui.SOFT, v -> startActivity(new Intent(this, SettingsActivity.class))));
        c.addView(top);

        LinearLayout hero = Ui.row(this);
        hero.setPadding(dp(22), dp(20), dp(20), dp(20));
        hero.setBackground(Ui.tap(this, Ui.DEEP, 20));
        LinearLayout words = Ui.col(this);
        TextView big = Ui.text(this, getString(R.string.scan_title), 24, 700, Ui.ON);
        words.addView(big);
        TextView go = Ui.text(this, getString(R.string.open_camera), 15, 700, Ui.BLACK);
        go.setPadding(dp(18), dp(11), dp(18), dp(11));
        go.setBackground(Ui.box(this, Ui.YELLOW, 10));
        words.addView(go, Ui.lp(-2, -2, 0, dp(26), 0, 0));
        hero.addView(words, Ui.share(-2));
        ImageView art = new ImageView(this);
        art.setImageResource(R.drawable.scan_art);
        hero.addView(art);
        hero.setContentDescription(getString(R.string.scan_title).replace('\n', ' '));
        hero.setAccessibilityDelegate(Ui.asButton());
        hero.setOnClickListener(v -> { next = OPEN; Scan.start(this, 0); });
        c.addView(hero, Ui.wide(this, 18));
        c.addView(Ui.button(this, R.drawable.ic_pdf, getString(R.string.open_pdf), Ui.SOFT, v -> { next = OPEN; Scan.pdf(this); }), Ui.wide(this, 10));

        soon = Ui.col(this);
        c.addView(soon);

        c.addView(heading(R.string.tools), Ui.wide(this, 24));
        int[][] tools = {
            {R.drawable.ic_letter, R.string.t_letter, LETTER}, {R.drawable.ic_sign, R.string.t_sign, SIGN}, {R.drawable.ic_hide, R.string.t_hide, HIDE}, {R.drawable.ic_size, R.string.t_size, SIZE},
            {R.drawable.ic_merge, R.string.t_merge, -1}, {R.drawable.ic_photo, R.string.t_photo, -2}, {R.drawable.ic_reply, R.string.t_reply, -3}, {R.drawable.ic_idcard, R.string.t_id, -4}};
        LinearLayout card = Ui.col(this);
        card.setPadding(dp(6), dp(10), dp(6), dp(8));
        card.setBackground(Ui.box(this, Ui.CARD, 18));
        LinearLayout row = null;
        for (int i = 0; i < tools.length; i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(this);
                row.setBaselineAligned(false);
                card.addView(row);
            }
            int act = tools[i][2];
            LinearLayout t = Ui.col(this);
            t.setGravity(Gravity.CENTER_HORIZONTAL);
            t.setPadding(dp(3), dp(8), dp(3), dp(8));
            t.setBackground(Ui.tap(this, Ui.CARD, 12));
            ImageView ic = Ui.icon(this, tools[i][0], Ui.LINK, 48);
            ic.setPadding(dp(12), dp(12), dp(12), dp(12));
            ic.setBackground(Ui.box(this, Ui.GROUND, 15));
            t.addView(ic);
            TextView l = Ui.text(this, getString(tools[i][1]), 12.5f, 600, Ui.INK);
            l.setGravity(Gravity.CENTER);
            l.setMaxLines(2);
            Ui.fit(l);
            t.addView(l, Ui.wide(this, 7));
            t.setContentDescription(getString(tools[i][1]));
            t.setAccessibilityDelegate(Ui.asButton());
            t.setOnClickListener(v -> tool(act));
            row.addView(t, Ui.share(-1));
        }
        c.addView(card, Ui.wide(this, 10));

        listTitle = heading(R.string.recent);
        c.addView(listTitle, Ui.wide(this, 24));
        search = Ui.field(this, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setHint(R.string.search);
        search.setSingleLine(true);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int d) {}
            @Override public void afterTextChanged(Editable s) { App.UI.removeCallbacks(again); App.UI.postDelayed(again, 180); }
        });
        c.addView(search, Ui.wide(this, 10));
        list = Ui.col(this);
        c.addView(list, Ui.wide(this, 4));

        LinearLayout foot = Ui.row(this);
        foot.addView(Ui.icon(this, R.drawable.ic_lock, Ui.GRAY, 17));
        foot.addView(Ui.text(this, getString(R.string.stay_here), 13, 400, Ui.GRAY), Ui.lp(-2, -2, dp(8), 0, 0, 0));
        c.addView(foot, Ui.wide(this, 22));

        ScrollView s = new ScrollView(this);
        s.addView(c);
        root.addView(s, Ui.full());
    }

    private TextView heading(int s) {
        TextView t = Ui.text(this, getString(s), 16, 700, Ui.INK);
        t.setAccessibilityHeading(true);
        return t;
    }

    private void fill() {
        String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Doc> docs = Store.all(this);
        Ui.gone(search, docs.size() < 4 && q.isEmpty());
        if (q.isEmpty()) { show(docs, q); return; }
        work(() -> {
            List<Doc> hit = new ArrayList<>();
            for (Doc d : docs) if (d.contains(q)) hit.add(d);
            return hit;
        }, hit -> { if (q.equals(search.getText().toString().trim().toLowerCase(Locale.ROOT))) show(hit, q); });
    }

    private final Runnable again = this::fill;

    /** Several documents may finish reading at once; the list is drawn one time for all of them. */
    private void again() { App.UI.removeCallbacks(again); App.UI.postDelayed(again, 250); }

    private void show(List<Doc> docs, String q) {
        if (!alive()) return;
        list.removeAllViews();
        if (docs.isEmpty() && q.isEmpty()) {
            LinearLayout e = Ui.row(this);
            e.setPadding(dp(16), dp(16), dp(16), dp(16));
            e.setBackground(Ui.ring(this, Ui.GROUND, 16, 1, Ui.EDGE));
            e.addView(Ui.icon(this, R.drawable.ic_pdf, Ui.GRAY, 30));
            LinearLayout t = Ui.col(this);
            t.addView(Ui.text(this, getString(R.string.no_docs_title), 15, 600, Ui.INK));
            t.addView(Ui.text(this, getString(R.string.no_docs), 13, 400, Ui.GRAY), Ui.wide(this, 2));
            LinearLayout.LayoutParams p = Ui.share(-2);
            p.leftMargin = dp(14);
            e.addView(t, p);
            list.addView(e, Ui.wide(this, 8));
        } else if (docs.isEmpty()) list.addView(Ui.text(this, getString(R.string.nothing_found), 15, 400, Ui.GRAY), Ui.wide(this, 10));
        for (int i = 0; i < Math.min(60, docs.size()); i++) {
            Doc d = docs.get(i);
            list.addView(item(d, v -> open(DocActivity.class, d)));
            if (d.brief == null) Reader.lead(d, ok -> { if (alive() && ok && d.brief != null && search.getText().length() == 0) again(); });
        }
        soon.removeAllViews();
        List<Reminders.Item> l = Reminders.all(this);
        l.removeIf(i -> i.left() < 0 || Store.get(this, i.doc) == null);
        if (l.isEmpty()) return;
        soon.addView(heading(R.string.upcoming), Ui.wide(this, 22));
        for (int i = 0; i < Math.min(3, l.size()); i++) {
            Reminders.Item x = l.get(i);
            LinearLayout r = Ui.row(this);
            r.setPadding(dp(14), dp(11), dp(14), dp(11));
            r.setBackground(Ui.tap(this, i == 0 ? Ui.YELLOW : Ui.CARD, 14));
            int on = i == 0 ? Ui.BLACK : Ui.INK;
            LinearLayout t = Ui.col(this);
            t.addView(Ui.line(Ui.text(this, x.title, 15, 600, on)));
            t.addView(Ui.text(this, Dates.show(this, x.day) + (x.amount.isEmpty() ? "" : ", " + x.amount), 13, 500, i == 0 ? Ui.BLACK : Ui.GRAY));
            r.addView(t, Ui.share(-2));
            r.addView(Ui.text(this, Dates.left(this, x.day), 14, 700, on), Ui.lp(-2, -2, dp(10), 0, 0, 0));
            r.setOnClickListener(v -> open(LetterActivity.class, Store.get(this, x.doc)));
            soon.addView(r, Ui.wide(this, 8));
        }
    }

    private View item(Doc d, View.OnClickListener l) {
        LinearLayout r = Ui.row(this);
        r.setPadding(0, dp(9), 0, dp(9));
        ImageView th = new ImageView(this);
        th.setScaleType(ImageView.ScaleType.CENTER_CROP);
        th.setBackground(Ui.ring(this, Ui.PAPER, 3, 1, Ui.EDGE));
        th.setPadding(1, 1, 1, 1);
        r.addView(th, Ui.lp(dp(36), dp(46), 0, 0, dp(14), 0));
        Img.into(th, d.image(d.copy().get(0)), 200);
        LinearLayout t = Ui.col(this);
        t.addView(Ui.line(Ui.text(this, d.name, 15, 600, Ui.INK)));
        t.addView(Ui.text(this, (d.brief == null || d.brief.isEmpty() ? pages(this, d.copy().size()) : d.brief) + ", " + Dates.show(this, d.day()), 13, 400, Ui.GRAY));
        r.addView(t, Ui.share(-2));
        r.setBackground(Ui.tap(this, Ui.GROUND, 8));
        r.setAccessibilityDelegate(Ui.asButton());
        r.setOnClickListener(l);
        return r;
    }

    private void tool(int act) {
        if (act == -1) { merge(); return; }
        if (act == -2) { next = OPEN; Scan.photos(this); return; }
        if (act == -3) { startActivity(new Intent(this, ReplyActivity.class)); return; }
        if (act == -4) { next = IDCARD; Scan.start(this, 2); return; }
        next = act;
        LinearLayout c = Ui.col(this);
        c.setPadding(dp(20), dp(8), dp(20), dp(8));
        ScrollView s = new ScrollView(this);
        s.addView(c);
        AlertDialog dlg = new AlertDialog.Builder(this).setTitle(R.string.pick_doc).setView(s).create();
        c.addView(Ui.button(this, 0, getString(R.string.new_scan), Ui.GREEN, v -> { dlg.dismiss(); Scan.start(this, 0); }), Ui.wide(this, 6));
        c.addView(Ui.button(this, 0, getString(R.string.open_pdf), Ui.SOFT, v -> { dlg.dismiss(); Scan.pdf(this); }), Ui.wide(this, 8));
        List<Doc> docs = Store.all(this);
        for (int i = 0; i < Math.min(20, docs.size()); i++) {
            Doc d = docs.get(i);
            c.addView(item(d, v -> { dlg.dismiss(); go(d); }), Ui.wide(this, i == 0 ? 8 : 0));
        }
        dlg.show();
    }

    private void go(Doc d) {
        int n = next;
        next = OPEN;
        if (n == LETTER) open(LetterActivity.class, d);
        else if (n == SIGN) open(SignActivity.class, d);
        else if (n == HIDE) open(HideActivity.class, d);
        else startActivity(new Intent(this, DocActivity.class).putExtra("doc", d.id).putExtra("do", n));
    }

    private void merge() {
        List<Doc> docs = Store.all(this);
        if (docs.size() < 2) { say(R.string.merge_need); return; }
        String[] names = new String[docs.size()];
        for (int i = 0; i < names.length; i++) names[i] = docs.get(i).name;
        List<Doc> order = new ArrayList<>();
        new AlertDialog.Builder(this).setTitle(R.string.pick_merge).setNegativeButton(R.string.cancel, null)
            .setMultiChoiceItems(names, null, (d, i, on) -> { if (on) order.add(docs.get(i)); else order.remove(docs.get(i)); })
            .setPositiveButton(R.string.t_merge, (d, w) -> {
                if (order.size() < 2) { say(R.string.merge_need); return; }
                busy(R.string.working);
                work(() -> {
                    Doc n = Store.create(this, getString(R.string.doc_merged, Dates.stamp()));
                    for (Doc x : order) Store.copyPages(x, x.copy(), n);
                    Store.save(this, n);
                    return n;
                }, n -> { idle(); open(DocActivity.class, n); });
            }).show();
    }

    @SuppressWarnings("deprecation")
    private void incoming(Intent i) {
        String a = i.getAction();
        // Opened again from the list of recent apps: the file was already taken in.
        if (a == null || (i.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return;
        List<Uri> u = new ArrayList<>();
        if (a.equals(Intent.ACTION_VIEW) && i.getData() != null) u.add(i.getData());
        if (a.equals(Intent.ACTION_SEND)) { Uri x = i.getParcelableExtra(Intent.EXTRA_STREAM); if (x != null) u.add(x); }
        if (a.equals(Intent.ACTION_SEND_MULTIPLE)) { List<Uri> x = i.getParcelableArrayListExtra(Intent.EXTRA_STREAM); if (x != null) u.addAll(x); }
        u.removeIf(x -> x == null || !"content".equals(x.getScheme()));
        if (u.isEmpty()) return;
        next = OPEN;
        String type = getContentResolver().getType(u.get(0));
        if (type == null) type = i.getType();
        load(u, type != null && type.startsWith("image/") ? Scan.PHOTOS : Scan.PDF);
    }

    @Override void result(int req, int res, Intent d) {
        List<Uri> u = Scan.uris(req, res, d);
        if (!u.isEmpty()) load(u, req);
    }

    private void load(List<Uri> uris, int kind) {
        busy(R.string.opening);
        boolean card = next == IDCARD;
        Reader.prepare();
        work(() -> {
            String stamp = Dates.stamp(), name = getString(card ? R.string.doc_id : kind == Scan.PHOTOS ? R.string.doc_photo : R.string.doc_scan, stamp);
            boolean auto = !card;
            if (kind == Scan.PDF) { String n = fileName(uris.get(0)); if (n != null) { name = n; auto = false; } }
            Doc doc = Store.create(this, name);
            doc.auto = auto;
            try {
                if (card) { Bitmap b = twoSides(uris); Store.addPage(doc, b); b.recycle(); }
                else for (int i = 0; i < uris.size(); i++) {
                    if (kind == Scan.PDF) Store.addPdf(this, doc, uris.get(i), (n, all) -> step(R.string.opening, n, all));
                    else { Store.addPhoto(this, doc, uris.get(i)); step(R.string.opening, i + 1, uris.size()); }
                }
                if (uris.size() > 1) doc.original().delete();
                Store.save(this, doc);
            } catch (Exception | OutOfMemoryError e) {
                Img.clearDir(doc.dir);
                throw e;
            }
            return doc;
        }, doc -> { idle(); fill(); go(doc); }, e -> {
            idle();
            if (e instanceof SecurityException) say(R.string.err_password);
            else if (getFilesDir().getUsableSpace() < 20_000_000L) say(R.string.err_space);
            else say(R.string.err_open);
        });
    }

    /** Front and back of a card on one A4 page. */
    private Bitmap twoSides(List<Uri> uris) throws java.io.IOException {
        int w = 1626, h = 2300, cw = 1050;
        Bitmap page = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(page);
        c.drawColor(Color.WHITE);
        for (int i = 0; i < Math.min(2, uris.size()); i++) {
            Bitmap b = Img.load(this, uris.get(i), 1600);
            if (b.getHeight() > b.getWidth()) b = Img.turn(b, 270);
            int ch = Math.min(900, Math.round(cw * b.getHeight() / (float) b.getWidth())), top = 200 + i * 1000;
            c.drawBitmap(b, null, new Rect((w - cw) / 2, top, (w + cw) / 2, top + ch), new Paint(Paint.FILTER_BITMAP_FLAG));
            b.recycle();
        }
        return page;
    }

    private String fileName(Uri u) {
        try (Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && c.getString(0) != null) {
                String n = c.getString(0).replaceAll("(?i)\\.pdf$", "").trim();
                return n.isEmpty() ? null : n.length() > 80 ? n.substring(0, 80) : n;
            }
        } catch (RuntimeException e) {
            android.util.Log.w("Paperklar", "name", e);
        }
        return null;
    }
}
