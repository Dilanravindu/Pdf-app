package com.asuralabs.pdf;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The first screen a new person sees: language, what the app does, start. */
public class WelcomeActivity extends Base {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout c = Ui.col(this);
        c.setPadding(dp(24), dp(14), dp(24), dp(20));

        LinearLayout langs = Ui.row(this);
        langs.setGravity(Gravity.END);
        String[][] l = {{"si", "සිංහල"}, {"en", "English"}};
        for (String[] x : l) {
            boolean on = App.lang(this).equals(x[0]);
            TextView t = Ui.text(this, x[1], 15, 600, on ? Ui.CARD : Ui.INK);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(dp(48));
            t.setPadding(dp(18), 0, dp(18), 0);
            t.setBackground(Ui.tap(this, on ? Ui.INK : Ui.GROUND, 12));
            t.setSelected(on);
            t.setAccessibilityDelegate(Ui.asButton());
            t.setOnClickListener(v -> {
                App.prefs(this).edit().putString("lang", x[0]).commit();
                ((App) getApplication()).channel();
                recreate();
            });
            langs.addView(t, Ui.lp(-2, -2, dp(6), 0, 0, 0));
        }
        c.addView(langs);

        ImageView art = new ImageView(this);
        Drawable d = getDrawable(R.drawable.scan_art);
        art.setImageDrawable(d);
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        art.setPadding(0, dp(26), 0, dp(26));
        art.setBackground(Ui.box(this, Ui.DEEP, 24));
        c.addView(art, Ui.lp(-1, dp(214), 0, dp(18), 0, 0));

        TextView t = Ui.text(this, getString(R.string.w_title), 28, 800, Ui.INK);
        t.setAccessibilityHeading(true);
        c.addView(t, Ui.wide(this, 24));
        int[][] rows = {{R.drawable.ic_photo, R.string.w_1, R.string.w_1d}, {R.drawable.ic_letter, R.string.w_2, R.string.w_2d}, {R.drawable.ic_send, R.string.w_3, R.string.w_3d}};
        for (int[] r : rows) {
            LinearLayout row = Ui.row(this);
            ImageView i = Ui.icon(this, r[0], Ui.LINK, 48);
            i.setPadding(dp(12), dp(12), dp(12), dp(12));
            i.setBackground(Ui.box(this, Ui.SOFT, 15));
            row.addView(i);
            LinearLayout w = Ui.col(this);
            w.addView(Ui.text(this, getString(r[1]), 17, 700, Ui.INK));
            w.addView(Ui.text(this, getString(r[2]), 14, 400, Ui.GRAY));
            LinearLayout.LayoutParams p = Ui.share(-2);
            p.leftMargin = dp(15);
            row.addView(w, p);
            c.addView(row, Ui.wide(this, 16));
        }
        c.addView(new View(this), new LinearLayout.LayoutParams(-1, dp(20), 1));
        TextView a = Ui.text(this, getString(R.string.w_accept), 13, 600, Ui.LINK);
        a.setGravity(Gravity.CENTER);
        a.setPadding(0, dp(8), 0, dp(12));
        a.setAccessibilityDelegate(Ui.asButton());
        a.setOnClickListener(v -> Legal.terms(this));
        c.addView(a);
        c.addView(Ui.button(this, 0, getString(R.string.w_go), Ui.GREEN, v -> { Legal.accept(this); onBackPressed(); }));
        TextView f = Ui.text(this, getString(R.string.w_free) + " " + getString(R.string.stay_here), 13, 400, Ui.GRAY);
        f.setGravity(Gravity.CENTER);
        c.addView(f, Ui.wide(this, 12));
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.addView(c);
        root.addView(s, Ui.full());
    }

    @Override public void onBackPressed() {
        App.prefs(this).edit().putBoolean("welcomed", true).apply();
        super.onBackPressed();
    }
}
