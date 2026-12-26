package com.asuralabs.pdf;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** Order, turn, delete and split pages. */
public class PagesActivity extends Base {
    private Doc doc;
    private final TreeSet<Integer> chosen = new TreeSet<>();
    private BaseAdapter adapter;
    private LinearLayout bar;
    private boolean moving;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        doc = doc();
        if (doc == null) return;
        LinearLayout c = Ui.col(this);
        c.addView(header(getString(R.string.pages_title)));
        c.addView(Ui.text(this, getString(R.string.pages_help), 13, 400, Ui.GRAY), Ui.lp(-1, -2, dp(22), 0, dp(20), dp(8)));
        GridView g = new GridView(this);
        g.setNumColumns(2);
        g.setHorizontalSpacing(dp(14));
        g.setVerticalSpacing(dp(14));
        g.setPadding(dp(20), dp(4), dp(20), dp(20));
        g.setClipToPadding(false);
        g.setSelector(android.R.color.transparent);
        adapter = new BaseAdapter() {
            @Override public int getCount() { return doc.copy().size(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View v, ViewGroup p) { return cell(i, v); }
        };
        g.setAdapter(adapter);
        g.setOnItemClickListener((p, v, i, id) -> { if (!chosen.remove(i)) chosen.add(i); refresh(); });
        c.addView(g, new LinearLayout.LayoutParams(-1, 0, 1));
        bar = new LinearLayout(this);
        bar.setPadding(dp(8), dp(8), dp(8), dp(10));
        bar.setBackgroundColor(Ui.CARD);
        Object[][] t = {{R.drawable.ic_left, R.string.p_left}, {R.drawable.ic_right, R.string.p_right}, {R.drawable.ic_rotate, R.string.p_rotate}, {R.drawable.ic_split, R.string.p_split}, {R.drawable.ic_trash, R.string.delete}};
        for (int i = 0; i < t.length; i++) {
            int k = i;
            bar.addView(Ui.tile(this, (Integer) t[i][0], getString((Integer) t[i][1]), Ui.CARD, Ui.INK, true, v -> act(k)), Ui.share(Ui.grow(this, 92)));
        }
        c.addView(bar);
        root.addView(c, Ui.full());
        refresh();
    }

    private View cell(int i, View v) {
        FrameLayout f = (FrameLayout) v;
        if (f == null) {
            f = new FrameLayout(this);
            ImageView im = new ImageView(this);
            im.setScaleType(ImageView.ScaleType.FIT_CENTER);
            FrameLayout.LayoutParams p = Ui.full();
            p.setMargins(dp(9), dp(9), dp(9), dp(9));
            f.addView(im, p);
            TextView n = Ui.text(this, "", 14, 700, Ui.BLACK);
            n.setGravity(Gravity.CENTER);
            FrameLayout.LayoutParams q = new FrameLayout.LayoutParams(dp(30), dp(28));
            q.setMargins(dp(8), dp(8), 0, 0);
            f.addView(n, q);
            f.setLayoutParams(new GridView.LayoutParams(-1, dp(226)));
        }
        boolean on = chosen.contains(i);
        f.setBackground(on ? Ui.ring(this, Ui.SOFT, 12, 3, Ui.LINK) : Ui.box(this, Ui.SOFT, 12));
        f.setSelected(on);
        Img.into((ImageView) f.getChildAt(0), doc.image(doc.copy().get(i)), 520);
        TextView n = (TextView) f.getChildAt(1);
        n.setText(String.valueOf(i + 1));
        n.setBackground(Ui.box(this, on ? Ui.YELLOW : Ui.PAPER, 8));
        return f;
    }

    private void refresh() {
        adapter.notifyDataSetChanged();
        bar.setAlpha(chosen.isEmpty() ? 0.4f : 1);
    }

    private void act(int k) {
        if (chosen.isEmpty() || moving) return;
        List<String> ps = doc.copy(), sel = new ArrayList<>();
        for (int i : chosen) sel.add(ps.get(i));
        if (k == 0 || k == 1) {
            int n = ps.size();
            if (k == 0 ? chosen.first() == 0 : chosen.last() == n - 1) return;
            TreeSet<Integer> now = new TreeSet<>();
            for (int i : k == 0 ? chosen : chosen.descendingSet()) {
                int to = k == 0 ? i - 1 : i + 1;
                ps.add(to, ps.remove(i));
                now.add(to);
            }
            chosen.clear();
            chosen.addAll(now);
            set(ps);
        } else if (k == 2) {
            moving = true;
            work(() -> {
                for (String p : sel) {
                    File f = doc.image(p);
                    Bitmap b = Img.load(f, Store.MAX_SIDE), t = Img.turn(b, 90);
                    b.recycle();
                    Img.save(t, f, 90);
                    t.recycle();
                    doc.textFile(p).delete();
                }
                Store.changed(this, doc);
                return true;
            }, x -> { moving = false; refresh(); }, e -> { moving = false; fail(e); });
        } else if (k == 3) {
            busy(R.string.working);
            work(() -> Store.copyOf(this, doc, sel, doc.name + ", " + getString(R.string.suffix_part)), n -> { idle(); say(R.string.split_done); open(DocActivity.class, n); finish(); });
        } else {
            if (sel.size() == ps.size()) { say(R.string.p_keep_one); return; }
            ask(R.string.delete, R.string.delete_note, R.string.delete, () -> {
                ps.removeAll(sel);
                chosen.clear();
                set(ps);
                App.POOL.execute(() -> { for (String p : sel) { doc.image(p).delete(); doc.textFile(p).delete(); } });
            });
        }
    }

    private void set(List<String> ps) {
        synchronized (doc) { doc.pages.clear(); doc.pages.addAll(ps); }
        refresh();
        moving = true;
        work(() -> { Store.changed(this, doc); return true; }, x -> moving = false, e -> { moving = false; fail(e); });
    }
}
