package com.miquel.brujula;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BrujulaWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_REFRESH = "com.miquel.brujula.ACTION_REFRESH";
    public static final String ACTION_OPEN_TARGET = "com.miquel.brujula.ACTION_OPEN_TARGET";
    public static final String ACTION_TOGGLE_AGENDA_MODE = "com.miquel.brujula.ACTION_TOGGLE_AGENDA_MODE";
    public static final String EXTRA_TARGET = "extra_target";

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        BrujulaRepository.Snapshot cached = BrujulaRepository.loadCached(context);
        for (int id : appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, id, cached);
        }
        triggerAsyncRefresh(context, appWidgetIds);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || intent.getAction() == null) return;

        String action = intent.getAction();
        if (ACTION_OPEN_TARGET.equals(action)) {
            String target = intent.getStringExtra(EXTRA_TARGET);
            LauncherHelper.openTarget(context, target);
        } else if (ACTION_REFRESH.equals(action)) {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, BrujulaWidgetProvider.class));
            triggerAsyncRefresh(context, ids);
        } else if (ACTION_TOGGLE_AGENDA_MODE.equals(action)) {
            BrujulaPrefs.toggleAgendaMode(context);
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, BrujulaWidgetProvider.class));
            triggerAsyncRefresh(context, ids);
        }
    }

    public static void refreshAllWidgetsFromApp(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(context, BrujulaWidgetProvider.class));
        if (ids == null || ids.length == 0) return;

        BrujulaRepository.Snapshot cached = BrujulaRepository.loadCached(context);
        for (int id : ids) {
            updateSingleWidget(context, mgr, id, cached);
        }
        mgr.notifyAppWidgetViewDataChanged(ids, R.id.lv_agenda);
    }

    private void triggerAsyncRefresh(final Context context, final int[] appWidgetIds) {
        if (appWidgetIds == null || appWidgetIds.length == 0) return;
        final PendingResult pr = goAsync();
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    BrujulaRepository.Snapshot fresh = BrujulaRepository.refreshAll(context);
                    AppWidgetManager mgr = AppWidgetManager.getInstance(context);
                    for (int id : appWidgetIds) {
                        updateSingleWidget(context, mgr, id, fresh);
                    }
                    mgr.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.lv_agenda);
                } finally {
                    if (pr != null) pr.finish();
                }
            }
        });
    }

    private static void updateSingleWidget(
            Context context,
            AppWidgetManager mgr,
            int appWidgetId,
            BrujulaRepository.Snapshot snap) {

        boolean isDark = BrujulaPrefs.isDarkActive(context);
        boolean isWeek = BrujulaPrefs.isWeekMode(context);
        int layoutRes = isDark ? R.layout.widget_brujula : R.layout.widget_brujula_light;

        RemoteViews views = new RemoteViews(context.getPackageName(), layoutRes);

        views.setTextViewText(R.id.tv_date, snap.dateLabel);
        views.setTextViewText(R.id.btn_snacks, BrujulaConfig.getChipLabel(context, "salud", "Snacks →"));
        views.setTextViewText(R.id.btn_biblioteca, BrujulaConfig.getChipLabel(context, "academia", "Biblioteca →"));
        views.setTextViewText(R.id.btn_agua, BrujulaConfig.getChipLabel(context, "hogar", "Agua →"));
        views.setTextViewText(R.id.tv_salud_sub, snap.saludSubtitle);
        views.setTextViewText(R.id.tv_academia_sub, snap.academiaSubtitle);
        views.setTextViewText(R.id.tv_hogar_sub, snap.hogarSubtitle);
        views.setTextViewText(R.id.tv_agenda_header, isWeek ? "PRÓXIMOS 7 DÍAS" : "AGENDA DE HOY");
        views.setTextViewText(R.id.btn_agenda_mode, isWeek ? "Ver solo hoy" : "Ver 7 días");
        views.setTextViewText(R.id.tv_sync_time,
                (snap.syncTime != null && !snap.syncTime.isEmpty()) ? snap.syncTime : "");

        // Clicks en cabecera y 3 Pilares
        views.setOnClickPendingIntent(R.id.header_title_group, buildTargetPi(context, 1, BrujulaConfig.TARGET_RESUMEN));
        views.setOnClickPendingIntent(R.id.btn_resumen, buildTargetPi(context, 2, BrujulaConfig.TARGET_RESUMEN));
        views.setOnClickPendingIntent(R.id.card_salud, buildTargetPi(context, 3, BrujulaConfig.TARGET_SALUD));
        views.setOnClickPendingIntent(R.id.btn_snacks, buildTargetPi(context, 4, BrujulaConfig.TARGET_SNACKS));
        views.setOnClickPendingIntent(R.id.card_academia, buildTargetPi(context, 5, BrujulaConfig.TARGET_ACADEMIA));
        views.setOnClickPendingIntent(R.id.btn_biblioteca, buildTargetPi(context, 6, BrujulaConfig.TARGET_BIBLIOTECA));
        views.setOnClickPendingIntent(R.id.card_hogar, buildTargetPi(context, 7, BrujulaConfig.TARGET_HOGAR));
        views.setOnClickPendingIntent(R.id.btn_agua, buildTargetPi(context, 8, BrujulaConfig.TARGET_AGUA));

        // Botón refrescar
        Intent refreshIntent = new Intent(context, BrujulaWidgetProvider.class);
        refreshIntent.setAction(ACTION_REFRESH);
        PendingIntent refreshPi = PendingIntent.getBroadcast(
                context, 9, refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.btn_refresh, refreshPi);

        // Botón cambiar modo de Agenda (Hoy <-> 7 días)
        Intent modeIntent = new Intent(context, BrujulaWidgetProvider.class);
        modeIntent.setAction(ACTION_TOGGLE_AGENDA_MODE);
        PendingIntent modePi = PendingIntent.getBroadcast(
                context, 10, modeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.btn_agenda_mode, modePi);

        // Lista desplazable de Agenda
        Intent serviceIntent = new Intent(context, AgendaWidgetService.class);
        serviceIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        serviceIntent.setData(Uri.parse(serviceIntent.toUri(Intent.URI_INTENT_SCHEME) + "&dark=" + isDark));
        views.setRemoteAdapter(R.id.lv_agenda, serviceIntent);
        views.setEmptyView(R.id.lv_agenda, R.id.tv_empty_agenda);

        // Template de clicks para filas de la Agenda (FLAG_MUTABLE requerido en Android 12+)
        Intent itemTemplate = new Intent(context, BrujulaWidgetProvider.class);
        itemTemplate.setAction(ACTION_OPEN_TARGET);
        PendingIntent itemTemplatePi = PendingIntent.getBroadcast(
                context, 100 + appWidgetId, itemTemplate,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
        views.setPendingIntentTemplate(R.id.lv_agenda, itemTemplatePi);

        mgr.updateAppWidget(appWidgetId, views);
    }

    private static PendingIntent buildTargetPi(Context context, int reqCode, String target) {
        Intent i = new Intent(context, BrujulaWidgetProvider.class);
        i.setAction(ACTION_OPEN_TARGET);
        i.putExtra(EXTRA_TARGET, target);
        return PendingIntent.getBroadcast(
                context, reqCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
