package com.miquel.brujula;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_CALENDAR = 42;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private WebView webView;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        webView = findViewById(R.id.webview_hub);
        applySystemBars();

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        webView.addJavascriptInterface(new BrujulaBridge(), "BrujulaNative");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame()) {
                    String html = "<html><body style='background:#0f141b;color:#f8fafc;font-family:sans-serif;padding:32px;'>"
                            + "<h2>Brújula · Panel 360</h2>"
                            + "<p style='color:#94a3b8;line-height:1.5;'>No se pudo cargar la web en GitHub Pages todavía.<br/>"
                            + "Activa GitHub Pages en la rama <b>main</b> de <b>MiquelAngelRibas/brujula</b> o revisa tu conexión.</p>"
                            + "<button onclick='location.href=\"" + BrujulaConfig.HUB_URL + "\"' "
                            + "style='padding:12px 18px;border-radius:12px;border:none;background:#10b981;color:#0f172a;font-weight:bold;font-size:15px;'>Reintentar</button>"
                            + "</body></html>";
                    view.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
                }
            }
        });

        loadHubUrl(getIntent());
        syncInBackground();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        loadHubUrl(intent);
        syncInBackground();
    }

    private void loadHubUrl(Intent intent) {
        String section = intent != null ? intent.getStringExtra("section") : "";
        String url = BrujulaConfig.HUB_URL;
        if (section != null && !section.isEmpty() && !"resumen".equals(section)) {
            url = url + "#" + section;
        }
        webView.loadUrl(url);
    }

    private void applySystemBars() {
        boolean dark = BrujulaPrefs.isDarkActive(this);
        int bg = Color.parseColor(dark ? "#0F141B" : "#F1F5F9");
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        if (webView != null) webView.setBackgroundColor(bg);
    }

    private void syncInBackground() {
        executor.execute(() -> {
            BrujulaRepository.refreshAll(getApplicationContext());
            BrujulaWidgetProvider.refreshAllWidgetsFromApp(getApplicationContext());
            runOnUiThread(() -> {
                if (webView != null) {
                    webView.evaluateJavascript("window.onBrujulaNativeUpdated && window.onBrujulaNativeUpdated();", null);
                }
            });
        });
    }

    private void showCalendarPickerDialog() {
        if (!BrujulaRepository.hasCalendarPermission(this)) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_CALENDAR}, REQ_CALENDAR);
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
                        syncInBackground();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CALENDAR && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Google Calendar conectado", Toast.LENGTH_SHORT).show();
            syncInBackground();
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    private class BrujulaBridge {
        @JavascriptInterface
        public String getThemeMode() {
            return BrujulaPrefs.getThemeMode(MainActivity.this);
        }

        @JavascriptInterface
        public void setThemeMode(String mode) {
            BrujulaPrefs.setThemeMode(MainActivity.this, mode);
            runOnUiThread(() -> {
                applySystemBars();
                BrujulaWidgetProvider.refreshAllWidgetsFromApp(getApplicationContext());
            });
        }

        @JavascriptInterface
        public String getAgendaMode() {
            return BrujulaPrefs.getAgendaMode(MainActivity.this);
        }

        @JavascriptInterface
        public void setAgendaMode(String mode) {
            BrujulaPrefs.setAgendaMode(MainActivity.this, mode);
            syncInBackground();
        }

        @JavascriptInterface
        public boolean hasCalendarPermission() {
            return BrujulaRepository.hasCalendarPermission(MainActivity.this);
        }

        @JavascriptInterface
        public void requestCalendarPermission() {
            runOnUiThread(() -> ActivityCompat.requestPermissions(
                    MainActivity.this,
                    new String[]{Manifest.permission.READ_CALENDAR},
                    REQ_CALENDAR));
        }

        @JavascriptInterface
        public void openCalendarPicker() {
            runOnUiThread(MainActivity.this::showCalendarPickerDialog);
        }

        @JavascriptInterface
        public String getSnapshotJson() {
            return BrujulaRepository.getCachedSnapshotJson(MainActivity.this);
        }

        @JavascriptInterface
        public void refreshWidget() {
            syncInBackground();
        }

        @JavascriptInterface
        public void openTarget(String target) {
            runOnUiThread(() -> LauncherHelper.openTarget(MainActivity.this, target));
        }
    }
}
