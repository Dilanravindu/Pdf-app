package com.asuralabs.pdf;

import android.app.Activity;
import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class App extends Application implements Application.ActivityLifecycleCallbacks {
    static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    /** Turns page pictures into JPEG files while the next page is being drawn. */
    static final ExecutorService ENCODER = Executors.newFixedThreadPool(2);
    static final Handler UI = new Handler(Looper.getMainLooper());
    static final long LOCK_AFTER = 60_000;
    static App me;
    static boolean unlocked;
    private static int started;
    private static long leftAt;

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("app", MODE_PRIVATE);
    }

    static String lang(Context c) {
        String def = Locale.getDefault().getLanguage().equals("si") ? "si" : "en";
        return prefs(c).getString("lang", def);
    }

    /** Language and look together; a screen that was built with another value has to be built again. */
    static String style(Context c) { return lang(c) + prefs(c).getString("look", "phone"); }

    static Context localized(Context c) {
        Configuration cfg = new Configuration(c.getResources().getConfiguration());
        cfg.setLocale(new Locale(lang(c)));
        String look = prefs(c).getString("look", "phone");
        if (!look.equals("phone")) cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | (look.equals("dark") ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        return c.createConfigurationContext(cfg);
    }

    @Override public void onCreate() {
        super.onCreate();
        me = this;
        registerActivityLifecycleCallbacks(this);
        channel();
        POOL.execute(() -> Img.clearDir(new java.io.File(getCacheDir(), "share")));
    }

    /** Nobody looks at the pages any more: give their memory back, so Android keeps the app alive longer. */
    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_UI_HIDDEN) Img.trim();
    }

    void channel() {
        NotificationChannel ch = new NotificationChannel("deadlines", localized(this).getString(R.string.notif_channel), NotificationManager.IMPORTANCE_HIGH);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    @Override public void onActivityStarted(Activity a) {
        if (started++ == 0 && leftAt > 0 && SystemClock.elapsedRealtime() - leftAt > LOCK_AFTER) unlocked = false;
    }

    @Override public void onActivityStopped(Activity a) {
        if (--started == 0) leftAt = SystemClock.elapsedRealtime();
    }

    @Override public void onActivityCreated(Activity a, Bundle b) {}
    @Override public void onActivityResumed(Activity a) {}
    @Override public void onActivityPaused(Activity a) {}
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
    @Override public void onActivityDestroyed(Activity a) {}
}
