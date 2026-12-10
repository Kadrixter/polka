package pl.kadrixter.polka;

/** Jedna apka z katalogu + jej bieżący stan (zainstalowana wersja, najnowsze wydanie, pobieranie). */
public final class AppInfo {
    public String name, repo, pkg, asset, desc;
    public boolean priv;

    public String installed;   // versionName na telefonie albo null
    public String tag;         // tag najnowszego wydania (np. v1.8)
    public String latest;      // tag bez "v"
    public boolean offline;    // nie udało się sprawdzić
    public boolean busy;
    public int progress = -1;  // 0..100, -1 = nieznany
    public String phase;       // "Pobieranie", "Instalacja"

    public boolean hasUpdate() {
        return installed != null && latest != null && Versions.newer(latest, installed);
    }

    public boolean canInstall() {
        return latest != null && asset != null;
    }

    public String assetName() {
        return asset.replace("{v}", latest == null ? "" : latest);
    }

    public String downloadUrl() {
        return "https://github.com/" + repo + "/releases/download/" + tag + "/" + assetName();
    }
}
