package com.asuralabs.pdf;

import android.Manifest;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.asuralabs.pdf.core.GiroCode;
import com.asuralabs.pdf.core.Iban;
import com.asuralabs.pdf.core.Letter;
import com.asuralabs.pdf.core.Row;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Shows what a letter wants, how much and until when, and where in the letter that stands. */
public class LetterActivity extends Base {
    private Doc doc;
    private Letter letter;
    private List<Row> rows;
    private LinearLayout body;
    private String translated;
    private boolean translating;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        doc = doc();
        if (doc == null) return;
        LinearLayout c = Ui.col(this);
        c.addView(header(doc.name));
        body = Ui.col(this);
        body.setPadding(dp(20), dp(6), dp(20), dp(26));
        ScrollView s = new ScrollView(this);
        s.addView(body);
        c.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(c, Ui.full());
        if (doc.leadRead() && doc.brief != null) load();
        else {
            LinearLayout w = Ui.row(this);
            w.addView(new android.widget.ProgressBar(this), Ui.lp(dp(34), dp(34), 0, 0, dp(14), 0));
            w.addView(Ui.text(this, getString(R.string.reading), 16, 600, Ui.INK));
            body.addView(w, Ui.wide(this, 30));
            Reader.lead(doc, ok -> { if (alive()) { if (!ok) say(R.string.err_any); title(doc.name); load(); } });
        }
    }

    private void load() {
        work(() -> { rows = doc.letterRows(); return doc.letter(); }, l -> { letter = l; show(); });
    }

    private String res(String prefix) {
        int id = getResources().getIdentifier(prefix + letter.type.name(), "string", getPackageName());
        return getString(id);
    }

    private void show() {
        body.removeAllViews();
        if (letter.sender != null) body.addView(Ui.text(this, letter.sender, 15, 500, Ui.GRAY));
        TextView t = Ui.text(this, res("y_"), 25, 700, Ui.INK);
        t.setAccessibilityHeading(true);
        body.addView(t, Ui.wide(this, 4));
        if (letter.typeWord != null) body.addView(Ui.text(this, getString(R.string.german_word, letter.typeWord), 15, 400, Ui.GRAY), Ui.wide(this, 4));

        LinearLayout facts = new LinearLayout(this);
        LinearLayout day = fact(getString(R.string.last_day), letter.deadline == null ? "–" : Dates.show(this, letter.deadline),
            letter.deadline == null ? getString(R.string.no_date) : Dates.left(this, letter.deadline), true);
        day.setOnClickListener(v -> pickDate());
        day.setContentDescription(null);
        LinearLayout.LayoutParams p = Ui.share(-1);
        p.weight = 1.3f;
        facts.addView(day, p);
        if (letter.amount != null) {
            LinearLayout.LayoutParams q = Ui.share(-1);
            q.leftMargin = dp(10);
            facts.addView(fact(getString(R.string.amount), Dates.money(letter.amount), "", false), q);
        }
        body.addView(facts, Ui.wide(this, 18));
        TextView change = Ui.text(this, getString(letter.deadline == null ? R.string.set_date : R.string.change_date), 14, 600, Ui.LINK);
        change.setPadding(0, dp(12), dp(16), dp(12));
        change.setAccessibilityDelegate(Ui.asButton());
        change.setOnClickListener(v -> pickDate());
        if (letter.deadlineEstimated) body.addView(Ui.text(this, getString(R.string.estimated), 13, 400, Ui.GRAY), Ui.wide(this, 8));
        body.addView(change, Ui.lp(-2, -2, 0, 0, 0, 0));

        LinearLayout todo = Ui.col(this);
        todo.setPadding(dp(16), dp(14), dp(16), dp(15));
        todo.setBackground(Ui.box(this, Ui.SOFT, 14));
        todo.addView(Ui.text(this, getString(R.string.what_to_do), 14, 700, Ui.INK));
        todo.addView(Ui.text(this, res("d_"), 15, 400, Ui.INK), Ui.wide(this, 3));
        body.addView(todo, Ui.wide(this, 2));

        remindButton();

        LinearLayout where = Ui.col(this);
        body.addView(where);
        proof(where);

        String lang = Translate.name(this, Translate.target(this));
        if (translated == null) {
            LinearLayout tb = Ui.button(this, R.drawable.ic_text, getString(R.string.translate_b, lang), Ui.SOFT, null);
            tb.setOnClickListener(v -> translate(tb));
            body.addView(tb, Ui.wide(this, 18));
        } else {
            TextView x = Ui.text(this, translated, 16, 400, Ui.INK);
            x.setTextIsSelectable(true);
            x.setPadding(dp(16), dp(16), dp(16), dp(16));
            x.setBackground(Ui.box(this, Ui.CARD, 6));
            body.addView(Ui.text(this, getString(R.string.translated_h, lang), 16, 700, Ui.INK), Ui.wide(this, 20));
            body.addView(x, Ui.wide(this, 8));
            TextView by = Ui.text(this, getString(R.string.translate_by), 13, 600, Ui.LINK);
            by.setPadding(0, dp(8), 0, dp(8));
            by.setAccessibilityDelegate(Ui.asButton());
            by.setOnClickListener(v -> Legal.translation(this));
            body.addView(by);
        }
        if (letter.iban != null) body.addView(Ui.button(this, R.drawable.ic_qr, getString(R.string.pay_qr), Ui.SOFT, v -> qrForm()), Ui.wide(this, 10));
        body.addView(Ui.button(this, R.drawable.ic_reply, getString(R.string.reply_b), Ui.SOFT, v -> startActivity(new Intent(this, ReplyActivity.class)
            .putExtra("to", letter.sender).putExtra("ref", letter.reference).putExtra("written", letter.written == null ? null : letter.written.toString()))), Ui.wide(this, 10));
        TextView warn = Ui.text(this, getString(R.string.check_letter), 13, 400, Ui.GRAY);
        warn.setGravity(Gravity.CENTER);
        body.addView(warn, Ui.wide(this, 16));
    }

    private LinearLayout fact(String label, String value, String note, boolean dark) {
        LinearLayout l = Ui.col(this);
        l.setPadding(dp(15), dp(14), dp(13), dp(14));
        l.setBackground(dark ? Ui.tap(this, Ui.DEEP, 16) : Ui.box(this, Ui.CARD, 16));
        l.addView(Ui.text(this, label, 14, 400, dark ? Ui.ON : Ui.GRAY));
        TextView v = Ui.text(this, value, 23, 700, dark ? Ui.YELLOW : Ui.INK);
        v.setMaxLines(1);
        v.setAutoSizeTextTypeUniformWithConfiguration(14, 23, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        l.addView(v, Ui.lp(-1, Ui.grow(this, 36), 0, dp(2), 0, 0));
        if (!note.isEmpty()) l.addView(Ui.text(this, note, 14, 400, dark ? Ui.ON : Ui.GRAY), Ui.wide(this, 2));
        return l;
    }

    private void pickDate() {
        LocalDate d = letter.deadline != null ? letter.deadline : LocalDate.now().plusDays(14);
        new DatePickerDialog(this, (v, y, m, day) -> {
            doc.ownDate = LocalDate.of(y, m + 1, day).toString();
            Reminders.Item i = Reminders.of(this, doc.id);
            if (i != null) {
                i.day = LocalDate.parse(doc.ownDate);
                if (Reminders.possible(i.day, LocalDateTime.now())) Reminders.put(this, i); else Reminders.remove(this, doc.id);
            }
            work(() -> { Store.save(this, doc); return true; }, x -> load());
        }, d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth()).show();
    }

    private void remindButton() {
        if (letter.deadline == null) return;
        Reminders.Item i = Reminders.of(this, doc.id);
        if (i == null) { body.addView(Ui.button(this, R.drawable.ic_bell, getString(R.string.remind_me), Ui.GREEN, v -> remind()), Ui.wide(this, 14)); return; }
        String when = getString(i.before == 1 ? R.string.remind_1 : i.before == 7 ? R.string.remind_7 : R.string.remind_3);
        body.addView(Ui.button(this, R.drawable.ic_bell, getString(R.string.reminding, when), Ui.YELLOW,
            v -> ask(R.string.remind_off, 0, R.string.ok, () -> { Reminders.remove(this, doc.id); show(); })), Ui.wide(this, 14));
    }

    private void remind() {
        if (letter.deadline.isBefore(LocalDate.now())) { say(R.string.remind_past); return; }
        if (!Reminders.possible(letter.deadline, LocalDateTime.now())) { say(R.string.remind_late); return; }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 5);
        int[] days = {1, 3, 7};
        new AlertDialog.Builder(this).setTitle(R.string.remind_before)
            .setItems(new String[]{getString(R.string.remind_1), getString(R.string.remind_3), getString(R.string.remind_7)}, (d, w) -> {
                Reminders.Item i = new Reminders.Item();
                i.doc = doc.id;
                i.title = letter.sender != null ? letter.sender : res("y_");
                i.amount = Dates.money(letter.amount);
                i.day = letter.deadline;
                i.before = days[w];
                Reminders.put(this, i);
                show();
            }).show();
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        if (r.length > 0 && r[0] != PackageManager.PERMISSION_GRANTED) say(R.string.notif_needed);
    }

    /** Cuts the lines with the amount and the date out of the page and marks them, like a highlighter. */
    private void proof(LinearLayout into) {
        List<int[]> marks = new ArrayList<>();
        if (letter.deadlineStart >= 0) marks.add(new int[]{letter.deadlineStart, letter.deadlineEnd});
        if (letter.amountStart >= 0) marks.add(new int[]{letter.amountStart, letter.amountEnd});
        if (marks.isEmpty()) return;
        List<List<int[]>> cuts = new ArrayList<>();
        for (int[] m : marks) {
            List<int[]> near = null;
            for (List<int[]> c : cuts) {
                int a = letter.rowAt(c.get(0)[0]), b = letter.rowAt(m[0]);
                if (Math.abs(a - b) <= 3 && rows.get(a).page == rows.get(b).page) near = c;
            }
            if (near == null) { near = new ArrayList<>(); cuts.add(near); }
            near.add(m);
        }
        work(() -> {
            List<Bitmap> out = new ArrayList<>();
            for (List<int[]> c : cuts) out.add(cut(c));
            return out;
        }, pics -> {
            into.addView(Ui.text(this, getString(R.string.where), 16, 700, Ui.INK), Ui.wide(this, 20));
            for (Bitmap b : pics) {
                ImageView v = new ImageView(this);
                v.setImageBitmap(b);
                v.setAdjustViewBounds(true);
                v.setContentDescription(getString(R.string.where));
                v.setOnClickListener(x -> open(DocActivity.class, doc));
                into.addView(v, Ui.wide(this, 8));
            }
        });
    }

    private Bitmap cut(List<int[]> marks) throws java.io.IOException {
        int first = Integer.MAX_VALUE, last = -1;
        for (int[] m : marks) {
            first = Math.min(first, letter.rowAt(m[0]));
            last = Math.max(last, letter.rowAt(m[1] - 1));
        }
        int page = rows.get(first).page;
        while (last > first && rows.get(last).page != page) last--;
        float top = rows.get(first).top(), bottom = rows.get(last).bottom(), l = 1, r = 0;
        if (first > 0 && rows.get(first - 1).page == page && top - rows.get(first - 1).bottom() < 0.02f) top = rows.get(first - 1).top();
        if (last + 1 < rows.size() && rows.get(last + 1).page == page && rows.get(last + 1).top() - bottom < 0.02f) bottom = rows.get(last + 1).bottom();
        for (int i = first; i <= last; i++) for (Row.Word w : rows.get(i).words) { l = Math.min(l, w.l); r = Math.max(r, w.r); }
        Bitmap b = Img.load(doc.image(doc.copy().get(page)), Store.MAX_SIDE);
        float bw = b.getWidth(), bh = b.getHeight();
        Paint mark = new Paint();
        mark.setColor(Ui.MARK);
        mark.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.MULTIPLY));
        Canvas c = new Canvas(b);
        for (int[] m : marks) for (int i = first; i <= last; i++) {
            int pos = letter.rowStart[i];
            for (Row.Word w : rows.get(i).words) {
                int a = pos, z = pos + w.text.length();
                pos = z + 1;
                if (z > m[0] && a < m[1]) c.drawRect(w.l * bw - 5, w.t * bh - 4, w.r * bw + 5, w.b * bh + 4, mark);
            }
        }
        int x = Math.max(0, Math.round((l - 0.03f) * bw)), y = Math.max(0, Math.round((top - 0.003f) * bh));
        int w = Math.min(b.getWidth() - x, Math.round((r - l + 0.06f) * bw)), h = Math.min(b.getHeight() - y, Math.round((bottom - top + 0.008f) * bh));
        if (w < bw * 0.5f) { x = Math.max(0, Math.min(x, Math.round(bw * 0.5f))); w = Math.min(b.getWidth() - x, Math.round(bw * 0.5f)); }
        Bitmap out = Bitmap.createBitmap(b, x, y, Math.max(1, w), Math.max(1, h));
        if (out != b) b.recycle();
        return out;
    }

    private void translate(LinearLayout button) {
        if (translating) return;
        translating = true;
        Ui.label(button, getString(R.string.translating));
        if (!doc.allRead()) { Reader.all(doc, true, ok -> { if (alive()) translateNow(); }); return; }
        translateNow();
    }

    private void translateNow() {
        String to = Translate.target(this);
        work(() -> Translate.letter(doc, to), s -> {
            translating = false;
            if (s.isEmpty()) { say(R.string.no_text); show(); return; }
            translated = s;
            show();
        }, e -> { translating = false; say(R.string.translate_fail); show(); });
    }

    private void qrForm() {
        LinearLayout c = Ui.col(this);
        c.setPadding(dp(22), dp(4), dp(22), dp(8));
        EditText name = qrField(c, R.string.qr_name, letter.sender, InputType.TYPE_CLASS_TEXT);
        EditText iban = qrField(c, R.string.qr_iban, Iban.pretty(letter.iban), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        EditText amount = qrField(c, R.string.qr_amount, letter.amount == null ? "" : letter.amount.toPlainString(), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText why = qrField(c, R.string.qr_purpose, letter.reference, InputType.TYPE_CLASS_TEXT);
        c.addView(Ui.text(this, getString(R.string.check_letter), 13, 400, Ui.GRAY), Ui.wide(this, 12));
        ScrollView s = new ScrollView(this);
        s.addView(c);
        AlertDialog d = new AlertDialog.Builder(this).setTitle(R.string.pay_qr).setView(s).setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.qr_make, null).show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String code;
            try {
                code = GiroCode.build(name.getText().toString(), iban.getText().toString().toUpperCase(java.util.Locale.ROOT),
                    new BigDecimal(amount.getText().toString().trim().replace(',', '.')), why.getText().toString());
            } catch (IllegalArgumentException e) {
                say(R.string.qr_bad);
                return;
            }
            d.dismiss();
            work(() -> Qr.make(code, 900), this::qrShow);
        });
    }

    private EditText qrField(LinearLayout c, int label, String value, int type) {
        c.addView(Ui.text(this, getString(label), 14, 600, Ui.INK), Ui.wide(this, 10));
        EditText e = Ui.field(this, type);
        e.setText(value == null ? "" : value);
        e.setContentDescription(getString(label));
        c.addView(e, Ui.wide(this, 4));
        return e;
    }

    private void qrShow(Bitmap b) {
        LinearLayout c = Ui.col(this);
        c.setPadding(dp(22), dp(8), dp(22), dp(4));
        ImageView v = new ImageView(this);
        v.setImageBitmap(b);
        v.setAdjustViewBounds(true);
        v.setContentDescription(getString(R.string.pay_qr));
        c.addView(v);
        c.addView(Ui.text(this, getString(R.string.qr_note), 14, 400, Ui.INK), Ui.wide(this, 6));
        ScrollView s = new ScrollView(this);
        s.addView(c);
        new AlertDialog.Builder(this).setTitle(R.string.pay_qr).setView(s).setNegativeButton(R.string.done, null).setPositiveButton(R.string.share_qr, (d, w) -> work(() -> {
            File f = Share.out(this, "GiroCode", ".png");
            try (OutputStream o = new FileOutputStream(f)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
            return f;
        }, f -> Share.any(this, f, "image/png"))).show();
    }
}
