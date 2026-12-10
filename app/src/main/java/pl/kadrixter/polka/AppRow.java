package pl.kadrixter.polka;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Wiersz listy: ikona, nazwa, stan wersji, przycisk akcji i cienki pasek postępu. */
public final class AppRow extends LinearLayout {
    private final ImageView icon;
    private final TextView letter, name, status, button;
    private final ProgressBar bar;

    public AppRow(Context c) {
        super(c);
        setOrientation(VERTICAL);
        int r = Ui.dp(c, 18);
        setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(Ui.CARD_PRESSED), Ui.round(Ui.CARD, r), Ui.round(Ui.CARD, r)));
        setClipToOutline(true);

        LinearLayout row = new LinearLayout(c);
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int p = Ui.dp(c, 14);
        row.setPadding(p, p, p, p);

        FrameLayout iconBox = new FrameLayout(c);
        int s = Ui.dp(c, 46);
        icon = new ImageView(c);
        icon.setBackground(Ui.round(0, Ui.dp(c, 12)));
        icon.setClipToOutline(true);
        letter = Ui.text(c, 18, Ui.TEXT, true);
        letter.setGravity(Gravity.CENTER);
        iconBox.addView(icon, new FrameLayout.LayoutParams(s, s));
        iconBox.addView(letter, new FrameLayout.LayoutParams(s, s));
        row.addView(iconBox, new LayoutParams(s, s));

        LinearLayout mid = new LinearLayout(c);
        mid.setOrientation(VERTICAL);
        mid.setPadding(Ui.dp(c, 14), 0, Ui.dp(c, 10), 0);
        name = Ui.text(c, 16, Ui.TEXT, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        status = Ui.text(c, 13, Ui.MUTED, false);
        status.setSingleLine(true);
        status.setEllipsize(TextUtils.TruncateAt.END);
        status.setPadding(0, Ui.dp(c, 6), 0, 0);
        mid.addView(name);
        mid.addView(status);
        row.addView(mid, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

        button = Ui.text(c, 14, Ui.TEXT, true);
        button.setGravity(Gravity.CENTER);
        button.setMinWidth(Ui.dp(c, 92));
        button.setPadding(Ui.dp(c, 16), 0, Ui.dp(c, 16), 0);
        row.addView(button, new LayoutParams(LayoutParams.WRAP_CONTENT, Ui.dp(c, 36)));

        addView(row);

        bar = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.TEXT));
        bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Ui.LINE));
        bar.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Ui.TEXT));
        bar.setMax(100);
        bar.setVisibility(GONE);
        addView(bar, new LayoutParams(LayoutParams.MATCH_PARENT, Ui.dp(c, 3)));
    }

    public void setOnAction(View.OnClickListener l) { button.setOnClickListener(l); }

    public void bind(AppInfo a, boolean self) {
        Context c = getContext();
        name.setText(a.name);
        bindIcon(c, a);

        String st;
        int stColor = Ui.MUTED;
        String btn = null;
        boolean primary = false;
        boolean inst = a.installed != null;

        if (a.busy) {
            st = a.phase + (a.progress >= 0 && "Pobieranie".equals(a.phase) ? "  " + a.progress + "%" : "...");
            stColor = Ui.TEXT;
        } else if (!inst) {
            if (a.priv) st = "Nie zainstalowana · repo prywatne";
            else if (a.latest != null) { st = "Nie zainstalowana · " + a.latest; btn = "Zainstaluj"; primary = true; }
            else st = a.offline ? "Nie zainstalowana · brak połączenia" : "Nie zainstalowana";
        } else if (a.hasUpdate()) {
            st = a.installed + "  ->  " + a.latest;
            stColor = Ui.ACCENT;
            btn = "Aktualizuj";
            primary = true;
        } else {
            String tail = a.latest != null ? " · aktualna"
                    : a.priv ? " · repo prywatne" : a.offline ? " · nie sprawdzono" : "";
            st = a.installed + tail;
            if (!self) btn = "Otwórz";
        }
        status.setText(st);
        status.setTextColor(stColor);

        if (btn == null) {
            button.setVisibility(GONE);
        } else {
            button.setVisibility(VISIBLE);
            button.setText(btn);
            button.setTextColor(primary ? Ui.BG : Ui.TEXT);
            button.setBackground(Ui.round(primary ? Ui.TEXT : Ui.PILL_DARK, Ui.dp(c, 18)));
        }

        bar.setVisibility(a.busy ? VISIBLE : GONE);
        if (a.busy) {
            boolean known = a.progress >= 0 && "Pobieranie".equals(a.phase);
            bar.setIndeterminate(!known);
            if (known) bar.setProgress(a.progress);
        }
    }

    private void bindIcon(Context c, AppInfo a) {
        Drawable d = null;
        if (a.installed != null) {
            try { d = c.getPackageManager().getApplicationIcon(a.pkg); }
            catch (PackageManager.NameNotFoundException ignored) {}
        }
        if (d != null) {
            icon.setImageDrawable(d);
            icon.setBackground(Ui.round(0, Ui.dp(c, 12)));
            letter.setVisibility(GONE);
        } else {
            icon.setImageDrawable(null);
            icon.setBackground(Ui.round(Ui.tileColor(a.name), Ui.dp(c, 12)));
            letter.setText(a.name.substring(0, 1).toUpperCase());
            letter.setVisibility(VISIBLE);
        }
    }
}
