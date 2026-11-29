package de.rezepte.app;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Hält den Ordner mit der Oberfläche (HTML, Rezepte, Fotos) aktuell.
 * Quelle ist entweder die APK selbst oder das GitHub-Repo. manifest.txt:
 * erste Zeile "built <zahl>", danach je Datei "<sha256> <pfad>".
 */
final class Updater {
    static final String MANIFEST = "manifest.txt";

    interface Source { InputStream open(String name) throws IOException; }

    static final class Manifest {
        long built;
        final Map<String, String> files = new LinkedHashMap<>();
        byte[] raw;
    }

    static Source http(final String base) {
        return new Source() {
            public InputStream open(String name) throws IOException {
                HttpURLConnection c = (HttpURLConnection) new URL(base + name).openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(20000);
                c.setUseCaches(false);
                if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode() + " " + name);
                return c.getInputStream();
            }
        };
    }

    static Manifest parse(InputStream in) throws IOException {
        Manifest m = new Manifest();
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try { copy(in, buf); } finally { in.close(); }
        m.raw = buf.toByteArray();
        String[] lines = new String(m.raw, StandardCharsets.UTF_8).split("\n");
        if (lines.length < 2 || !lines[0].startsWith("built ")) throw new IOException("manifest");
        m.built = Long.parseLong(lines[0].substring(6).trim());
        for (int i = 1; i < lines.length; i++) {
            String l = lines[i].trim();
            if (l.isEmpty()) continue;
            int sp = l.indexOf(' ');
            if (sp != 64) throw new IOException("manifest line " + i);
            String name = l.substring(sp + 1).trim();
            if (!name.matches("[A-Za-z0-9_][A-Za-z0-9_./-]*") || name.contains("..") || name.equals(MANIFEST))
                throw new IOException("name " + name);
            m.files.put(name, l.substring(0, sp));
        }
        if (!m.files.containsKey("index.html")) throw new IOException("no index");
        return m;
    }

    /** Übernimmt den Stand der Quelle nach dir, wenn er neuer ist. true = es hat sich etwas geändert. */
    static boolean sync(Source src, File dir, File tmp) throws Exception {
        Manifest remote = parse(src.open(MANIFEST));
        Manifest local = null;
        try { local = parse(new FileInputStream(new File(dir, MANIFEST))); } catch (Exception ignored) { }
        if (local != null && local.built >= remote.built && new File(dir, "index.html").isFile()) return false;

        delete(tmp);
        if (!tmp.mkdirs()) throw new IOException("mkdir");
        for (Map.Entry<String, String> e : remote.files.entrySet()) {
            File out = new File(tmp, e.getKey());
            out.getParentFile().mkdirs();
            File have = new File(dir, e.getKey());
            boolean same = local != null && e.getValue().equals(local.files.get(e.getKey())) && have.isFile();
            InputStream in = same ? new FileInputStream(have) : src.open(e.getKey());
            try (OutputStream o = new FileOutputStream(out)) { copy(in, o); } finally { in.close(); }
            if (!sha256(out).equals(e.getValue())) { delete(tmp); throw new IOException("hash " + e.getKey()); }
        }
        try (OutputStream o = new FileOutputStream(new File(tmp, MANIFEST))) { o.write(remote.raw); }

        File old = new File(dir.getPath() + ".old");
        delete(old);
        if (dir.exists() && !dir.renameTo(old)) throw new IOException("rename old");
        if (!tmp.renameTo(dir)) { old.renameTo(dir); throw new IOException("rename new"); }
        delete(old);
        return true;
    }

    static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
    }

    static String sha256(File f) throws Exception {
        MessageDigest d = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(f)) {
            byte[] b = new byte[16384];
            for (int n; (n = in.read(b)) > 0; ) d.update(b, 0, n);
        }
        StringBuilder s = new StringBuilder();
        for (byte x : d.digest()) s.append(String.format("%02x", x));
        return s.toString();
    }

    static void delete(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) delete(k);
        f.delete();
    }
}
