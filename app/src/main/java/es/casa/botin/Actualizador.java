package es.casa.botin;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Baja el juego nuevo, comprueba que ha llegado entero y lo deja listo para la próxima apertura. */
final class Actualizador {
    private static final int MAXIMO = 20 * 1024 * 1024;
    private final File dir;
    private final String base;
    /** Versión de la app que pide el servidor. */
    volatile int apk = 0;

    Actualizador(File dir, String base) { this.dir = dir; this.base = base; }

    private File juego(int v) { return new File(dir, "juego-" + v + ".html"); }

    /** Versión descargada más reciente, o 0. */
    int descargada() {
        int m = 0;
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs) {
            Matcher x = Pattern.compile("juego-(\\d{1,8})\\.html").matcher(f.getName());
            if (x.matches()) m = Math.max(m, Integer.parseInt(x.group(1)));
        }
        return m;
    }

    String lee(int v) throws IOException {
        try (InputStream i = new FileInputStream(juego(v))) { return new String(todo(i), StandardCharsets.UTF_8); }
    }

    /** Borra las descargas hasta la versión indicada, incluida. */
    void borraHasta(int v) {
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs) {
            Matcher x = Pattern.compile("juego-(\\d{1,8})\\.html").matcher(f.getName());
            if (x.matches() && Integer.parseInt(x.group(1)) <= v) f.delete();
        }
    }

    /** Devuelve true si ha dejado lista una versión nueva. */
    boolean busca(int actual, int mala) throws Exception {
        String j = new String(baja("version.json?t=" + System.currentTimeMillis()), StandardCharsets.UTF_8);
        int v = Integer.parseInt(campo(j, "\"version\"\\s*:\\s*(\\d{1,8})"));
        apk = Integer.parseInt(campo(j, "\"apk\"\\s*:\\s*(\\d{1,8})"));
        String sha = campo(j, "\"sha256\"\\s*:\\s*\"([0-9a-f]{64})\"");
        if (v <= actual || v == mala || v <= descargada()) return false;
        byte[] h = baja("index.html?v=" + v);
        StringBuilder s = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(h)) s.append(String.format("%02x", b));
        if (!s.toString().equals(sha)) return false;
        File t = new File(dir, "bajando.tmp");
        try (FileOutputStream o = new FileOutputStream(t)) { o.write(h); o.getFD().sync(); }
        return t.renameTo(juego(v));
    }

    static String campo(String j, String re) throws IOException {
        Matcher m = Pattern.compile(re).matcher(j);
        if (!m.find()) throw new IOException("version.json no válido");
        return m.group(1);
    }

    private byte[] baja(String n) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(base + n).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(20000);
        c.setUseCaches(false);
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            try (InputStream i = c.getInputStream()) { return todo(i); }
        } finally { c.disconnect(); }
    }

    static byte[] todo(InputStream i) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        for (int n; (n = i.read(b)) > 0; ) {
            o.write(b, 0, n);
            if (o.size() > MAXIMO) throw new IOException("Demasiado grande");
        }
        return o.toByteArray();
    }
}
