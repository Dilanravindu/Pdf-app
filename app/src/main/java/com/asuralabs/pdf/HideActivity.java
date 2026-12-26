package com.asuralabs.pdf;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;

import com.asuralabs.pdf.core.Row;
import com.asuralabs.pdf.core.Sensitive;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Blacks out private details and saves a copy in which they are really gone, in the picture and in the text. */
public class HideActivity extends Base {
    private Doc doc;
    private List<String> pages;
    private final List<List<HideView.Box>> boxes = new ArrayList<>();
    private int at;
    private HideView view;
    private LinearLayout found;
    private View prev, next;
    private boolean loaded;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        doc = doc();
        if (doc == null) return;
        pages = doc.copy();
        ground(Ui.SOFT);
        LinearLayout c = Ui.col(this);
        LinearLayout h = header(getString(R.string.hide_title));
        prev = Ui.iconButton(this, R.drawable.ic_left, getString(R.string.prev_page), 0, v -> page(at - 1));
        next = Ui.iconButton(this, R.drawable.ic_right, getString(R.string.next_page), 0, v -> page(at + 1));
        h.addView(prev);
        h.addView(next);
        c.addView(h);
        view = new HideView(this, this::list);
        view.setContentDescription(getString(R.string.hide_help));
        c.addView(view, new LinearLayout.LayoutParams(-1, 0, 1.35f));
        LinearLayout p = Ui.col(this);
        p.setPadding(dp(20), dp(14), dp(20), dp(14));
        p.setBackground(Ui.box(this, Ui.CARD, 22));
        found = Ui.col(this);
        ScrollView s = new ScrollView(this);
        s.addView(found);
        p.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
        p.addView(Ui.button(this, 0, getString(R.string.hide_make), Ui.GREEN, v -> make()), Ui.wide(this, 8));
        p.addView(Ui.text(this, getString(R.string.hide_note), 12, 400, Ui.GRAY), Ui.wide(this, 6));
        c.addView(p, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(c, Ui.full());
        busy(R.string.reading);
        Reader.all(doc, true, ok -> { if (!alive()) return; if (!ok) say(R.string.hide_unread); work(() -> {
            List<List<HideView.Box>> all = new ArrayList<>();
            for (int i = 0; i < pages.size(); i++) {
                List<HideView.Box> l = new ArrayList<>();
                for (Sensitive.Hit x : Sensitive.find(doc.rows(pages.get(i), i)))
                    l.add(new HideView.Box(new RectF(x.l - 0.006f, x.t - 0.004f, x.r + 0.006f, x.b + 0.004f), x.kind));
                all.add(l);
            }
            return all;
        }, all -> { idle(); boxes.addAll(all); loaded = true; page(0); }); });
    }

    private void page(int i) {
        if (!loaded || i < 0 || i >= pages.size()) return;
        at = i;
        for (View v : new View[]{prev, next}) Ui.gone(v, pages.size() == 1);
        prev.setAlpha(i == 0 ? 0.3f : 1);
        next.setAlpha(i == pages.size() - 1 ? 0.3f : 1);
        if (pages.size() > 1) title(getString(R.string.hide_title) + " " + (i + 1) + "/" + pages.size());
        list();
        work(() -> Img.load(doc.image(pages.get(i)), 1500), b -> { if (at == i) view.show(b, boxes.get(i)); });
    }

    private void list() {
        found.removeAllViews();
        int[] names = {R.string.k_iban, R.string.k_phone, R.string.k_email, R.string.k_address, R.string.k_birth, R.string.k_number};
        List<HideView.Box> l = boxes.get(at);
        boolean any = false;
        for (Sensitive.Kind k : Sensitive.Kind.values()) {
            boolean has = false, on = false;
            for (HideView.Box b : l) if (b.kind == k) { has = true; on |= b.on; }
            if (!has) continue;
            if (!any) found.addView(Ui.text(this, getString(R.string.hide_found), 16, 700, Ui.INK));
            any = true;
            Switch s = new Switch(this);
            s.setText(names[k.ordinal()]);
            s.setTextSize(16);
            s.setTextColor(Ui.INK);
            s.setTypeface(Ui.face(this, 500));
            s.setMinHeight(dp(50));
            s.setChecked(on);
            s.setOnCheckedChangeListener((v, c) -> { for (HideView.Box b : l) if (b.kind == k) b.on = c; view.invalidate(); });
            found.addView(s);
        }
        found.addView(Ui.text(this, getString(any ? R.string.hide_help : R.string.hide_none), 13, 400, Ui.GRAY), Ui.wide(this, 6));
    }

    private void make() {
        if (!loaded) return;
        busy(R.string.working);
        work(() -> {
            Doc n = Store.create(this, getString(R.string.suffix_safe) + " " + Dates.stamp());
            Store.copyPages(doc, pages, n);
            Paint black = new Paint();
            black.setColor(Color.BLACK);
            for (int i = 0; i < pages.size(); i++) {
                List<RectF> hide = new ArrayList<>();
                for (HideView.Box b : boxes.get(i)) if (b.on) hide.add(b.r);
                if (hide.isEmpty()) continue;
                String p = n.pages.get(i);
                File f = n.image(p);
                Bitmap b = Img.load(f, Store.MAX_SIDE);
                Canvas c = new Canvas(b);
                for (RectF r : hide) c.drawRect(r.left * b.getWidth(), r.top * b.getHeight(), r.right * b.getWidth(), r.bottom * b.getHeight(), black);
                Img.save(b, f, 88);
                b.recycle();
                List<Row> rows = n.rows(p, i);
                for (Row r : rows) r.words.removeIf(w -> { for (RectF h : hide) if (h.intersects(w.l, w.t, w.r, w.b)) return true; return false; });
                n.saveRows(p, rows);
            }
            Store.save(this, n);
            return n;
        }, n -> { idle(); startActivity(new Intent(this, DocActivity.class).putExtra("doc", n.id)); finish(); });
    }
}
