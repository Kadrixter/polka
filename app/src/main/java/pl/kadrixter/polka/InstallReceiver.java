package pl.kadrixter.polka;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.widget.Toast;

/** Wynik instalacji; jeśli system chce potwierdzenia, pokazujemy jego okno. */
public class InstallReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String pkg = intent.getStringExtra(Installer.EXTRA_PKG);
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = Build.VERSION.SDK_INT >= 33
                    ? intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class)
                    : intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    context.startActivity(confirm);
                    return; // końcowy wynik przyjdzie osobno
                } catch (Exception e) {
                    Toast.makeText(context, "Otwórz Półkę i spróbuj jeszcze raz", Toast.LENGTH_LONG).show();
                }
            }
            MainActivity.installDone(pkg, false, null);
            return;
        }
        boolean ok = status == PackageInstaller.STATUS_SUCCESS;
        String msg = null;
        if (!ok && status != PackageInstaller.STATUS_FAILURE_ABORTED) {
            msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            if (status == PackageInstaller.STATUS_FAILURE_CONFLICT)
                msg = "inny podpis niż zainstalowana wersja - odinstaluj ją najpierw";
            Toast.makeText(context, "Nie udało się zainstalować" + (msg != null ? ": " + msg : ""),
                    Toast.LENGTH_LONG).show();
        }
        MainActivity.installDone(pkg, ok, msg);
    }
}
