package es.casa.botin;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    /** Dirección inventada y fija: las partidas guardadas van ligadas a ella. No cambiar. */
    private static final String CASA = "https://el-botin.invalid/";
    private static final long CADA = 60 * 60 * 1000L, FUERA = 10 * 60 * 1000L;

    private WebView web;
    private Actualizador act;
    private SharedPreferences pref;
    private int puesta;
    private long mirado = -CADA, salida;
    private boolean avisado;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        pref = getSharedPreferences("act", MODE_PRIVATE);
        act = new Actualizador(getFilesDir(), BuildConfig.BASE);
        web = new WebView(this);
        web.setBackgroundColor(0xFF0B3A44);
        web.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        web.setHapticFeedbackEnabled(false);
        web.setOnLongClickListener(v -> true);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setBlockNetworkLoads(true); // el juego no puede conectarse a nada: ni anuncios ni rastreo
        s.setTextZoom(100);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, android.webkit.WebResourceRequest r) { return true; }

            @Override
            public void onPageFinished(WebView v, String url) {
                v.evaluateJavascript("typeof window.atras", r -> {
                    if ("\"function\"".equals(r)) pref.edit().putInt("intentos", 0).apply();
                    else descarta();
                });
            }
        });
        setContentView(web);
        carga();
    }

    private String deFabrica(String n) {
        try (InputStream i = getAssets().open(n)) {
            return new String(Actualizador.todo(i), StandardCharsets.UTF_8);
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    private void carga() {
        int f = 0;
        try { f = Integer.parseInt(Actualizador.campo(deFabrica("version.json"), "\"version\"\\s*:\\s*(\\d{1,8})")); } catch (Exception ignored) { }
        int d = act.descargada(), n = pref.getInt("intentos", 0);
        // Si una descarga ha fallado al abrir dos veces seguidas, se vuelve a la que trae la app.
        if (d > 0 && n >= 2) { pref.edit().putInt("mala", d).putInt("intentos", 0).commit(); act.borraHasta(d); d = 0; }
        String h = null;
        puesta = f;
        if (d > f) try {
            h = act.lee(d);
            puesta = d;
            pref.edit().putInt("intentos", pref.getInt("intentos", 0) + 1).commit();
            act.borraHasta(d - 1);
        } catch (Exception e) { h = null; puesta = f; }
        if (h == null) h = deFabrica("index.html");
        web.loadDataWithBaseURL(CASA, h, "text/html", "UTF-8", null);
    }

    private void descarta() {
        int d = act.descargada();
        if (d == 0 || puesta != d) return;
        pref.edit().putInt("mala", d).putInt("intentos", 0).commit();
        act.borraHasta(d);
        carga();
    }

    private void busca() {
        long t = SystemClock.elapsedRealtime();
        if (t - mirado < CADA) return;
        mirado = t;
        final int p = puesta, m = pref.getInt("mala", 0);
        new Thread(() -> {
            try { act.busca(p, m); } catch (Exception e) { mirado = t - CADA; }
            if (act.apk > BuildConfig.VERSION_CODE) runOnUiThread(this::avisaApk);
        }).start();
    }

    /** Solo para cambios de la propia app, que son raros. */
    private void avisaApk() {
        if (avisado || isFinishing()) return;
        avisado = true;
        new AlertDialog.Builder(this).setTitle("Hay una app nueva")
            .setMessage("Descárgala e instálala encima. No se pierde nada.")
            .setPositiveButton("Descargar", (d, w) -> {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.APK))); } catch (Exception ignored) { }
            }).setNegativeButton("Ahora no", null).show();
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.atras?window.atras():false", r -> { if (!"true".equals(r)) finish(); });
    }

    @Override
    protected void onPause() { super.onPause(); web.onPause(); salida = SystemClock.elapsedRealtime(); }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        if (salida > 0 && SystemClock.elapsedRealtime() - salida > FUERA && act.descargada() > puesta) carga();
        busca();
    }

    @Override
    protected void onDestroy() { web.destroy(); super.onDestroy(); }
}
