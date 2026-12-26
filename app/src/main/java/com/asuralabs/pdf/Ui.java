package com.asuralabs.pdf;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Colours, type and the few building blocks every screen is made of. */
final class Ui {
    /** The same in both looks: text on dark areas, ink and paper of documents. */
    static final int ON = Color.WHITE, PAPER = Color.WHITE, BLACK = 0xFF10201C, YELLOW = 0xFFFFD43B, MARK = 0xFFFFE27A;
    /** Change with the look. DEEP: dark areas with white text. GREEN: filled buttons. LINK: green words and icons. */
    static int GROUND, CARD, SOFT, INK, GRAY, GREEN, LINK, DEEP, LINE, EDGE;
    private static final Typeface[] FACES = new Typeface[10];

    static { night(false); }

    private Ui() {}

    static void night(boolean on) {
        GROUND = on ? 0xFF0E1513 : 0xFFF1F4F2;
        CARD = on ? 0xFF19231F : 0xFFFFFFFF;
        SOFT = on ? 0xFF283630 : 0xFFDDE5E1;
        INK = on ? 0xFFEAF0ED : 0xFF10201C;
        GRAY = on ? 0xFFA6B5AE : 0xFF52635C;
        GREEN = on ? 0xFF14765A : 0xFF0B5A44;
        LINK = on ? 0xFF74D3B1 : 0xFF0B5A44;
        DEEP = on ? 0xFF1F302A : 0xFF10201C;
        LINE = on ? 0xFF2A3832 : 0xFFD9E1DD;
        EDGE = on ? 0xFF44564E : 0xFFB9C5BF;
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** A height that grows with the letters when the person has set large text on the phone. */
    static int grow(Context c, float v) { return dp(c, v * Math.max(1, Math.min(2, c.getResources().getConfiguration().fontScale))); }

    static Typeface face(Context c, int weight) {
        int i = weight / 100;
        if (FACES[i] == null) {
            try {
                FACES[i] = Typeface.create(c.getResources().getFont(R.font.brand), weight, false);
            } catch (RuntimeException e) {
                FACES[i] = Typeface.create(Typeface.SANS_SERIF, weight >= 600 ? Typeface.BOLD : Typeface.NORMAL);
            }
        }
        return FACES[i];
    }

    static TextView text(Context c, CharSequence s, float sp, int weight, int color) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(face(c, weight));
        v.setLineSpacing(0, 1.12f);
        return v;
    }

    /** Makes the letters a little smaller when one word is wider than the space, instead of breaking the word. */
    static TextView fit(TextView t) {
        t.addOnLayoutChangeListener((v, l, u, r, b, ol, ou, or, ob) -> {
            float room = r - l - t.getPaddingLeft() - t.getPaddingRight(), widest = 0;
            for (String word : t.getText().toString().split("\\s+")) widest = Math.max(widest, t.getPaint().measureText(word));
            if (room <= 0 || widest <= room) return;
            float size = t.getTextSize() * room / widest * 0.98f;
            t.post(() -> t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size));
        });
        return t;
    }

    static TextView line(TextView v) {
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        return v;
    }

    static Drawable box(Context c, int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radius));
        return d;
    }

    static Drawable tap(Context c, int color, float radius) {
        boolean dark = Color.luminance(color) < 0.3f && Color.alpha(color) > 100;
        return new RippleDrawable(ColorStateList.valueOf(dark || INK != BLACK ? 0x33FFFFFF : 0x2210201C), box(c, color, radius), box(c, Color.WHITE, radius));
    }

    static Drawable ring(Context c, int fill, float radius, int stroke, int color) {
        GradientDrawable d = (GradientDrawable) box(c, fill, radius);
        d.setStroke(dp(c, stroke), color);
        return d;
    }

    static ImageView icon(Context c, int res, int color, float size) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setImageTintList(ColorStateList.valueOf(color));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, size), dp(c, size)));
        return v;
    }

    static ImageView iconButton(Context c, int res, String label, int bg, View.OnClickListener l) {
        ImageView v = icon(c, res, INK, 48);
        int p = dp(c, 12);
        v.setPadding(p, p, p, p);
        v.setBackground(tap(c, bg, 12));
        v.setContentDescription(label);
        v.setOnClickListener(l);
        return v;
    }

    static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    /** A wide button with an optional icon. */
    static LinearLayout button(Context c, int icon, CharSequence label, int bg, View.OnClickListener l) {
        int fg = Color.luminance(bg) < 0.3f ? ON : BLACK;
        LinearLayout b = row(c);
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(c, 54));
        b.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        b.setBackground(tap(c, bg, 13));
        if (icon != 0) {
            ImageView i = icon(c, icon, fg, 21);
            ((LinearLayout.LayoutParams) i.getLayoutParams()).rightMargin = dp(c, 9);
            b.addView(i);
        }
        TextView t = text(c, label, 16, 700, fg);
        t.setGravity(Gravity.CENTER);
        b.addView(t);
        b.setClickable(true);
        b.setContentDescription(label);
        b.setAccessibilityDelegate(asButton());
        b.setOnClickListener(l);
        return b;
    }

    static void label(LinearLayout button, CharSequence s) {
        ((TextView) button.getChildAt(button.getChildCount() - 1)).setText(s);
        button.setContentDescription(s);
    }

    /** Icon above a word, used in the tool grid and the bars at the bottom. */
    static LinearLayout tile(Context c, int icon, CharSequence label, int bg, int fg, boolean centered, View.OnClickListener l) {
        LinearLayout b = col(c);
        b.setGravity(centered ? Gravity.CENTER : Gravity.START | Gravity.TOP);
        b.setPadding(dp(c, centered ? 3 : 12), dp(c, centered ? 8 : 13), dp(c, centered ? 4 : 8), dp(c, 10));
        b.setBackground(tap(c, bg, 14));
        b.addView(icon(c, icon, fg == INK ? LINK : fg, 24));
        TextView t = text(c, label, centered ? 12.5f : 13.5f, 600, fg);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        if (centered) t.setGravity(Gravity.CENTER);
        fit(t);
        b.addView(t, lp(-1, -2, 0, dp(c, 7), 0, 0));
        b.setClickable(true);
        b.setContentDescription(label);
        b.setAccessibilityDelegate(asButton());
        b.setOnClickListener(l);
        return b;
    }

    static View.AccessibilityDelegate asButton() {
        return new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View h, android.view.accessibility.AccessibilityNodeInfo i) {
                super.onInitializeAccessibilityNodeInfo(h, i);
                i.setClassName("android.widget.Button");
            }
        };
    }

    static EditText field(Context c, int type) {
        EditText e = new EditText(c);
        e.setInputType(type);
        e.setTextSize(16);
        e.setTextColor(INK);
        e.setHintTextColor(GRAY);
        e.setTypeface(face(c, 500));
        e.setBackground(ring(c, CARD, 11, 1, EDGE));
        e.setPadding(dp(c, 13), dp(c, 11), dp(c, 13), dp(c, 11));
        e.setMinimumHeight(dp(c, 48));
        return e;
    }

    static LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(l, t, r, b);
        return p;
    }

    static LinearLayout.LayoutParams share(int h) { return new LinearLayout.LayoutParams(0, h, 1); }

    static LinearLayout.LayoutParams wide(Context c, float top) { return lp(-1, -2, 0, dp(c, top), 0, 0); }

    static FrameLayout.LayoutParams full() { return new FrameLayout.LayoutParams(-1, -1); }

    static void gone(View v, boolean gone) { v.setVisibility(gone ? View.GONE : View.VISIBLE); }

    static void drop(View v) { if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v); }
}
