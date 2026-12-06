package com.khob4lt.claudeusage;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Widget d'écran d'accueil : 2 cases (5 h / hebdo). Toucher = rafraîchir. */
public class UsageWidget extends AppWidgetProvider {
    static final String ACTION_REFRESH = "com.khob4lt.claudeusage.REFRESH";

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        render(c);
        fetchAsync(c, goAsync());
    }

    @Override
    public void onReceive(Context c, Intent i) {
        if (ACTION_REFRESH.equals(i.getAction())) {
            render(c);
            fetchAsync(c, goAsync());
        } else {
            super.onReceive(c, i);
        }
    }

    private static void fetchAsync(Context c, PendingResult pr) {
        final Context app = c.getApplicationContext();
        new Thread(() -> {
            try { UsageApi.refresh(app); } catch (Exception e) { Store.saveError(app, e.getMessage()); }
            render(app);
            pr.finish();
        }).start();
    }

    /** Redessine tous les widgets avec les dernières valeurs stockées. */
    public static void render(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, UsageWidget.class));
        if (ids.length == 0) return;
        Usage u = Store.usage(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setImageViewBitmap(R.id.box5h, Ring.draw("5 heures", u.fiveHour, u.fiveReset, 300));
        v.setImageViewBitmap(R.id.boxWeek, Ring.draw("Hebdo", u.week, u.weekReset, 300));
        Intent i = new Intent(c, UsageWidget.class).setAction(ACTION_REFRESH);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.root, pi);
        v.setOnClickPendingIntent(R.id.box5h, pi);
        v.setOnClickPendingIntent(R.id.boxWeek, pi);
        m.updateAppWidget(ids, v);
    }
}
