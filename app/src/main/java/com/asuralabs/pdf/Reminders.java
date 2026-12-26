package com.asuralabs.pdf;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** Reminders for last days: one some days before and one on the day itself, both at nine in the morning. */
public class Reminders extends BroadcastReceiver {
    static final class Item {
        String doc, title, amount;
        LocalDate day;
        int before;
        long left() { return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), day); }
    }

    static synchronized List<Item> all(Context c) {
        List<Item> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(App.prefs(c).getString("reminders", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Item x = new Item();
                x.doc = o.getString("doc"); x.title = o.getString("title"); x.amount = o.optString("amount", "");
                x.day = LocalDate.parse(o.getString("day")); x.before = o.getInt("before");
                out.add(x);
            }
        } catch (JSONException e) {
            android.util.Log.w("Paperklar", "reminders", e);
        }
        out.sort((a, b) -> a.day.compareTo(b.day));
        return out;
    }

    static Item of(Context c, String doc) {
        for (Item i : all(c)) if (i.doc.equals(doc)) return i;
        return null;
    }

    static synchronized void put(Context c, Item n) {
        List<Item> l = all(c);
        l.removeIf(x -> x.doc.equals(n.doc));
        l.add(n);
        save(c, l);
        plan(c, n);
    }

    static synchronized void remove(Context c, String doc) {
        List<Item> l = all(c);
        for (Item i : l) if (i.doc.equals(doc)) for (int k = 0; k < 2; k++) c.getSystemService(AlarmManager.class).cancel(alarm(c, doc, k));
        if (l.removeIf(x -> x.doc.equals(doc))) save(c, l);
    }

    private static void save(Context c, List<Item> l) {
        JSONArray a = new JSONArray();
        try {
            for (Item x : l) a.put(new JSONObject().put("doc", x.doc).put("title", x.title).put("amount", x.amount).put("day", x.day.toString()).put("before", x.before));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        App.prefs(c).edit().putString("reminders", a.toString()).apply();
        DeadlineWidget.refresh(c);
    }

    private static PendingIntent alarm(Context c, String doc, int kind) {
        Intent i = new Intent(c, Reminders.class).setAction("remind." + kind + "." + doc).putExtra("doc", doc);
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** First reminder: the chosen day at nine; if that is over, the next nine o'clock before the last day. */
    static LocalDateTime first(LocalDate day, int before, LocalDateTime now) {
        LocalDateTime t = day.minusDays(before).atTime(9, 0);
        if (!t.isAfter(now)) t = now.toLocalDate().atTime(9, 0).isAfter(now) ? now.toLocalDate().atTime(9, 0) : now.toLocalDate().plusDays(1).atTime(9, 0);
        return t.toLocalDate().isBefore(day) ? t : null;
    }

    /** The last one comes at nine on the day itself. */
    static boolean possible(LocalDate day, LocalDateTime now) { return day.atTime(9, 0).isAfter(now); }

    private static void plan(Context c, Item i) {
        AlarmManager m = c.getSystemService(AlarmManager.class);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime[] at = {first(i.day, i.before, now), i.day.atTime(9, 0)};
        for (int k = 0; k < 2; k++) {
            PendingIntent p = alarm(c, i.doc, k);
            m.cancel(p);
            if (at[k] != null && at[k].isAfter(now)) m.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at[k].atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), p);
        }
    }

    @Override public void onReceive(Context c, Intent in) {
        String a = in.getAction();
        if (a == null) return;
        if (!a.startsWith("remind.")) {
            // Restart, update or new time zone: only reminders whose first time is still ahead are planned again.
            for (Item i : all(c)) if (i.left() >= 0) replan(c, i);
            DeadlineWidget.refresh(c);
            return;
        }
        Item i = of(c, in.getStringExtra("doc"));
        if (i == null) return;
        c.getSystemService(NotificationManager.class).notify(i.doc.hashCode(), note(c, i));
        DeadlineWidget.refresh(c);
    }

    /** With the app lock on, the lock screen must not tell who wrote or how much it is. */
    static Notification note(Context c, Item i) {
        Context t = App.localized(c);
        boolean hidden = App.prefs(c).getBoolean("lock", false);
        Intent open = new Intent(c, LetterActivity.class).putExtra("doc", i.doc).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        String title = t.getString(R.string.notif_title, hidden ? t.getString(R.string.app_name) : i.title, Dates.show(t, i.day));
        return new Notification.Builder(c, "deadlines").setSmallIcon(R.drawable.ic_bell).setColor(Ui.GREEN).setContentTitle(title)
            .setContentText(hidden || i.amount.isEmpty() ? Dates.left(t, i.day) : Dates.left(t, i.day) + ", " + i.amount).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c, i.doc.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build();
    }

    private static void replan(Context c, Item i) {
        LocalDateTime want = i.day.minusDays(i.before).atTime(9, 0);
        if (want.isAfter(LocalDateTime.now())) { plan(c, i); return; }
        LocalDateTime last = i.day.atTime(9, 0);
        if (last.isAfter(LocalDateTime.now()))
            c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, last.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), alarm(c, i.doc, 1));
    }
}
