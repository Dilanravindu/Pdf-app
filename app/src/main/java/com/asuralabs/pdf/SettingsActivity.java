package com.asuralabs.pdf;

import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class SettingsActivity extends Base {
    private static final int BACKUP = 30, RESTORE = 31;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout c = Ui.col(this);
        c.addView(header(getString(R.string.settings)));
        LinearLayout in = Ui.col(this);
        in.setPadding(dp(20), dp(4), dp(20), dp(26));

        in.addView(Ui.text(this, getString(R.string.s_language), 16, 700, Ui.INK), Ui.wide(this, 8));
        LinearLayout langs = new LinearLayout(this);
        String[][] l = {{"si", "සිංහල"}, {"en", "English"}};
        for (int i = 0; i < 2; i++) {
            String code = l[i][0];
            LinearLayout.LayoutParams p = Ui.share(-2);
            if (i > 0) p.leftMargin = dp(9);
            langs.addView(Ui.button(this, 0, l[i][1], App.lang(this).equals(code) ? Ui.INK : Ui.CARD, v -> {
                App.prefs(this).edit().putString("lang", code).commit();
                ((App) getApplication()).channel();
                DeadlineWidget.refresh(this);
                recreate();
            }), p);
        }
        in.addView(langs, Ui.wide(this, 8));

        in.addView(Ui.text(this, getString(R.string.s_look), 16, 700, Ui.INK), Ui.wide(this, 22));
        LinearLayout looks = new LinearLayout(this);
        String[] look = {"phone", "light", "dark"};
        int[] name = {R.string.look_phone, R.string.look_light, R.string.look_dark};
        String now = App.prefs(this).getString("look", "phone");
        for (int i = 0; i < 3; i++) {
            String code = look[i];
            LinearLayout.LayoutParams p = Ui.share(-1);
            if (i > 0) p.leftMargin = dp(9);
            LinearLayout k = Ui.button(this, 0, getString(name[i]), now.equals(code) ? Ui.INK : Ui.CARD, v -> {
                App.prefs(this).edit().putString("look", code).commit();
                recreate();
            });
            k.setSelected(now.equals(code));
            looks.addView(k, p);
        }
        in.addView(looks, Ui.wide(this, 8));

        in.addView(row(getString(R.string.s_target), Translate.name(this, Translate.target(this)), v -> target()), Ui.wide(this, 18));

        Switch lock = new Switch(this);
        lock.setText(R.string.s_lock);
        lock.setTextSize(16);
        lock.setTextColor(Ui.INK);
        lock.setTypeface(Ui.face(this, 600));
        lock.setPadding(dp(16), dp(14), dp(16), dp(14));
        lock.setBackground(Ui.box(this, Ui.CARD, 14));
        lock.setChecked(locked());
        lock.setOnCheckedChangeListener((v, on) -> {
            if (on && !getSystemService(KeyguardManager.class).isDeviceSecure()) { say(R.string.s_lock_need); lock.setChecked(false); return; }
            App.prefs(this).edit().putBoolean("lock", on).apply();
            if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
            DeadlineWidget.refresh(this);
        });
        in.addView(lock, Ui.wide(this, 10));

        in.addView(row(getString(R.string.s_backup), getString(R.string.s_backup_d), v -> startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip").putExtra(Intent.EXTRA_TITLE, "Paperklar backup " + java.time.LocalDate.now() + ".zip"), BACKUP)), Ui.wide(this, 10));
        in.addView(row(getString(R.string.s_restore), "", v -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), RESTORE)), Ui.wide(this, 10));

        in.addView(Ui.text(this, getString(R.string.s_privacy), 16, 700, Ui.INK), Ui.wide(this, 24));
        in.addView(Ui.text(this, getString(R.string.s_privacy_d), 14, 400, Ui.GRAY), Ui.wide(this, 4));
        in.addView(row(getString(R.string.s_terms), "", v -> Legal.terms(this)), Ui.wide(this, 18));
        in.addView(row(getString(R.string.s_policy), "", v -> Legal.web(this, Legal.SITE + "privacy.html")), Ui.wide(this, 10));
        in.addView(row(getString(R.string.s_sources), getString(R.string.s_sources_d), v -> Legal.sources(this)), Ui.wide(this, 10));
        in.addView(Ui.text(this, getString(R.string.app_name) + " " + version(), 13, 400, Ui.GRAY), Ui.wide(this, 18));
        ScrollView s = new ScrollView(this);
        s.addView(in);
        c.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(c, Ui.full());
    }

    private String version() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (android.content.pm.PackageManager.NameNotFoundException e) { return ""; }
    }

    private View row(String title, String note, View.OnClickListener l) {
        LinearLayout r = Ui.col(this);
        r.setPadding(dp(16), dp(14), dp(16), dp(14));
        r.setBackground(Ui.tap(this, Ui.CARD, 14));
        r.addView(Ui.text(this, title, 16, 600, Ui.INK));
        if (!note.isEmpty()) {
            TextView t = Ui.text(this, note, 14, 400, Ui.GRAY);
            r.addView(t, Ui.wide(this, 2));
        }
        r.setAccessibilityDelegate(Ui.asButton());
        r.setOnClickListener(l);
        return r;
    }

    private void target() {
        String[] n = new String[Translate.TARGETS.length];
        int now = 0;
        for (int i = 0; i < n.length; i++) {
            n[i] = Translate.name(this, Translate.TARGETS[i]);
            if (Translate.TARGETS[i].equals(Translate.target(this))) now = i;
        }
        new AlertDialog.Builder(this).setTitle(R.string.s_target).setSingleChoiceItems(n, now, (d, i) -> {
            App.prefs(this).edit().putString("target", Translate.TARGETS[i]).commit();
            d.dismiss();
            recreate();
        }).show();
    }

    @Override void result(int req, int res, Intent d) {
        if (res != RESULT_OK || d == null || d.getData() == null) return;
        Uri u = d.getData();
        busy(R.string.working);
        if (req == BACKUP) work(() -> { Backup.write(this, u); return true; }, x -> { idle(); say(R.string.saved); });
        else work(() -> Backup.read(this, u), n -> {
            idle();
            if (n < 0) say(R.string.s_restore_bad);
            else android.widget.Toast.makeText(this, getString(R.string.s_restored, n), android.widget.Toast.LENGTH_LONG).show();
        }, e -> { idle(); say(R.string.s_restore_bad); });
    }
}
