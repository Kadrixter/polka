package pl.kadrixter.polka;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Lista apek. Źródło: apps.json z repo Kadrixter/polka (nowe apki dochodzą bez aktualizacji Półki),
 * kopia w pamięci telefonu, a na start wersja wbudowana w APK.
 */
public final class Catalog {
    static final String REMOTE = "https://raw.githubusercontent.com/Kadrixter/polka/main/apps.json";
    private static final String PREFS = "catalog", KEY = "json";

    private Catalog() {}

    public static List<AppInfo> load(Context c) {
        String cached = prefs(c).getString(KEY, null);
        if (cached != null) {
            try { return parse(cached); } catch (Exception ignored) {}
        }
        try (InputStream in = c.getAssets().open("apps.json")) {
            return parse(Net.read(in));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** Pobiera katalog z GitHuba; zwraca true, jeśli się zmienił. Wywoływać poza wątkiem UI. */
    public static boolean fetch(Context c) throws Exception {
        String json = Net.get(REMOTE + "?t=" + System.currentTimeMillis());
        parse(json); // walidacja
        String old = prefs(c).getString(KEY, null);
        if (json.equals(old)) return false;
        prefs(c).edit().putString(KEY, json).apply();
        return true;
    }

    static List<AppInfo> parse(String json) throws Exception {
        JSONArray arr = new JSONArray(json);
        List<AppInfo> out = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            AppInfo a = new AppInfo();
            a.name = o.getString("name");
            a.repo = o.getString("repo");
            a.pkg = o.getString("pkg");
            a.asset = o.optString("asset", null);
            a.desc = o.optString("desc", "");
            a.priv = o.optBoolean("private", false);
            out.add(a);
        }
        return out;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
