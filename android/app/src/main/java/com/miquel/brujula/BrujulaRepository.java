package com.miquel.brujula;

import android.Manifest;
import android.content.ContentUris;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BrujulaRepository {

    private static final String PREFS_NAME = "brujula_cache";
    private static final String KEY_SNAPSHOT = "snapshot_json";

    public static class Snapshot {
        public String dateLabel;
        public String syncTime;
        public String saludSubtitle;
        public String academiaSubtitle;
        public String hogarSubtitle;
        public String briefing;
        public List<AgendaItem> agenda = new ArrayList<>();
    }

    public static Snapshot loadCached(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_SNAPSHOT, null);
        if (raw == null) {
            Snapshot s = new Snapshot();
            s.dateLabel = formatSpanishDate(new Date());
            s.syncTime = "";
            s.saludSubtitle = "Garmin · Nutrición · 5 Pilares";
            s.academiaSubtitle = "UNED AEF · MB-820";
            s.hogarSubtitle = "Finanzas · Vencimientos";
            s.briefing = "Pulsa Sincronizar para cargar tus datos de hoy.";
            return s;
        }
        try {
            JSONObject obj = new JSONObject(raw);
            Snapshot s = new Snapshot();
            s.dateLabel = formatSpanishDate(new Date());
            s.syncTime = obj.optString("syncTime", "");
            s.saludSubtitle = obj.optString("saludSubtitle", "Garmin · Nutrición · 5 Pilares");
            s.academiaSubtitle = obj.optString("academiaSubtitle", "UNED AEF · MB-820");
            s.hogarSubtitle = obj.optString("hogarSubtitle", "Finanzas · Vencimientos");
            s.briefing = obj.optString("briefing", "");
            JSONArray arr = obj.optJSONArray("agenda");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    s.agenda.add(AgendaItem.fromJson(arr.getJSONObject(i)));
                }
            }
            return s;
        } catch (Exception e) {
            Snapshot s = new Snapshot();
            s.dateLabel = formatSpanishDate(new Date());
            s.saludSubtitle = "Garmin · Nutrición · 5 Pilares";
            s.academiaSubtitle = "UNED AEF · MB-820";
            s.hogarSubtitle = "Finanzas · Vencimientos";
            return s;
        }
    }

    private static void saveCache(Context context, Snapshot s) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("syncTime", s.syncTime);
            obj.put("saludSubtitle", s.saludSubtitle);
            obj.put("academiaSubtitle", s.academiaSubtitle);
            obj.put("hogarSubtitle", s.hogarSubtitle);
            obj.put("briefing", s.briefing);
            JSONArray arr = new JSONArray();
            for (AgendaItem item : s.agenda) {
                arr.put(item.toJson());
            }
            obj.put("agenda", arr);
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_SNAPSHOT, obj.toString())
                    .apply();
        } catch (Exception ignored) {
        }
    }

    public static Snapshot refreshAll(Context context) {
        Snapshot s = new Snapshot();
        Date now = new Date();
        s.dateLabel = formatSpanishDate(now);
        s.syncTime = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now);
        s.saludSubtitle = "Garmin · Nutrición · 5 Pilares";
        s.academiaSubtitle = "UNED AEF · MB-820";
        s.hogarSubtitle = "Finanzas · Vencimientos";

        String todayIso = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now);
        int todayMonZero = getMondayZeroDayOfWeek();

        int garminCount = 0;
        int estudioCount = 0;
        int calendarCount = 0;
        int hogarCount = 0;

        // 1. Salud 360: Garmin diario + actividades + plan opcional
        try {
            JSONArray diario = supabaseGet("/rest/v1/salud_garmin_diario?order=fecha.desc&limit=1");
            if (diario != null && diario.length() > 0) {
                JSONObject d = diario.getJSONObject(0);
                List<String> parts = new ArrayList<>();
                if (!d.isNull("body_battery_max")) {
                    parts.add("BB " + d.optInt("body_battery_max"));
                }
                if (!d.isNull("fc_reposo")) {
                    parts.add("FC " + d.optInt("fc_reposo"));
                }
                if (!d.isNull("pasos") && d.optInt("pasos") > 0) {
                    parts.add(d.optInt("pasos") + " pasos");
                }
                if (!parts.isEmpty()) {
                    s.saludSubtitle = join(parts, " · ");
                }
            }

            // Plan de entreno programado para hoy (tabla opcional salud_garmin_plan)
            JSONArray plan = supabaseGet("/rest/v1/salud_garmin_plan?fecha=eq." + todayIso + "&order=hora.asc");
            if (plan != null) {
                for (int i = 0; i < plan.length(); i++) {
                    JSONObject p = plan.getJSONObject(i);
                    String hora = p.optString("hora", "Hoy");
                    if (hora.length() > 5) hora = hora.substring(0, 5);
                    String titulo = p.optString("titulo", "Entreno programado");
                    s.agenda.add(new AgendaItem(
                            AgendaItem.CAT_GARMIN,
                            hora + " · Garmin Coach",
                            titulo,
                            BrujulaConfig.TARGET_SALUD,
                            hora.matches("\\d\\d:\\d\\d") ? hora : "07:00"
                    ));
                    garminCount++;
                }
            }

            // Actividades realizadas hoy en Garmin
            JSONArray acts = supabaseGet("/rest/v1/salud_garmin_actividades?fecha=eq." + todayIso + "&order=hora.asc");
            if (acts != null) {
                for (int i = 0; i < acts.length(); i++) {
                    JSONObject a = acts.getJSONObject(i);
                    String hora = a.optString("hora", "Hoy");
                    if (hora.length() > 5) hora = hora.substring(0, 5);
                    String titulo = a.optString("titulo", "Entreno Garmin");
                    double mins = a.optDouble("duracion_min", 0);
                    String suffix = mins > 0 ? " (" + Math.round(mins) + " min)" : "";
                    s.agenda.add(new AgendaItem(
                            AgendaItem.CAT_GARMIN,
                            hora + " · Garmin ✓",
                            titulo + suffix,
                            BrujulaConfig.TARGET_SALUD,
                            hora.matches("\\d\\d:\\d\\d") ? hora : "07:30"
                    ));
                    garminCount++;
                }
            }
        } catch (Exception ignored) {
        }

        // 2. Academia 360: sesiones activas de hoy en mi-estudio
        try {
            JSONArray sesiones = supabaseGet(
                    "/rest/v1/estudios_sesiones?fecha_inicio=lte." + todayIso
                            + "&fecha_fin=gte." + todayIso + "&order=orden.asc");
            List<String> todayTags = new ArrayList<>();
            if (sesiones != null) {
                for (int i = 0; i < sesiones.length(); i++) {
                    JSONObject ses = sesiones.getJSONObject(i);
                    JSONArray dias = ses.optJSONArray("dias_semana");
                    boolean matchesToday = (dias == null || dias.length() == 0);
                    if (!matchesToday) {
                        for (int j = 0; j < dias.length(); j++) {
                            if (dias.optInt(j, -1) == todayMonZero) {
                                matchesToday = true;
                                break;
                            }
                        }
                    }
                    if (matchesToday) {
                        String curso = ses.optString("curso_id", "").toUpperCase(Locale.ROOT);
                        String etiqueta = ses.optString("etiqueta", "");
                        String titulo = ses.optString("titulo", "Sesión de estudio");
                        if (!etiqueta.isEmpty()) todayTags.add(etiqueta);
                        s.agenda.add(new AgendaItem(
                                AgendaItem.CAT_ESTUDIO,
                                "Hoy · " + (curso.isEmpty() ? "Estudio" : curso),
                                titulo,
                                BrujulaConfig.TARGET_ACADEMIA,
                                "18:00"
                        ));
                        estudioCount++;
                    }
                }
            }
            if (!todayTags.isEmpty()) {
                s.academiaSubtitle = "Hoy: " + join(todayTags, " · ");
            } else {
                // Buscar próximo bloque si hoy es descanso
                JSONArray nextSes = supabaseGet(
                        "/rest/v1/estudios_sesiones?fecha_fin=gte." + todayIso + "&order=fecha_inicio.asc&limit=1");
                if (nextSes != null && nextSes.length() > 0) {
                    JSONObject ns = nextSes.getJSONObject(0);
                    s.academiaSubtitle = "Próx: " + ns.optString("etiqueta", "UNED AEF · MB-820");
                }
            }
        } catch (Exception ignored) {
        }

        // 3. Google Calendar nativo del teléfono (eventos de hoy)
        if (hasCalendarPermission(context)) {
            List<AgendaItem> calItems = readTodayCalendarEvents(context);
            s.agenda.addAll(calItems);
            calendarCount = calItems.size();
        } else {
            s.agenda.add(new AgendaItem(
                    AgendaItem.CAT_CALENDAR,
                    "Google Calendar",
                    "Pulsa aquí para activar tus citas de hoy",
                    BrujulaConfig.TARGET_RESUMEN,
                    "08:00"
            ));
        }

        // 4. Hogar 360: vencimientos y suscripciones próximos (14 días)
        try {
            Calendar calLimit = Calendar.getInstance();
            calLimit.add(Calendar.DAY_OF_YEAR, 14);
            String limitIso = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calLimit.getTime());

            JSONArray vencs = supabaseGet(
                    "/rest/v1/hogar_vencimientos?completado=eq.false&fecha_vencimiento=lte."
                            + limitIso + "&order=fecha_vencimiento.asc&limit=5");
            if (vencs != null && vencs.length() > 0) {
                for (int i = 0; i < vencs.length(); i++) {
                    JSONObject v = vencs.getJSONObject(i);
                    String fecha = v.optString("fecha_vencimiento", todayIso);
                    String titulo = v.optString("titulo", "Vencimiento");
                    String cat = v.optString("categoria", "Hogar");
                    String badge = buildDaysDeltaLabel(todayIso, fecha);
                    s.agenda.add(new AgendaItem(
                            AgendaItem.CAT_HOGAR,
                            badge + " · " + cat,
                            titulo,
                            BrujulaConfig.TARGET_HOGAR,
                            "20:00"
                    ));
                    hogarCount++;
                }
                s.hogarSubtitle = hogarCount == 1
                        ? "1 aviso próximo · Finanzas"
                        : hogarCount + " avisos próximos · Finanzas";
            }
        } catch (Exception ignored) {
        }

        // Ordenar agenda del día por hora/prioridad
        Collections.sort(s.agenda, new Comparator<AgendaItem>() {
            @Override
            public int compare(AgendaItem a, AgendaItem b) {
                return a.sortKey.compareTo(b.sortKey);
            }
        });

        // Construir briefing compacto
        StringBuilder br = new StringBuilder();
        br.append("• Salud 360: ").append(s.saludSubtitle);
        if (garminCount > 0) br.append(" (").append(garminCount).append(" entreno)");
        br.append("\n• Academia 360: ").append(estudioCount > 0 ? s.academiaSubtitle : "Día libre / repaso opcional");
        br.append("\n• Calendar: ").append(hasCalendarPermission(context)
                ? (calendarCount == 0 ? "Sin citas hoy" : calendarCount + " evento(s) hoy")
                : "Pendiente activar permiso");
        br.append("\n• Hogar 360: ").append(hogarCount == 0 ? "Sin vencimientos próximos" : hogarCount + " aviso(s) en los próximos 14 días");
        s.briefing = br.toString();

        saveCache(context, s);
        return s;
    }

    public static boolean addHogarVencimiento(String titulo, String fechaIso, String categoria) {
        try {
            URL url = new URL(BrujulaConfig.SUPABASE_URL + "/rest/v1/hogar_vencimientos");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setDoOutput(true);
            conn.setRequestProperty("apikey", BrujulaConfig.SUPABASE_ANON_KEY);
            conn.setRequestProperty("Authorization", "Bearer " + BrujulaConfig.SUPABASE_ANON_KEY);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Prefer", "return=minimal");

            JSONObject body = new JSONObject();
            body.put("titulo", titulo);
            body.put("fecha_vencimiento", fechaIso);
            body.put("categoria", categoria);
            body.put("completado", false);

            byte[] out = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(out);
            }
            int code = conn.getResponseCode();
            conn.disconnect();
            return code >= 200 && code < 300;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean hasCalendarPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR)
                == PackageManager.PERMISSION_GRANTED;
    }

    private static List<AgendaItem> readTodayCalendarEvents(Context context) {
        List<AgendaItem> list = new ArrayList<>();
        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_YEAR, 1);

        Uri.Builder builder = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(builder, start.getTimeInMillis());
        ContentUris.appendId(builder, end.getTimeInMillis());

        String[] projection = new String[]{
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY
        };

        try (Cursor cursor = context.getContentResolver().query(
                builder.build(),
                projection,
                null,
                null,
                CalendarContract.Instances.BEGIN + " ASC")) {
            if (cursor != null) {
                SimpleDateFormat hhmm = new SimpleDateFormat("HH:mm", Locale.getDefault());
                while (cursor.moveToNext()) {
                    String title = cursor.getString(0);
                    long beginMs = cursor.getLong(1);
                    int allDay = cursor.getInt(2);
                    if (title == null || title.trim().isEmpty()) continue;

                    String timeLabel = (allDay == 1) ? "Todo el día" : hhmm.format(new Date(beginMs));
                    String sortKey = (allDay == 1) ? "06:00" : timeLabel;
                    list.add(new AgendaItem(
                            AgendaItem.CAT_CALENDAR,
                            timeLabel + " · Calendar",
                            title.trim(),
                            BrujulaConfig.TARGET_CALENDAR,
                            sortKey
                    ));
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private static JSONArray supabaseGet(String pathAndQuery) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(BrujulaConfig.SUPABASE_URL + pathAndQuery);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(7000);
            conn.setReadTimeout(7000);
            conn.setRequestProperty("apikey", BrujulaConfig.SUPABASE_ANON_KEY);
            conn.setRequestProperty("Authorization", "Bearer " + BrujulaConfig.SUPABASE_ANON_KEY);
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;

            InputStream is = conn.getInputStream();
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            br.close();
            return new JSONArray(sb.toString());
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static String formatSpanishDate(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE, d 'de' MMMM", new Locale("es", "ES"));
        String raw = sdf.format(date);
        if (raw.isEmpty()) return raw;
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    private static int getMondayZeroDayOfWeek() {
        int dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK); // Sun=1, Mon=2 .. Sat=7
        return (dow == Calendar.SUNDAY) ? 6 : (dow - 2);
    }

    private static String buildDaysDeltaLabel(String todayIso, String dueIso) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date d1 = sdf.parse(todayIso);
            Date d2 = sdf.parse(dueIso);
            if (d1 == null || d2 == null) return dueIso;
            long diffDays = Math.round((d2.getTime() - d1.getTime()) / 86400000.0);
            if (diffDays < 0) return "Vencido";
            if (diffDays == 0) return "Hoy";
            if (diffDays == 1) return "Mañana";
            return "En " + diffDays + " días";
        } catch (Exception e) {
            return dueIso;
        }
    }

    private static String join(List<String> items, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(items.get(i));
        }
        return sb.toString();
    }
}
