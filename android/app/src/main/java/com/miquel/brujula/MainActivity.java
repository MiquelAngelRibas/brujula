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
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_CALENDAR = 42;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private TextView tvMainDate;
    private TextView tvBriefing;
    private TextView tvSaludSub;
    private TextView tvAcademiaSub;
    private TextView tvHogarSub;
    private LinearLayout bannerCalendar;
    private LinearLayout containerAgenda;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvMainDate = findViewById(R.id.tv_main_date);
        tvBriefing = findViewById(R.id.tv_briefing);
        tvSaludSub = findViewById(R.id.tv_main_salud_sub);
        tvAcademiaSub = findViewById(R.id.tv_main_academia_sub);
        tvHogarSub = findViewById(R.id.tv_main_hogar_sub);
        bannerCalendar = findViewById(R.id.banner_calendar_perm);
        containerAgenda = findViewById(R.id.container_agenda);

        findViewById(R.id.btn_main_refresh).setOnClickListener(v -> syncNow());
        findViewById(R.id.btn_grant_calendar).setOnClickListener(v -> requestCalendarPermission());

        findViewById(R.id.main_card_salud).setOnClickListener(v -> LauncherHelper.openTarget(this, BrujulaConfig.TARGET_SALUD));
        findViewById(R.id.btn_main_snacks).setOnClickListener(v -> LauncherHelper.openTarget(this, BrujulaConfig.TARGET_SNACKS));
        findViewById(R.id.main_card_academia).setOnClickListener(v -> LauncherHelper.openTarget(this, BrujulaConfig.TARGET_ACADEMIA));
        findViewById(R.id.btn_main_biblioteca).setOnClickListener(v -> LauncherHelper.openTarget(this, BrujulaConfig.TARGET_BIBLIOTECA));
        findViewById(R.id.main_card_hogar).setOnClickListener(v -> showAddVencimientoDialog());
        findViewById(R.id.btn_main_add_aviso).setOnClickListener(v -> showAddVencimientoDialog());

        renderSnapshot(BrujulaRepository.loadCached(this));
        updateCalendarBanner();
        syncNow();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateCalendarBanner();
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
        tvMainDate.setText(snap.dateLabel);
        tvBriefing.setText(snap.briefing != null && !snap.briefing.isEmpty()
                ? snap.briefing
                : "Sin datos aún. Pulsa Sincronizar.");
        tvSaludSub.setText(snap.saludSubtitle);
        tvAcademiaSub.setText(snap.academiaSubtitle);
        tvHogarSub.setText(snap.hogarSubtitle);

        containerAgenda.removeAllViews();
        if (snap.agenda == null || snap.agenda.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Sin eventos ni vencimientos para hoy.");
            empty.setTextColor(Color.parseColor("#94A3B8"));
            empty.setTextSize(13f);
            empty.setPadding(8, 12, 8, 12);
            containerAgenda.addView(empty);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (final AgendaItem item : snap.agenda) {
            View row = inflater.inflate(R.layout.widget_agenda_item, containerAgenda, false);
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
