package com.miquel.brujula;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

public final class BrujulaConfig {
    private BrujulaConfig() {}

    public static final String SUPABASE_URL = "https://ocfsazmkorifqvhtnuoo.supabase.co";
    public static final String SUPABASE_ANON_KEY = "sb_publishable_UuPnFxL4cas-Pa0C5q4d2Q_aagSGsA-";

    public static final String HUB_URL = "https://miquelangelribas.github.io/brujula/";
    public static final String WIDGET_CONFIG_URL = "https://miquelangelribas.github.io/brujula/widget-config.json";

    // Defaults (se actualizan en remoto desde widget-config.json sin reinstalar APK)
    public static final String URL_SALUD = "https://miquelangelribas.github.io/salud-miquel-android/";
    public static final String URL_SNACKS = "https://miquelangelribas.github.io/Movement_Snacks/";
    public static final String[] PKG_SALUD_CANDIDATES = new String[] {
            "com.miquel.salud",
            "com.miquel.saludmiquel"
    };

    public static final String URL_ACADEMIA = "https://miquelangelribas.github.io/mi-estudio/";
    public static final String URL_BIBLIOTECA = "https://miquelangelribas.github.io/mi-biblioteca/";
    public static final String PKG_BIBLIOTECA = "com.miquel.mibiblioteca";

    public static final String TARGET_SALUD = "salud";
    public static final String TARGET_SNACKS = "snacks";
    public static final String TARGET_ACADEMIA = "academia";
    public static final String TARGET_BIBLIOTECA = "biblioteca";
    public static final String TARGET_HOGAR = "hogar";
    public static final String TARGET_AGUA = "agua";
    public static final String TARGET_RESUMEN = "resumen";
    public static final String TARGET_CALENDAR = "calendar";

    private static final String PREFS = "brujula_remote_cfg";
    private static final String KEY_JSON = "widget_config_json";

    public static void saveRemoteConfig(Context ctx, String json) {
        if (json == null || json.trim().isEmpty()) return;
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_JSON, json)
                .apply();
    }

    private static JSONObject getPillarObj(Context ctx, String pillarKey) {
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String raw = sp.getString(KEY_JSON, null);
            if (raw == null) return null;
            JSONObject root = new JSONObject(raw);
            JSONObject pillars = root.optJSONObject("pillars");
            return pillars != null ? pillars.optJSONObject(pillarKey) : null;
        } catch (Exception e) {
            return null;
        }
    }

    public static String getPillarTitle(Context ctx, String pillarKey, String fallback) {
        JSONObject p = getPillarObj(ctx, pillarKey);
        if (p == null) return fallback;
        String v = p.optString("title", "");
        return v.isEmpty() ? fallback : v;
    }

    public static String getChipLabel(Context ctx, String pillarKey, String fallback) {
        JSONObject p = getPillarObj(ctx, pillarKey);
        if (p == null) return fallback;
        String v = p.optString("chipLabel", "");
        return v.isEmpty() ? fallback : v;
    }

    public static String getRemoteUrl(Context ctx, String pillarKey, String field, String fallback) {
        JSONObject p = getPillarObj(ctx, pillarKey);
        if (p == null) return fallback;
        String v = p.optString(field, "");
        return v.isEmpty() ? fallback : v;
    }
}
