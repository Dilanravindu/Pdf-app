package com.asuralabs.pdf;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;

import java.util.List;

/** Home screen widget with the next three last days. */
public class DeadlineWidget extends AppWidgetProvider {
    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return;
        int[] ids = m.getAppWidgetIds(new ComponentName(c, DeadlineWidget.class));
        if (ids != null && ids.length > 0) m.updateAppWidget(ids, views(c));
    }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { m.updateAppWidget(ids, views(c)); }

    private static RemoteViews views(Context c) {
        Context t = App.localized(c);
        List<Reminders.Item> l = Reminders.all(c);
        l.removeIf(i -> i.left() < 0);
        boolean hidden = App.prefs(c).getBoolean("lock", false);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setTextViewText(R.id.w_day1, l.isEmpty() ? t.getString(R.string.widget_empty) : Dates.show(t, l.get(0).day) + ", " + Dates.left(t, l.get(0).day));
        v.setTextViewText(R.id.w_name1, l.isEmpty() ? t.getString(R.string.app_name) : hidden ? "" : l.get(0).title + (l.get(0).amount.isEmpty() ? "" : ", " + l.get(0).amount));
        int[] rows = {R.id.w_line2, R.id.w_line3};
        for (int k = 0; k < 2; k++) {
            boolean on = l.size() > k + 1;
            v.setViewVisibility(rows[k], on ? View.VISIBLE : View.GONE);
            if (on) v.setTextViewText(rows[k], Dates.show(t, l.get(k + 1).day) + (hidden ? "" : ": " + l.get(k + 1).title));
        }
        v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, 1, new Intent(c, HomeActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return v;
    }
}
