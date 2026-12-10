package pl.kadrixter.polka;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Sieć. Najnowsze wydanie bierzemy z przekierowania github.com/.../releases/latest
 * (bez API, więc bez limitu 60 zapytań na godzinę).
 */
public final class Net {
    static final String UA = "Polka-Android";

    private Net() {}

    public interface Progress { void on(int pct); }

    /** Tag najnowszego wydania, np. "v1.8". */
    public static String latestTag(String repo) throws IOException {
        HttpURLConnection c = open("https://github.com/" + repo + "/releases/latest");
        c.setInstanceFollowRedirects(false);
        c.setRequestMethod("HEAD");
        try {
            int code = c.getResponseCode();
            String loc = c.getHeaderField("Location");
            if (code / 100 != 3 || loc == null) throw new IOException("HTTP " + code);
            int i = loc.lastIndexOf("/tag/");
            if (i < 0) throw new IOException("brak wydań");
            return URLDecoder.decode(loc.substring(i + 5), "UTF-8");
        } finally {
            c.disconnect();
        }
    }

    public static String get(String url) throws IOException {
        HttpURLConnection c = open(url);
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream()) { return read(in); }
        } finally {
            c.disconnect();
        }
    }

    public static void download(String url, File dest, Progress cb) throws IOException {
        HttpURLConnection c = open(url);
        c.setReadTimeout(30000);
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            long total = c.getContentLengthLong();
            try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[64 * 1024];
                long done = 0;
                int n, last = -2;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    done += n;
                    int pct = total > 0 ? (int) (done * 100 / total) : -1;
                    if (pct != last) { last = pct; cb.on(pct); }
                }
            }
        } finally {
            c.disconnect();
        }
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        c.setRequestProperty("User-Agent", UA);
        return c;
    }

    static String read(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        return b.toString(StandardCharsets.UTF_8.name());
    }
}
