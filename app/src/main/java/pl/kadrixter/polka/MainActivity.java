package pl.kadrixter.polka;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Ekran główny: lista apek z GitHuba, stan wersji, otwieranie, instalacja i aktualizacje. */
public class MainActivity extends Activity {
    private static final long RECHECK_MS = 5 * 60 * 1000;
    private static MainActivity live;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newFixedThreadPool(4);
    private final Map<String, AppRow> rows = new LinkedHashMap<>();
    private List<AppInfo> apps = new ArrayList<>();
    private LinearLayout list;
    private TextView summary, refresh, updateAll;
    private int pending;
    private long lastCheck;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        live = this;
        buildUi();
        apps = Catalog.load(this);
        buildRows();
        checkAll();
        io.execute(() -> {
            try {
                if (Catalog.fetch(this)) ui.post(() -> { apps = Catalog.load(this); buildRows(); checkAll(); });
            } catch (Exception ignored) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshInstalled();
        if (System.currentTimeMillis() - lastCheck > RECHECK_MS && pending == 0) checkAll();
    }

    @Override
    protected void onDestroy() {
        if (live == this) live = null;
        io.shutdown();
        super.onDestroy();
    }

    /** Z InstallReceiver: koniec instalacji (udanej albo nie). */
    static void installDone(String pkg, boolean ok, String msg) {
        MainActivity m = live;
        if (m == null) return;
        m.ui.post(() -> {
            AppInfo a = m.find(pkg);
            if (a != null) a.busy = false;
            m.refreshInstalled();
        });
    }

    // ---------- widoki ----------

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int side = Ui.dp(this, 20);
        scroll.addView(root);
        scroll.setOnApplyWindowInsetsListener((v, ins) -> {
            Insets s = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            root.setPadding(side + s.left, Ui.dp(this, 28) + s.top, side + s.right, Ui.dp(this, 24) + s.bottom);
            return WindowInsets.CONSUMED;
        });

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.BOTTOM);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView title = Ui.text(this, 32, Ui.TEXT, true);
        title.setText("Półka");
        summary = Ui.text(this, 14, Ui.MUTED, false);
        summary.setPadding(0, Ui.dp(this, 8), 0, 0);
        titles.addView(title);
        titles.addView(summary);
        head.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        refresh = Ui.text(this, 14, Ui.MUTED, true);
        refresh.setText("Odśwież");
        refresh.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), 0, Ui.dp(this, 2));
        refresh.setOnClickListener(v -> { if (pending == 0) checkAll(); });
        head.addView(refresh);
        root.addView(head);

        updateAll = Ui.text(this, 14, Ui.BG, true);
        updateAll.setGravity(Gravity.CENTER);
        updateAll.setBackground(Ui.round(Ui.TEXT, Ui.dp(this, 22)));
        updateAll.setOnClickListener(v -> updateAll());
        updateAll.setVisibility(View.GONE);
        LinearLayout.LayoutParams ua = new LinearLayout.LayoutParams(-1, Ui.dp(this, 44));
        ua.topMargin = Ui.dp(this, 22);
        root.addView(updateAll, ua);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 14);
        root.addView(list, lp);

        TextView foot = Ui.text(this, 12, Ui.FAINT, false);
        foot.setText("Półka " + versionOf(getPackageName()) + "  ·  przytrzymaj apkę, żeby zobaczyć więcej");
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.topMargin = Ui.dp(this, 22);
        root.addView(foot, fp);

        setContentView(scroll);
    }

    private void buildRows() {
        list.removeAllViews();
        rows.clear();
        for (AppInfo a : apps) {
            AppRow r = new AppRow(this);
            r.setOnClickListener(v -> open(a));
            r.setOnLongClickListener(v -> { more(a); return true; });
            r.setOnAction(v -> action(a));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.topMargin = Ui.dp(this, 10);
            list.addView(r, p);
            rows.put(a.pkg, r);
        }
        refreshInstalled();
    }

    private void bind(AppInfo a) {
        AppRow r = rows.get(a.pkg);
        if (r != null) r.bind(a, a.pkg.equals(getPackageName()));
    }

    private void bindAll() {
        for (AppInfo a : apps) bind(a);
        int upd = 0, inst = 0, offline = 0;
        for (AppInfo a : apps) {
            if (a.installed != null) inst++;
            if (a.hasUpdate() && !a.busy) upd++;
            if (a.offline) offline++;
        }
        String s = Ui.apki(apps.size()) + " · " + inst + " zainstalowanych";
        if (pending > 0) s += " · sprawdzam...";
        else if (offline == apps.size() - countPriv()) s += " · brak połączenia";
        else if (upd > 0) s += " · " + upd + " do aktualizacji";
        else s += " · wszystko aktualne :]";
        summary.setText(s);
        refresh.setAlpha(pending > 0 ? 0.4f : 1f);
        updateAll.setVisibility(upd >= 2 ? View.VISIBLE : View.GONE);
        updateAll.setText("Aktualizuj wszystkie (" + upd + ")");
    }

    private int countPriv() {
        int n = 0;
        for (AppInfo a : apps) if (a.priv) n++;
        return n;
    }

    // ---------- stan ----------

    private void refreshInstalled() {
        for (AppInfo a : apps) a.installed = versionOf(a.pkg);
        bindAll();
    }

    private String versionOf(String pkg) {
        try {
            String v = getPackageManager().getPackageInfo(pkg, 0).versionName;
            return v == null ? "?" : v;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    private void checkAll() {
        lastCheck = System.currentTimeMillis();
        for (AppInfo a : apps) {
            if (a.priv) continue;
            pending++;
            io.execute(() -> {
                String tag = null;
                try { tag = Net.latestTag(a.repo); } catch (Exception ignored) {}
                String t = tag;
                ui.post(() -> {
                    pending--;
                    a.offline = t == null;
                    if (t != null) { a.tag = t; a.latest = Versions.strip(t); }
                    bindAll();
                });
            });
        }
        bindAll();
    }

    private AppInfo find(String pkg) {
        for (AppInfo a : apps) if (a.pkg.equals(pkg)) return a;
        return null;
    }

    // ---------- akcje ----------

    private void action(AppInfo a) {
        if (a.busy) return;
        if (a.installed == null || a.hasUpdate()) install(a);
        else open(a);
    }

    private void open(AppInfo a) {
        if (a.pkg.equals(getPackageName())) { if (a.hasUpdate()) install(a); return; }
        if (a.installed == null) { install(a); return; }
        Intent i = getPackageManager().getLaunchIntentForPackage(a.pkg);
        if (i == null) { toast(a.name + " nie ma ekranu startowego"); return; }
        startActivity(i);
    }

    private void updateAll() {
        for (AppInfo a : apps) if (a.hasUpdate() && !a.busy) install(a);
    }

    private void install(AppInfo a) {
        if (a.busy || !a.canInstall()) return;
        if (!getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(this)
                    .setTitle("Potrzebna zgoda")
                    .setMessage("Żeby instalować i aktualizować apki, pozwól Półce instalować nieznane aplikacje. Potem wróć tutaj.")
                    .setPositiveButton("Ustawienia", (d, w) -> startActivity(new Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))))
                    .setNegativeButton("Anuluj", null)
                    .show();
            return;
        }
        a.busy = true;
        a.phase = "Pobieranie";
        a.progress = -1;
        bindAll();
        io.execute(() -> {
            try {
                File apk = new File(getCacheDir(), a.pkg + ".apk");
                Net.download(a.downloadUrl(), apk, pct -> ui.post(() -> { a.progress = pct; bind(a); }));
                ui.post(() -> { a.phase = "Instalacja"; bind(a); });
                Installer.install(this, apk, a.pkg);
            } catch (Exception e) {
                ui.post(() -> {
                    a.busy = false;
                    bindAll();
                    toast(a.name + ": nie udało się pobrać (" + e.getMessage() + ")");
                });
            }
        });
    }

    private void more(AppInfo a) {
        List<String> items = new ArrayList<>();
        List<Runnable> acts = new ArrayList<>();
        items.add("Strona na GitHubie");
        acts.add(() -> startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://github.com/" + a.repo + "/releases"))));
        if (a.installed != null && a.canInstall() && !a.hasUpdate()) {
            items.add("Zainstaluj ponownie");
            acts.add(() -> install(a));
        }
        if (a.installed != null && !a.pkg.equals(getPackageName())) {
            items.add("Informacje o aplikacji");
            acts.add(() -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + a.pkg))));
            items.add("Odinstaluj");
            acts.add(() -> startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.pkg))));
        }
        String sub = a.desc == null || a.desc.isEmpty() ? a.repo : a.desc + "\n" + a.repo;
        TextView head = Ui.text(this, 14, Ui.MUTED, false);
        head.setText(sub);
        head.setPadding(Ui.dp(this, 24), Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 6));
        TextView t = Ui.text(this, 20, Ui.TEXT, true);
        t.setText(a.name);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(t);
        box.addView(head);
        t.setPadding(Ui.dp(this, 24), Ui.dp(this, 22), Ui.dp(this, 24), 0);
        head.setPadding(Ui.dp(this, 24), Ui.dp(this, 8), Ui.dp(this, 24), Ui.dp(this, 6));
        new AlertDialog.Builder(this)
                .setCustomTitle(box)
                .setItems(items.toArray(new String[0]), (d, w) -> acts.get(w).run())
                .show();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}
