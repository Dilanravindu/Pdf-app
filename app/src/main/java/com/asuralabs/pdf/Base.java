package com.asuralabs.pdf;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.concurrent.Callable;

/** What all screens share: language, the lock, space for system bars and work in the background. */
abstract class Base extends Activity {
    private static final int UNLOCK = 9001;
    interface Done<T> { void run(T value); }

    protected FrameLayout root;
    private AlertDialog busy;
    private boolean asking;
    private String style;
    private TextView busyText;

    /** Without our language setting. Android prints only for a context that belongs to a screen, and the one with our language does not. */
    protected Context plain;

    @Override protected void attachBaseContext(Context c) { plain = c; super.attachBaseContext(App.localized(c)); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        style = App.style(this);
        Ui.night((getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES);
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.GROUND);
        root.setOnApplyWindowInsetsListener((v, in) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
            } else {
                v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
            }
            return in;
        });
        setContentView(root);
        if (locked()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    /** Language or look were changed on another screen. */
    boolean stale() { return !style.equals(App.style(this)); }

    boolean locked() { return App.prefs(this).getBoolean("lock", false); }

    @SuppressWarnings("deprecation")
    @Override protected void onResume() {
        super.onResume();
        if (stale()) { recreate(); return; }
        if (!locked()) App.unlocked = true;
        root.setVisibility(App.unlocked ? View.VISIBLE : View.INVISIBLE);
        if (App.unlocked || asking) return;
        KeyguardManager k = getSystemService(KeyguardManager.class);
        Intent i = k.createConfirmDeviceCredentialIntent(getString(R.string.unlock, getString(R.string.app_name)), null);
        if (i == null) { App.unlocked = true; root.setVisibility(View.VISIBLE); return; }
        asking = true;
        startActivityForResult(i, UNLOCK);
    }

    @Override protected void onActivityResult(int req, int res, Intent d) {
        if (req == UNLOCK) {
            asking = false;
            if (res == RESULT_OK) { App.unlocked = true; root.setVisibility(View.VISIBLE); }
            else finishAffinity();
            return;
        }
        result(req, res, d);
    }

    void result(int req, int res, Intent d) {}

    /** Colour behind the screen, also behind the clock and the battery. */
    @SuppressWarnings("deprecation")
    void ground(int color) {
        root.setBackgroundColor(color);
        getWindow().setStatusBarColor(color);
    }

    int dp(float v) { return Ui.dp(this, v); }

    void say(int text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }

    /** Row with a back arrow and the title. Returns the row, so a screen can add buttons on the right. */
    LinearLayout header(CharSequence title) {
        LinearLayout h = Ui.row(this);
        h.setPadding(dp(8), dp(8), dp(16), dp(6));
        h.addView(Ui.iconButton(this, R.drawable.ic_back, getString(R.string.back), 0, v -> onBackPressed()));
        TextView t = Ui.line(Ui.text(this, title, 20, 700, Ui.INK));
        t.setId(android.R.id.title);
        t.setAccessibilityHeading(true);
        h.addView(t, Ui.share(-2));
        return h;
    }

    void title(CharSequence s) { ((TextView) root.findViewById(android.R.id.title)).setText(s); }

    <T> void work(Callable<T> job, Done<T> done) { work(job, done, e -> fail(e)); }

    <T> void work(Callable<T> job, Done<T> done, Done<Exception> bad) {
        App.POOL.execute(() -> {
            try {
                T v = job.call();
                App.UI.post(() -> { if (alive()) done.run(v); });
            } catch (Exception | OutOfMemoryError e) {
                android.util.Log.w("Paperklar", "work failed", e);
                Exception x = e instanceof Exception ? (Exception) e : new RuntimeException(e);
                App.UI.post(() -> { if (alive()) bad.run(x); });
            }
        });
    }

    boolean alive() { return !isFinishing() && !isDestroyed(); }

    void fail(Exception e) {
        idle();
        if (e instanceof SecurityException) say(R.string.err_password);
        else if (getFilesDir().getUsableSpace() < 20_000_000L) say(R.string.err_space);
        else say(R.string.err_any);
    }

    void busy(int text) {
        idle();
        LinearLayout l = Ui.row(this);
        l.setPadding(dp(22), dp(20), dp(22), dp(20));
        l.addView(new android.widget.ProgressBar(this), Ui.lp(dp(34), dp(34), 0, 0, dp(16), 0));
        busyText = Ui.text(this, getString(text), 16, 600, Ui.INK);
        l.addView(busyText, Ui.share(-2));
        busy = new AlertDialog.Builder(this).setView(l).setCancelable(false).show();
    }

    /** Shows how far a long job is. Call from any thread. */
    void step(int text, int done, int all) {
        if (all > 1) App.UI.post(() -> { if (busy != null) busyText.setText(getString(text) + " " + done + " / " + all); });
    }

    void idle() {
        if (busy != null && busy.isShowing()) busy.dismiss();
        busy = null;
    }

    @Override protected void onDestroy() { idle(); super.onDestroy(); }

    void open(Class<?> screen, Doc d) { startActivity(new Intent(this, screen).putExtra("doc", d.id)); }

    /** The document this screen was opened for, or null after closing the screen. */
    Doc doc() {
        Doc d = Store.get(this, getIntent().getStringExtra("doc"));
        if (d == null) finish();
        return d;
    }

    void ask(int title, int note, int yes, Runnable go) {
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle(title).setNegativeButton(R.string.cancel, null)
            .setPositiveButton(yes, (d, w) -> go.run());
        if (note != 0) b.setMessage(note);
        b.show();
    }

    static String pages(Context c, int n) { return n == 1 ? c.getString(R.string.page_1) : c.getString(R.string.pages_n, n); }
}
