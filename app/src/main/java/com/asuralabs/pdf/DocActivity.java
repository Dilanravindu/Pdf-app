package com.asuralabs.pdf;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/** One document with its pages and the three things people do with it: understand, sign, send. */
public class DocActivity extends Base {
    private static final int SAVE_TO = 20;
    private Doc doc;
    private TextView info;
    private List<String> pages;
    private BaseAdapter adapter;
    private File ready;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        doc = doc();
        if (doc == null) return;
        pages = doc.copy();
        LinearLayout c = Ui.col(this);
        LinearLayout h = header(doc.name);
        h.addView(Ui.iconButton(this, R.drawable.ic_more, getString(R.string.more), 0, this::menu));
        c.addView(h);
        info = Ui.text(this, "", 13, 400, Ui.GRAY);
        c.addView(info, Ui.lp(-1, -2, dp(22), 0, dp(20), dp(8)));

        ListView l = new ListView(this);
        l.setDivider(null);
        l.setClipToPadding(false);
        l.setPadding(dp(20), dp(4), dp(20), dp(16));
        l.setSelector(android.R.color.transparent);
        adapter = new BaseAdapter() {
            @Override public int getCount() { return pages.size(); }
            @Override public Object getItem(int i) { return pages.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View v, ViewGroup p) {
                FrameLayout f = v == null ? new FrameLayout(DocActivity.this) : (FrameLayout) v;
                if (v == null) {
                    ImageView im = new ImageView(DocActivity.this);
                    im.setBackgroundColor(Ui.PAPER);
                    im.setScaleType(ImageView.ScaleType.FIT_XY);
                    f.addView(im);
                    TextView n = Ui.text(DocActivity.this, "", 12, 600, Ui.ON);
                    n.setPadding(dp(9), dp(4), dp(9), dp(4));
                    n.setBackground(Ui.box(DocActivity.this, 0xB310201C, 9));
                    FrameLayout.LayoutParams q = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
                    q.setMargins(0, 0, dp(10), dp(10));
                    f.addView(n, q);
                    f.setPadding(0, 0, 0, dp(12));
                }
                File img = doc.image(pages.get(i));
                int[] s = Img.size(img);
                int w = p.getWidth() - p.getPaddingLeft() - p.getPaddingRight();
                ImageView im = (ImageView) f.getChildAt(0);
                im.setLayoutParams(new FrameLayout.LayoutParams(-1, Math.round(w * (float) s[1] / s[0])));
                im.setContentDescription(getString(R.string.page_of, i + 1, pages.size()));
                TextView n = (TextView) f.getChildAt(1);
                n.setText((i + 1) + " / " + pages.size());
                Ui.gone(n, pages.size() < 2);
                Img.into(im, img, 1400);
                return f;
            }
        };
        l.setAdapter(adapter);
        l.setOnItemClickListener((p, v, i, id) -> startActivity(new Intent(this, ZoomActivity.class).putExtra("doc", doc.id).putExtra("page", i)));
        c.addView(l, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bar = Ui.row(this);
        bar.setPadding(dp(16), dp(12), dp(16), dp(14));
        bar.setBackgroundColor(Ui.CARD);
        LinearLayout.LayoutParams a = Ui.share(dp(76)), m = Ui.share(dp(76)), z = Ui.share(dp(76));
        a.weight = 1.3f;
        m.leftMargin = z.leftMargin = dp(10);
        bar.addView(Ui.tile(this, R.drawable.ic_letter, getString(R.string.b_understand), Ui.GREEN, Ui.ON, true, v -> open(LetterActivity.class, doc)), a);
        bar.addView(Ui.tile(this, R.drawable.ic_sign, getString(R.string.b_sign), Ui.SOFT, Ui.INK, true, v -> open(SignActivity.class, doc)), m);
        bar.addView(Ui.tile(this, R.drawable.ic_send, getString(R.string.b_send), Ui.SOFT, Ui.INK, true, v -> send()), z);
        c.addView(bar);
        root.addView(c, Ui.full());

        int act = getIntent().getIntExtra("do", 0);
        if (b == null && act == HomeActivity.SIZE) root.post(this::send);
        if (b == null && act == HomeActivity.TEXT) read(this::text);
    }

    @Override protected void onResume() {
        super.onResume();
        if (doc == null || isFinishing() || stale()) return;
        if (Store.get(this, doc.id) == null) { finish(); return; }
        pages = doc.copy();
        adapter.notifyDataSetChanged();
        boolean done = doc.allRead();
        info.setText(done ? line() : pages(this, pages.size()) + ", " + getString(R.string.reading));
        if (doc.brief == null) Reader.lead(doc, ok -> { if (alive()) { title(doc.name); info.setText(line() + (doc.allRead() ? "" : ", " + getString(R.string.reading))); } });
        if (!done) Reader.all(doc, false, ok -> { if (alive()) info.setText(line()); });
    }

    private String line() {
        String n = pages(this, doc.copy().size());
        return doc.brief == null || doc.brief.isEmpty() ? n : doc.brief + ", " + n;
    }

    private void menu(View v) {
        PopupMenu p = new PopupMenu(this, v, Gravity.END);
        int[] items = {R.string.m_text, R.string.m_hide, R.string.m_pages, R.string.m_add, R.string.m_photo, R.string.m_rename, R.string.m_print, R.string.delete};
        for (int i : items) p.getMenu().add(0, i, 0, i);
        p.setOnMenuItemClickListener(m -> {
            int i = m.getItemId();
            if (i == R.string.m_text) read(this::text);
            else if (i == R.string.m_hide) open(HideActivity.class, doc);
            else if (i == R.string.m_pages) open(PagesActivity.class, doc);
            else if (i == R.string.m_add) Scan.start(this, 0);
            else if (i == R.string.m_photo) Scan.photos(this);
            else if (i == R.string.m_rename) rename();
            else if (i == R.string.m_print) print();
            else ask(R.string.delete_q, R.string.delete_note, R.string.delete, () -> { Store.delete(this, doc); finish(); });
            return true;
        });
        p.show();
    }

    private void rename() {
        EditText e = Ui.field(this, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setText(doc.name);
        e.setSelectAllOnFocus(true);
        FrameLayout f = new FrameLayout(this);
        f.setPadding(dp(22), dp(10), dp(22), 0);
        f.addView(e);
        new AlertDialog.Builder(this).setTitle(R.string.m_rename).setView(f).setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.save, (d, w) -> {
            String n = e.getText().toString().trim();
            if (n.isEmpty()) return;
            doc.name = n;
            doc.auto = false;
            title(n);
            work(() -> { Store.save(this, doc); return true; }, x -> {});
        }).show();
    }

    private void read(Runnable then) {
        if (doc.allRead()) { then.run(); return; }
        busy(R.string.reading);
        Reader.all(doc, true, ok -> { if (alive()) { idle(); then.run(); } });
    }

    private void text() {
        work(doc::text, s -> {
            if (s.isEmpty()) { say(R.string.no_text); return; }
            TextView t = Ui.text(this, s, 15, 400, Ui.INK);
            t.setTextIsSelectable(true);
            t.setPadding(dp(22), dp(10), dp(22), dp(10));
            ScrollView v = new ScrollView(this);
            v.addView(t);
            new AlertDialog.Builder(this).setTitle(R.string.whole_text).setView(v).setNegativeButton(R.string.done, null)
                .setPositiveButton(R.string.copy_all, (d, w) -> {
                    getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(doc.name, s));
                    say(R.string.copied);
                }).show();
        });
    }

    /** Sheet from the bottom: choose a size, then where it goes. */
    private void send() {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout c = Ui.col(this);
        c.setPadding(dp(20), dp(10), dp(20), dp(20));
        c.setBackground(Ui.box(this, Ui.CARD, 22));
        View grip = new View(this);
        grip.setBackground(Ui.box(this, Ui.EDGE, 3));
        LinearLayout.LayoutParams gp = Ui.lp(dp(38), dp(5), 0, 0, 0, dp(14));
        gp.gravity = Gravity.CENTER_HORIZONTAL;
        c.addView(grip, gp);
        c.addView(Ui.line(Ui.text(this, doc.name, 18, 700, Ui.INK)));
        TextView state = Ui.text(this, getString(R.string.working), 14, 400, Ui.GRAY);
        c.addView(state, Ui.wide(this, 2));
        LinearLayout go = Ui.col(this);
        long[] sizes = {0, 5, 2, 1};
        LinearLayout chips = new LinearLayout(this);
        TextView[] chip = new TextView[4];
        int[] turn = {0};
        for (int i = 0; i < 4; i++) {
            int k = i;
            chip[i] = Ui.text(this, i == 0 ? getString(R.string.size_full) : getString(R.string.size_mb, (int) sizes[i]), 13, 600, Ui.INK);
            chip[i].setGravity(Gravity.CENTER);
            chip[i].setAccessibilityDelegate(Ui.asButton());
            LinearLayout.LayoutParams p = Ui.share(dp(50));
            if (i > 0) p.leftMargin = dp(7);
            chips.addView(chip[i], p);
            chip[i].setOnClickListener(v -> {
                int mine = ++turn[0];
                for (int j = 0; j < 4; j++) {
                    chip[j].setBackground(Ui.tap(this, j == k ? Ui.INK : Ui.GROUND, 11));
                    chip[j].setTextColor(j == k ? Ui.CARD : Ui.INK);
                    chip[j].setSelected(j == k);
                }
                ready = null;
                go.setAlpha(0.35f);
                state.setText(R.string.working);
                work(() -> Share.pdf(this, doc, sizes[k] * 1_000_000L), f -> {
                    if (mine != turn[0]) return;
                    ready = f;
                    go.setAlpha(f == null ? 0.35f : 1);
                    state.setText(f == null ? getString(R.string.size_fail) : getString(R.string.size_ready, size(f.length())));
                }, e -> { state.setText(R.string.err_any); });
            });
        }
        c.addView(Ui.text(this, getString(R.string.send_size), 14, 600, Ui.INK), Ui.wide(this, 16));
        c.addView(chips, Ui.wide(this, 8));
        go.addView(Ui.button(this, R.drawable.ic_chat, "WhatsApp", Ui.GREEN, v -> { if (ready != null) Share.whatsapp(this, ready); }), Ui.wide(this, 18));
        go.addView(Ui.button(this, R.drawable.ic_mail, getString(R.string.email), Ui.GREEN, v -> { if (ready != null) Share.email(this, ready); }), Ui.wide(this, 9));
        LinearLayout two = new LinearLayout(this);
        two.addView(Ui.button(this, R.drawable.ic_share, getString(R.string.other_apps), Ui.SOFT, v -> { if (ready != null) Share.any(this, ready, "application/pdf"); }), Ui.share(-1));
        LinearLayout.LayoutParams p = Ui.share(-1);
        p.leftMargin = dp(9);
        two.addView(Ui.button(this, R.drawable.ic_save, getString(R.string.m_save), Ui.SOFT, v -> { if (ready != null) save(ready); }), p);
        go.addView(two, Ui.wide(this, 9));
        c.addView(go);
        ScrollView s = new ScrollView(this);
        s.addView(c);
        d.setContentView(s);
        d.getWindow().setWindowAnimations(R.style.Sheet);
        d.show();
        Window w = d.getWindow();
        w.setBackgroundDrawableResource(android.R.color.transparent);
        w.setGravity(Gravity.BOTTOM);
        w.setLayout(-1, -2);
        chip[0].performClick();
    }

    private static String size(long n) {
        return n < 1_000_000 ? Math.max(1, Math.round(n / 1000f)) + " KB" : String.format(java.util.Locale.US, "%.1f MB", n / 1_000_000f);
    }

    private void save(File f) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf").putExtra(Intent.EXTRA_TITLE, f.getName());
        startActivityForResult(i, SAVE_TO);
    }

    @Override void result(int req, int res, Intent d) {
        if (doc == null) return;
        if (req == SAVE_TO) {
            if (res != RESULT_OK || d == null || d.getData() == null) return;
            Uri to = d.getData();
            File f = ready;
            work(() -> {
                File src = f != null && f.exists() ? f : Share.pdf(this, doc, 0);
                try (InputStream in = new FileInputStream(src); OutputStream out = getContentResolver().openOutputStream(to)) { Img.copy(in, out); }
                return true;
            }, x -> say(R.string.saved));
            return;
        }
        List<Uri> u = Scan.uris(req, res, d);
        if (u.isEmpty()) return;
        busy(R.string.opening);
        work(() -> {
            for (Uri x : u) Store.addPhoto(this, doc, x);
            Store.changed(this, doc);
            return true;
        }, x -> { idle(); onResume(); });
    }

    private void print() {
        busy(R.string.working);
        work(() -> Share.pdf(this, doc, 0), f -> {
            idle();
            getSystemService(PrintManager.class).print(doc.name, new PrintDocumentAdapter() {
                @Override public void onLayout(PrintAttributes a, PrintAttributes b, CancellationSignal s, LayoutResultCallback cb, Bundle x) {
                    if (s.isCanceled()) { cb.onLayoutCancelled(); return; }
                    cb.onLayoutFinished(new PrintDocumentInfo.Builder(f.getName()).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(doc.copy().size()).build(), !b.equals(a));
                }
                @Override public void onWrite(PageRange[] p, ParcelFileDescriptor to, CancellationSignal s, WriteResultCallback cb) {
                    try (InputStream in = new FileInputStream(f); OutputStream out = new FileOutputStream(to.getFileDescriptor())) {
                        Img.copy(in, out);
                        cb.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});
                    } catch (java.io.IOException e) {
                        cb.onWriteFailed(null);
                    }
                }
            }, new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
        });
    }
}
