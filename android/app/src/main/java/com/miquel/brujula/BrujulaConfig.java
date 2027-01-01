package com.miquel.brujula;

public final class BrujulaConfig {
    private BrujulaConfig() {}

    public static final String SUPABASE_URL = "https://ocfsazmkorifqvhtnuoo.supabase.co";
    public static final String SUPABASE_ANON_KEY = "sb_publishable_UuPnFxL4cas-Pa0C5q4d2Q_aagSGsA-";

    // Pilar 1: Salud 360
    public static final String URL_SALUD = "https://miquelangelribas.github.io/salud-miquel-android/";
    public static final String URL_SNACKS = "https://miquelangelribas.github.io/Movement_Snacks/";
    public static final String[] PKG_SALUD_CANDIDATES = new String[] {
            "com.miquel.salud",
            "com.miquel.saludmiquel"
    };

    // Pilar 2: Academia 360
    public static final String URL_ACADEMIA = "https://miquelangelribas.github.io/mi-estudio/";
    public static final String URL_BIBLIOTECA = "https://miquelangelribas.github.io/mi-biblioteca/";
    public static final String PKG_BIBLIOTECA = "com.miquel.mibiblioteca";

    // Pilar 3: Hogar 360 (se irá conectando a las apps nube en Fase 2)
    public static final String TARGET_SALUD = "salud";
    public static final String TARGET_SNACKS = "snacks";
    public static final String TARGET_ACADEMIA = "academia";
    public static final String TARGET_BIBLIOTECA = "biblioteca";
    public static final String TARGET_HOGAR = "hogar";
    public static final String TARGET_AGUA = "agua";
    public static final String TARGET_RESUMEN = "resumen";
    public static final String TARGET_CALENDAR = "calendar";
}
