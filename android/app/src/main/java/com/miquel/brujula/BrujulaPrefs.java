package com.miquel.brujula;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.HashSet;
import java.util.Set;

public final class BrujulaPrefs {
    private static final String PREFS = "brujula_settings";
    private static final String KEY_THEME = "theme_mode";
    private static final String KEY_AGENDA_MODE = "agenda_mode";
    private static final String KEY_EXCLUDED_CALS = "excluded_calendar_ids";

    public static final String THEME_AUTO = "auto";
    public static final String THEME_DARK = "dark";
    public static final String THEME_LIGHT = "light";

    public static final String AGENDA_TODAY = "today";
    public static final String AGENDA_WEEK = "week";

    private BrujulaPrefs() {}

    private static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String getThemeMode(Context ctx) {
        return sp(ctx).getString(KEY_THEME, THEME_AUTO);
    }

    public static void setThemeMode(Context ctx, String mode) {
        sp(ctx).edit().putString(KEY_THEME, mode).apply();
    }

    public static boolean isDarkActive(Context ctx) {
        String mode = getThemeMode(ctx);
        if (THEME_DARK.equals(mode)) return true;
        if (THEME_LIGHT.equals(mode)) return false;
        int uiMode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static String getThemeLabel(Context ctx) {
        String mode = getThemeMode(ctx);
        if (THEME_DARK.equals(mode)) return "Oscuro";
        if (THEME_LIGHT.equals(mode)) return "Claro";
        return "Auto";
    }

    public static String getAgendaMode(Context ctx) {
        return sp(ctx).getString(KEY_AGENDA_MODE, AGENDA_TODAY);
    }

    public static void setAgendaMode(Context ctx, String mode) {
        sp(ctx).edit().putString(KEY_AGENDA_MODE, mode).apply();
    }

    public static String toggleAgendaMode(Context ctx) {
        String next = AGENDA_WEEK.equals(getAgendaMode(ctx)) ? AGENDA_TODAY : AGENDA_WEEK;
        setAgendaMode(ctx, next);
        return next;
    }

    public static boolean isWeekMode(Context ctx) {
        return AGENDA_WEEK.equals(getAgendaMode(ctx));
    }

    public static Set<String> getExcludedCalendarIds(Context ctx) {
        Set<String> stored = sp(ctx).getStringSet(KEY_EXCLUDED_CALS, null);
        return stored == null ? new HashSet<>() : new HashSet<>(stored);
    }

    public static void setExcludedCalendarIds(Context ctx, Set<String> ids) {
        sp(ctx).edit().putStringSet(KEY_EXCLUDED_CALS, new HashSet<>(ids)).apply();
    }
}
