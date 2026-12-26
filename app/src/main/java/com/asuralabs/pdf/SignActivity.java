package com.asuralabs.pdf;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Puts a saved signature, a date or words on the pages and saves a signed copy. */
public class SignActivity extends Base {
    private static final int BLUE = 0xFF1B3FA0;
    private Doc doc;
    private List<String> pages;
    private final List<List<PlaceView.Stamp>> stamps = new ArrayList<>();
    private int at;
    private int ink = BLUE;
    private PlaceView view;
    private LinearLayout signs, inks, done;
    private View prev, next;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        doc = doc();
        if (doc == null) return;
        pages = doc.copy();
        for (String ignored : pages) stamps.add(new ArrayList<>());
        ground(Ui.SOFT);
        LinearLayout c = Ui.col(this);
        LinearLayout h = header("");
        prev = Ui.iconButton(this, R.drawable.ic_left, getString(R.string.prev_page), 0, v -> page(at - 1));
        next = Ui.iconButton(this, R.drawable.ic_right, getString(R.string.next_page), 0, v -> page(at + 1));
        h.addView(prev);
        h.addView(next);
        c.addView(h);
        view = new PlaceView(this, this::state);
        view.setContentDescription(getString(R.string.sign_help));
        c.addView(view, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout p = Ui.col(this);
        p.setPadding(dp(20), dp(12), dp(20), dp(16));
        p.setBackground(Ui.box(this, Ui.CARD, 22));
        LinearLayout t = Ui.row(this);
        t.addView(Ui.text(this, getString(R.string.your_signs), 16, 700, Ui.INK), Ui.share(-2));
        inks = new LinearLayout(this);
        t.addView(inks);
        p.addView(t);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        signs = Ui.row(this);
        hs.addView(signs);
        p.addView(hs, Ui.wide(this, 6));
        TextView help = Ui.text(this, getString(R.string.sign_help), 13, 400, Ui.GRAY);
        p.addView(help, Ui.wide(this, 9));
        TextView law = Ui.text(this, getString(R.string.law_short), 13, 600, Ui.LINK);
        law.setPadding(0, dp(8), 0, dp(6));
        law.setAccessibilityDelegate(Ui.asButton());
        law.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle(R.string.law_title).setMessage(R.string.sign_law).setPositiveButton(R.string.ok, null).show());
        p.addView(law);
        done = Ui.button(this, 0, getString(R.string.done), Ui.GREEN, v -> finishSign());
        p.addView(done, Ui.wide(this, 6));
        c.addView(p);
        root.addView(c, Ui.full());
        inkButtons();
        fill();
        page(Math.max(0, pages.size() - 1));
    }

    private void state() {
        boolean any = false;
        for (List<PlaceView.Stamp> s : stamps) any |= !s.isEmpty();
        done.setEnabled(any);
        done.setAlpha(any ? 1 : 0.4f);
    }

    void page(int i) {
        if (i < 0 || i >= pages.size()) return;
        at = i;
        title(pages.size() == 1 ? getString(R.string.t_sign) : getString(R.string.sign_title, i + 1, pages.size()));
        for (View v : new View[]{prev, next}) Ui.gone(v, pages.size() == 1);
        prev.setAlpha(i == 0 ? 0.3f : 1);
        next.setAlpha(i == pages.size() - 1 ? 0.3f : 1);
        state();
        work(() -> Img.load(doc.image(pages.get(i)), 1500), b -> { if (at == i) view.show(b, stamps.get(i)); });
    }

    private void inkButtons() {
        inks.removeAllViews();
        int[] colors = {BLUE, Ui.BLACK};
        for (int i = 0; i < 2; i++) {
            int col = colors[i];
            FrameLayout f = new FrameLayout(this);
            View dot = new View(this);
            dot.setBackground(Ui.ring(this, col, 14, ink == col ? 3 : 1, ink == col ? Ui.YELLOW : Ui.EDGE));
            f.addView(dot, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
            f.setContentDescription(getString(i == 0 ? R.string.blue_ink : R.string.black_ink));
            f.setSelected(ink == col);
            f.setAccessibilityDelegate(Ui.asButton());
            f.setOnClickListener(v -> { ink = col; inkButtons(); fill(); });
            inks.addView(f, new LinearLayout.LayoutParams(dp(48), dp(48)));
        }
    }

    private File dir() { File d = new File(getFilesDir(), "signs"); d.mkdirs(); return d; }

    private void fill() {
        signs.removeAllViews();
        File[] f = dir().listFiles((d, n) -> n.endsWith(".png"));
        if (f == null) f = new File[0];
        Arrays.sort(f, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (File x : f) {
            ImageView v = new ImageView(this);
            v.setImageBitmap(BitmapFactory.decodeFile(x.getPath()));
            v.setColorFilter(ink, PorterDuff.Mode.SRC_IN);
            v.setScaleType(ImageView.ScaleType.FIT_CENTER);
            v.setPadding(dp(10), dp(8), dp(10), dp(8));
            v.setBackground(Ui.ring(this, Ui.PAPER, 12, 1, Ui.EDGE));
            v.setContentDescription(getString(R.string.your_signs));
            v.setOnClickListener(k -> put(BitmapFactory.decodeFile(x.getPath()), 0.3f));
            v.setOnLongClickListener(k -> { ask(R.string.remove_sign_q, 0, R.string.delete, () -> { x.delete(); fill(); }); return true; });
            signs.addView(v, Ui.lp(dp(108), dp(86), 0, 0, dp(9), 0));
        }
        signs.addView(small(R.drawable.ic_plus, R.string.draw_new, Ui.INK, Ui.CARD, v -> draw()), Ui.lp(dp(108), -2, 0, 0, dp(9), 0));
        signs.addView(small(R.drawable.ic_date, R.string.add_date, Ui.GROUND, Ui.INK, v -> put(words(Dates.stamp()), 0.16f)), Ui.lp(dp(84), -2, 0, 0, dp(9), 0));
        signs.addView(small(R.drawable.ic_text, R.string.add_words, Ui.GROUND, Ui.INK, v -> askWords()), Ui.lp(dp(84), -2, 0, 0, 0, 0));
        signs.setTag(f.length);
    }

    private View small(int icon, int label, int bg, int fg, View.OnClickListener l) {
        LinearLayout t = Ui.tile(this, icon, getString(label), bg, fg, true, l);
        t.setPadding(dp(4), dp(6), dp(4), dp(6));
        t.setMinimumHeight(dp(86));
        return t;
    }

    private void put(Bitmap b, float w) {
        if (b == null) return;
        Bitmap c = Bitmap.createBitmap(b.getWidth(), b.getHeight(), Bitmap.Config.ARGB_8888);
        Paint p = new Paint();
        p.setColorFilter(new PorterDuffColorFilter(ink, PorterDuff.Mode.SRC_IN));
        new Canvas(c).drawBitmap(b, 0, 0, p);
        view.add(new PlaceView.Stamp(c, 0.62f, 0.72f - 0.06f * (stamps.get(at).size() % 6), w), stamps.get(at));
    }

    private Bitmap words(String s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(90);
        p.setTypeface(Ui.face(this, 500));
        Paint.FontMetrics m = p.getFontMetrics();
        Bitmap b = Bitmap.createBitmap(Math.max(1, Math.round(p.measureText(s)) + 12), Math.round(m.bottom - m.top), Bitmap.Config.ARGB_8888);
        new Canvas(b).drawText(s, 6, -m.top, p);
        return b;
    }

    private void askWords() {
        EditText e = Ui.field(this, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setHint(R.string.add_words_hint);
        FrameLayout f = new FrameLayout(this);
        f.setPadding(dp(22), dp(10), dp(22), 0);
        f.addView(e);
        new AlertDialog.Builder(this).setTitle(R.string.add_words).setView(f).setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.ok, (d, w) -> {
            String s = e.getText().toString().trim();
            if (!s.isEmpty()) { Bitmap b = words(s.length() > 80 ? s.substring(0, 80) : s); put(b, Math.min(0.8f, 0.0165f * b.getWidth() / 50f)); }
        }).show();
    }

    private void draw() {
        LinearLayout c = Ui.col(this);
        c.setPadding(dp(16), dp(8), dp(16), 0);
        DrawView v = new DrawView(this);
        c.addView(v, new LinearLayout.LayoutParams(-1, dp(210)));
        AlertDialog d = new AlertDialog.Builder(this).setTitle(R.string.draw_title).setView(c).setNegativeButton(R.string.cancel, null)
            .setNeutralButton(R.string.clear, null).setPositiveButton(R.string.save, null).show();
        d.getWindow().setLayout(-1, -2);
        d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(x -> v.clear());
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x -> {
            Bitmap b = v.picture();
            if (b == null) { say(R.string.draw_title); return; }
            d.dismiss();
            work(() -> {
                try (OutputStream o = new FileOutputStream(new File(dir(), System.currentTimeMillis() + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
                return true;
            }, k -> { fill(); put(b, 0.3f); });
        });
    }

    private void finishSign() {
        busy(R.string.working);
        work(() -> {
            Doc n = Store.create(this, doc.name + ", " + getString(R.string.suffix_signed));
            Store.copyPages(doc, pages, n);
            for (int i = 0; i < pages.size(); i++) {
                if (stamps.get(i).isEmpty()) continue;
                File f = n.image(n.pages.get(i));
                Bitmap b = Img.load(f, Store.MAX_SIDE);
                PlaceView.bake(b, stamps.get(i));
                Img.save(b, f, 88);
                b.recycle();
            }
            Store.save(this, n);
            return n;
        }, n -> { idle(); startActivity(new Intent(this, DocActivity.class).putExtra("doc", n.id)); finish(); });
    }
}
