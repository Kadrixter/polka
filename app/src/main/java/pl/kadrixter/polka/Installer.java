package pl.kadrixter.polka;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Przekazuje APK do systemowego instalatora. Wynik trafia do InstallReceiver. */
public final class Installer {
    static final String EXTRA_PKG = "pkg";

    private Installer() {}

    public static void install(Context c, File apk, String pkg) throws Exception {
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(pkg);
        if (Build.VERSION.SDK_INT >= 31) {
            // bez pytania działa tylko dla apek, które Półka sama zainstalowała; reszta pokaże okno systemu
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        }
        int id = pi.createSession(params);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (OutputStream out = s.openWrite("base.apk", 0, apk.length());
                 InputStream in = new FileInputStream(apk)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                s.fsync(out);
            }
            Intent done = new Intent(c, InstallReceiver.class).putExtra(EXTRA_PKG, pkg);
            PendingIntent sender = PendingIntent.getBroadcast(c, pkg.hashCode(), done,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            s.commit(sender.getIntentSender());
        }
    }
}
