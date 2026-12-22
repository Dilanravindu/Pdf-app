package com.asuralabs.pdf;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.asuralabs.pdf.core.Templates;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Four general German letters. The app fills in names, numbers and dates and makes a page to sign. */
public class ReplyActivity extends Base {
    private Templates.Kind kind;
    private EditText name, addr, place, to, toAddr, ref, detail;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null && b.containsKey("kind")) kind = Templates.Kind.valueOf(b.getString("kind"));
        if (kind == null) choose(); else form();
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); if (kind != null) b.putString("kind", kind.name()); }

    @Override public void onBackPressed() {
        if (kind != null) { kind = null; choose(); } else super.onBackPressed();
    }

    private LinearLayout screen(int title) {
        root.removeAllViews();
        LinearLayout c = Ui.col(this);
        c.addView(header(getString(title)));
        LinearLayout in = Ui.col(this);
        in.setPadding(dp(20), dp(4), dp(20), dp(26));
        ScrollView s = new ScrollView(this);
        s.addView(in);
        c.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(c, Ui.full());
        return in;
    }

    private void choose() {
        LinearLayout c = screen(R.string.r_title);
        int[][] k = {{R.string.r_cancel, R.string.r_cancel_d}, {R.string.r_object, R.string.r_object_d}, {R.string.r_time, R.string.r_time_d}, {R.string.r_addr, R.string.r_addr_d}};
        for (int i = 0; i < 4; i++) {
            Templates.Kind t = Templates.Kind.values()[i];
            LinearLayout l = Ui.col(this);
            l.setPadding(dp(16), dp(14), dp(16), dp(15));
            l.setBackground(Ui.tap(this, Ui.CARD, 14));
            l.addView(Ui.text(this, getString(k[i][0]), 17, 700, Ui.INK));
            l.addView(Ui.text(this, getString(k[i][1]), 14, 400, Ui.GRAY), Ui.wide(this, 2));
            l.setContentDescription(getString(k[i][0]));
            l.setAccessibilityDelegate(Ui.asButton());
            l.setOnClickListener(v -> { kind = t; form(); });
            c.addView(l, Ui.wide(this, 10));
        }
        c.addView(Ui.text(this, getString(R.string.r_note), 13, 400, Ui.GRAY), Ui.wide(this, 16));
    }

    private void form() {
        int[] titles = {R.string.r_cancel, R.string.r_object, R.string.r_time, R.string.r_addr};
        int[] details = {R.string.f_end, R.string.f_letterdate, R.string.f_until, R.string.f_new};
        LinearLayout c = screen(titles[kind.ordinal()]);
        SharedPreferences p = App.prefs(this);
        int words = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, many = words | InputType.TYPE_TEXT_FLAG_MULTI_LINE;
        name = field(c, R.string.f_name, p.getString("me", ""), words, 1);
        addr = field(c, R.string.f_addr, p.getString("me_addr", ""), many, 2);
        place = field(c, R.string.f_place, p.getString("me_place", ""), words, 3);
        to = field(c, R.string.f_to, getIntent().getStringExtra("to"), words, 4);
        toAddr = field(c, R.string.f_to_addr, "", many, 5);
        ref = field(c, R.string.f_ref, getIntent().getStringExtra("ref"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS, 6);
        String w = getIntent().getStringExtra("written");
        String d = kind == Templates.Kind.OBJECTION && w != null ? LocalDate.parse(w).format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "";
        detail = field(c, details[kind.ordinal()], d, kind == Templates.Kind.NEW_ADDRESS ? many : InputType.TYPE_CLASS_TEXT, 7);
        c.addView(Ui.button(this, 0, getString(R.string.f_make), Ui.GREEN, v -> make()), Ui.wide(this, 20));
        if (kind == Templates.Kind.CANCEL) c.addView(Ui.text(this, getString(R.string.sign_law), 13, 400, Ui.GRAY), Ui.wide(this, 14));
        c.addView(Ui.text(this, getString(R.string.r_note), 13, 400, Ui.GRAY), Ui.wide(this, 10));
    }

    private EditText field(LinearLayout c, int label, String value, int type, int id) {
        c.addView(Ui.text(this, getString(label), 14, 600, Ui.INK), Ui.wide(this, 12));
        EditText e = Ui.field(this, type);
        e.setId(1000 + id);
        e.setText(value == null ? "" : value);
        e.setContentDescription(getString(label));
        c.addView(e, Ui.wide(this, 4));
        return e;
    }

    private static String s(EditText e) { return e.getText().toString().trim(); }

    private void make() {
        if (s(name).isEmpty() || s(to).isEmpty() || (kind == Templates.Kind.NEW_ADDRESS && s(detail).isEmpty())) { say(R.string.f_missing); return; }
        App.prefs(this).edit().putString("me", s(name)).putString("me_addr", s(addr)).putString("me_place", s(place)).apply();
        busy(R.string.working);
        String me = s(name) + "\n" + s(addr), them = s(to) + "\n" + s(toAddr), day = (s(place).isEmpty() ? "" : s(place) + ", ") + Dates.stamp();
        String subject = Templates.subject(kind, s(ref)), body = Templates.body(kind, s(detail)), who = s(name);
        work(() -> {
            Bitmap b = page(me, them, day, subject, body, who);
            Doc d = Store.create(this, subject);
            Store.addPage(d, b);
            b.recycle();
            Store.save(this, d);
            return d;
        }, d -> { idle(); startActivity(new Intent(this, SignActivity.class).putExtra("doc", d.id)); finish(); });
    }

    /** A4 at 198 dpi, laid out like a German business letter, so it fits an envelope with a window. */
    static Bitmap page(String me, String them, String day, String subject, String body, String who) {
        int w = 1640, h = 2319;
        float mm = w / 210f;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(Color.WHITE);
        float left = 25 * mm;
        int width = Math.round(165 * mm);
        draw(c, me, left, 15 * mm, width, false, Layout.Alignment.ALIGN_NORMAL);
        draw(c, them, left, 50 * mm, Math.round(85 * mm), false, Layout.Alignment.ALIGN_NORMAL);
        draw(c, day, left, 95 * mm, width, false, Layout.Alignment.ALIGN_OPPOSITE);
        float y = 107 * mm;
        y += draw(c, subject, left, y, width, true, Layout.Alignment.ALIGN_NORMAL) + 9 * mm;
        y += draw(c, body, left, y, width, false, Layout.Alignment.ALIGN_NORMAL) + 7 * mm;
        y += draw(c, "Mit freundlichen Grüßen", left, y, width, false, Layout.Alignment.ALIGN_NORMAL) + 24 * mm;
        draw(c, who, left, y, width, false, Layout.Alignment.ALIGN_NORMAL);
        return b;
    }

    private static int draw(Canvas c, String s, float x, float y, int w, boolean bold, Layout.Alignment a) {
        TextPaint p = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        p.setTextSize(31);
        p.setColor(Color.BLACK);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL));
        StaticLayout l = StaticLayout.Builder.obtain(s, 0, s.length(), p, w).setAlignment(a).setLineSpacing(0, 1.18f).build();
        c.save();
        c.translate(x, y);
        l.draw(c);
        c.restore();
        return l.getHeight();
    }
}
