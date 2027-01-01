package com.miquel.brujula;

import android.Manifest;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_CALENDAR = 42;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private ScrollView mainScroll;
    private TextView tvMainBrand;
    private TextView tvMainDate;
    private TextView tvBriefingLabel;
    private TextView tvBriefing;
    private TextView tvPilaresLabel;
    private TextView tvMainAgendaLabel;
    private TextView tvSaludTitle;
    private TextView tvSaludSub;
    private TextView tvAcademiaTitle;
    private TextView tvAcademiaSub;
    private TextView tvHogarTitle;
    private TextView tvHogarSub;
    private TextView btnRefresh;
    private TextView btnPickTheme;
    private TextView btnPickAgendaMode;
    private TextView btnPickCalendars;
    private TextView btnSnacks;
    private TextView btnBiblioteca;
    private TextView btnAddAviso;
    private LinearLayout cardBriefing;
    private LinearLayout cardSalud;
    private LinearLayout cardAcademia;
    private LinearLayout cardHogar;
    private LinearLayout bannerCalendar;
    private LinearLayout containerAgenda;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mainScroll = findViewById(R.id.main_scroll);
        tvMainBrand = findViewById(R.id.tv_main_brand);
        tvMainDate = findViewById(R.id.tv_main_date);
        tvBriefingLabel = findViewById(R.id.tv_briefing_label);
        tvBriefing = findViewById(R.id.tv_briefing);
        tvPilaresLabel = findViewById(R.id.tv_pilares_label);
        tvMainAgendaLabel = findViewById(R.id.tv_main_agenda_label);
        tvSaludTitle = findViewById(R.id.tv_main_salud_title);
        tvSaludSub = findViewById(R.id.tv_main_salud_sub);
        tvAcademiaTitle = findViewById(R.id.tv_main_academia_title);
        tvAcademiaSub = findViewById(R.id.tv_main_academia_sub);
        tvHogarTitle = findViewById(R.id.tv_main_hogar_title);
        tvHogarSub = findViewById(R.id.tv_main_hogar_sub);
        btnRefresh = findViewById(R.id.btn_main_refresh);
        btnPickTheme = findViewById(R.id.btn_pick_theme);
        btnPickAgendaMode = findViewById(R.id.btn_pick_agenda_mode);
        btnPickCalendars = findViewById(R.id.btn_pick_calendars);
        btnSnacks = findViewById(R.id.btn_main_snacks);
        btnBiblioteca = findViewById(R.id.btn_main_biblioteca);
        btnAddAviso = findViewById(R.id.btn_main_add_aviso);
        cardBriefing = findViewById(R.id.card_briefing);
        cardSalud = findViewById(R.id.main_card_salud);
        cardAcademia = findViewById(R.id.main_card_academia);
        cardHogar = findViewById(R.id.main_card_hogar);
        bannerCalendar = findViewById(R.id.banner_calendar_perm);
        containerAgenda = findViewById(R.id.container_agenda);

        btnRefresh.setOnClickListener(v -> syncNow());
        btnPickTheme.setOnClickListener(v -> showThemeDialog());
        btnPickAgendaMode.setOnClickListener(v -> {
            BrujulaPrefs.toggleAgendaMode(this);
            updateControlLabels();
            syncNow();
        });
        btnPickCalendars.setOnClickListener(v -> showCalendarPickerDialog());

        findViewById(R.id.btn_grant_calendar).setOnClickListener(v -> requestCalendarPermission());

        cardSalud.setOnClickListener(v -> LauncherHelper.openTarget(this, BrujulaConfig.TARGET_SALUD));
        btnSnacks.setOnClickListener(v -> LauncherHelper.openTarget(this, BrujulaConfig.TARGET_SNACKS));
        cardAcademia.setOnClickListener(v -> LauncherHelper.openTarget(this, BrujulaConfig.TARGET_ACADEMIA));
        btnBiblioteca.setOnClickListener(v -> LauncherHelper.openTarget(this, BrujulaConfig.TARGET_BIBLIOTECA));
        cardHogar.setOnClickListener(v -> showAddVencimientoDialog());
        btnAddAviso.setOnClickListener(v -> showAddVencimientoDialog());

        applyThemeUi();
        updateControlLabels();
        renderSnapshot(BrujulaRepository.loadCached(this));
        updateCalendarBanner();
        syncNow();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyThemeUi();
        updateControlLabels();
        updateCalendarBanner();
    }

    private void applyThemeUi() {
        boolean dark = BrujulaPrefs.isDarkActive(this);

        mainScroll.setBackgroundColor(Color.parseColor(dark ? "#0F141B" : "#F1F5F9"));
        getWindow().setStatusBarColor(Color.parseColor(dark ? "#0F141B" : "#F1F5F9"));
        getWindow().setNavigationBarColor(Color.parseColor(dark ? "#0F141B" : "#F1F5F9"));

        int textPrimary = Color.parseColor(dark ? "#F8FAFC" : "#0F172A");
        int textSecondary = Color.parseColor(dark ? "#94A3B8" : "#475569");
        int textBody = Color.parseColor(dark ? "#E2E8F0" : "#1E293B");
        int pillBg = dark ? R.drawable.bg_pill_chip : R.drawable.bg_pill_chip_light;
        int neutralBg = dark ? R.drawable.bg_card_neutral : R.drawable.bg_widget_container_light;

        tvMainBrand.setTextColor(textSecondary);
        tvMainDate.setTextColor(textPrimary);
        tvBriefingLabel.setTextColor(textSecondary);
        tvBriefing.setTextColor(textBody);
        tvPilaresLabel.setTextColor(textSecondary);
        tvMainAgendaLabel.setTextColor(textSecondary);

        cardBriefing.setBackgroundResource(neutralBg);
        containerAgenda.setBackgroundResource(neutralBg);

        cardSalud.setBackgroundResource(dark ? R.drawable.bg_card_salud : R.drawable.bg_card_salud_light);
        tvSaludTitle.setTextColor(Color.parseColor(dark ? "#F8FAFC" : "#064E3B"));
        tvSaludSub.setTextColor(Color.parseColor(dark ? "#B8D8CC" : "#047857"));

        cardAcademia.setBackgroundResource(dark ? R.drawable.bg_card_academia : R.drawable.bg_card_academia_light);
        tvAcademiaTitle.setTextColor(Color.parseColor(dark ? "#F8FAFC" : "#3B0764"));
        tvAcademiaSub.setTextColor(Color.parseColor(dark ? "#D0C4F5" : "#6D28D9"));

        cardHogar.setBackgroundResource(dark ? R.drawable.bg_card_hogar : R.drawable.bg_card_hogar_light);
        tvHogarTitle.setTextColor(Color.parseColor(dark ? "#F8FAFC" : "#78350F"));
        tvHogarSub.setTextColor(Color.parseColor(dark ? "#EAD7B7" : "#B45309"));

        TextView[] pills = new TextView[]{btnRefresh, btnPickTheme, btnPickAgendaMode, btnPickCalendars, btnSnacks, btnBiblioteca, btnAddAviso};
        for (TextView p : pills) {
            p.setBackgroundResource(pillBg);
            p.setTextColor(textBody);
        }
    }

    private void updateControlLabels() {
        btnPickTheme.setText("Tema: " + BrujulaPrefs.getThemeLabel(this));
        boolean week = BrujulaPrefs.isWeekMode(this);
        btnPickAgendaMode.setText(week ? "Agenda: 7 días" : "Agenda: Hoy");
        tvMainAgendaLabel.setText(week ? "AGENDA · PRÓXIMOS 7 DÍAS" : "AGENDA UNIFICADA DE HOY");
    }

    private void showThemeDialog() {
        final String[] labels = new String[]{"Automático (según el móvil)", "Claro", "Oscuro"};
        final String[] values = new String[]{BrujulaPrefs.THEME_AUTO, BrujulaPrefs.THEME_LIGHT, BrujulaPrefs.THEME_DARK};
        String current = BrujulaPrefs.getThemeMode(this);
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) checked = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("Apariencia de Brújula")
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        BrujulaPrefs.setThemeMode(MainActivity.this, values[which]);
                        dialog.dismiss();
                        applyThemeUi();
                        updateControlLabels();
                        renderSnapshot(BrujulaRepository.loadCached(MainActivity.this));
                        BrujulaWidgetProvider.refreshAllWidgetsFromApp(MainActivity.this);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void showCalendarPickerDialog() {
        if (!BrujulaRepository.hasCalendarPermission(this)) {
            requestCalendarPermission();
            return;
        }
        final List<BrujulaRepository.CalendarInfo> cals = BrujulaRepository.listDeviceCalendars(this);
        if (cals.isEmpty()) {
            Toast.makeText(this, "No se encontraron calendarios visibles", Toast.LENGTH_SHORT).show();
            return;
        }

        final Set<String> excluded = BrujulaPrefs.getExcludedCalendarIds(this);
        final String[] names = new String[cals.size()];
        final boolean[] checked = new boolean[cals.size()];

        for (int i = 0; i < cals.size(); i++) {
            BrujulaRepository.CalendarInfo ci = cals.get(i);
            names[i] = ci.accountName.isEmpty() ? ci.displayName : (ci.displayName + " (" + ci.accountName + ")");
            checked[i] = !excluded.contains(ci.id);
        }

        new AlertDialog.Builder(this)
                .setTitle("Calendarios visibles en Brújula")
                .setMultiChoiceItems(names, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which, boolean isChecked) {
                        checked[which] = isChecked;
                    }
                })
                .setPositiveButton("Aplicar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Set<String> newExcluded = new HashSet<>();
                        for (int i = 0; i < cals.size(); i++) {
                            if (!checked[i]) newExcluded.add(cals.get(i).id);
                        }
                        BrujulaPrefs.setExcludedCalendarIds(MainActivity.this, newExcluded);
                        syncNow();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void updateCalendarBanner() {
        bannerCalendar.setVisibility(
                BrujulaRepository.hasCalendarPermission(this) ? View.GONE : View.VISIBLE);
    }

    private void requestCalendarPermission() {
        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.READ_CALENDAR},
                REQ_CALENDAR);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CALENDAR) {
            updateCalendarBanner();
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Google Calendar conectado", Toast.LENGTH_SHORT).show();
                syncNow();
            }
        }
    }

    private void syncNow() {
        executor.execute(() -> {
            BrujulaRepository.Snapshot fresh = BrujulaRepository.refreshAll(getApplicationContext());
            BrujulaWidgetProvider.refreshAllWidgetsFromApp(getApplicationContext());
            runOnUiThread(() -> renderSnapshot(fresh));
        });
    }

    private void renderSnapshot(BrujulaRepository.Snapshot snap) {
        boolean dark = BrujulaPrefs.isDarkActive(this);
        tvMainDate.setText(snap.dateLabel);
        tvBriefing.setText(snap.briefing != null && !snap.briefing.isEmpty()
                ? snap.briefing
                : "Sin datos aún. Pulsa Sync.");
        tvSaludSub.setText(snap.saludSubtitle);
        tvAcademiaSub.setText(snap.academiaSubtitle);
        tvHogarSub.setText(snap.hogarSubtitle);

        containerAgenda.removeAllViews();
        if (snap.agenda == null || snap.agenda.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Sin eventos ni vencimientos en este periodo.");
            empty.setTextColor(Color.parseColor(dark ? "#94A3B8" : "#64748B"));
            empty.setTextSize(14f);
            empty.setPadding(8, 12, 8, 12);
            containerAgenda.addView(empty);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        int rowLayout = dark ? R.layout.widget_agenda_item : R.layout.widget_agenda_item_light;
        for (final AgendaItem item : snap.agenda) {
            View row = inflater.inflate(rowLayout, containerAgenda, false);
            ImageView bar = row.findViewById(R.id.iv_bar);
            TextView meta = row.findViewById(R.id.tv_item_meta);
            TextView title = row.findViewById(R.id.tv_item_title);

            meta.setText(item.meta);
            title.setText(item.title);
            switch (item.category) {
                case AgendaItem.CAT_GARMIN:
                    bar.setImageResource(R.drawable.bar_green);
                    break;
                case AgendaItem.CAT_ESTUDIO:
                    bar.setImageResource(R.drawable.bar_purple);
                    break;
                case AgendaItem.CAT_HOGAR:
                    bar.setImageResource(R.drawable.bar_amber);
                    break;
                case AgendaItem.CAT_CALENDAR:
                default:
                    bar.setImageResource(R.drawable.bar_blue);
                    break;
            }
            row.setOnClickListener(v -> LauncherHelper.openTarget(MainActivity.this, item.target));
            containerAgenda.addView(row);
        }
    }

    private void showAddVencimientoDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 32, 48, 16);

        final EditText etTitle = new EditText(this);
        etTitle.setHint("Ej: Renovar seguro coche / Factura agua");
        layout.addView(etTitle);

        final EditText etDate = new EditText(this);
        etDate.setHint("Fecha (YYYY-MM-DD)");
        etDate.setInputType(InputType.TYPE_CLASS_TEXT);
        etDate.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
        layout.addView(etDate);

        final EditText etCat = new EditText(this);
        etCat.setHint("Categoría (Suscripción / Agua / Finanzas)");
        etCat.setText("Suscripción");
        layout.addView(etCat);

        new AlertDialog.Builder(this)
                .setTitle("Hogar 360 · Nuevo aviso")
                .setView(layout)
                .setPositiveButton("Guardar en nube", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String title = etTitle.getText().toString().trim();
                        String fecha = etDate.getText().toString().trim();
                        String cat = etCat.getText().toString().trim();
                        if (title.isEmpty() || fecha.isEmpty()) {
                            Toast.makeText(MainActivity.this, "Indica título y fecha", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        executor.execute(() -> {
                            boolean ok = BrujulaRepository.addHogarVencimiento(title, fecha, cat.isEmpty() ? "Hogar" : cat);
                            runOnUiThread(() -> {
                                if (ok) {
                                    Toast.makeText(MainActivity.this, "Aviso guardado en Supabase", Toast.LENGTH_SHORT).show();
                                    syncNow();
                                } else {
                                    Toast.makeText(MainActivity.this, "Error al guardar (revisa tabla hogar_vencimientos)", Toast.LENGTH_LONG).show();
                                }
                            });
                        });
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
