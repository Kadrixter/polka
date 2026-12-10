package pl.kadrixter.polka;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.widget.TextView;

/** Kolory i małe pomocniki do budowania widoków w kodzie. */
public final class Ui {
    public static final int BG = 0xFF0E0F11;
    public static final int CARD = 0xFF16171A;
    public static final int CARD_PRESSED = 0xFF1D1E22;
    public static final int LINE = 0xFF24262B;
    public static final int TEXT = 0xFFE8E8EA;
    public static final int MUTED = 0xFF8A8C93;
    public static final int FAINT = 0xFF55575E;
    public static final int ACCENT = 0xFF8AB4F8;
    public static final int PILL_DARK = 0xFF26282D;

    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }

    public static TextView text(Context c, float sp, int color, boolean medium) {
        TextView t = new TextView(c);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(medium ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    /** Kolor kafelka z literą (dla niezainstalowanych apek), stonowany. */
    public static int tileColor(String name) {
        int[] p = {0xFF2B3240, 0xFF33302A, 0xFF2A3430, 0xFF362B33, 0xFF2E2E3A, 0xFF34302A};
        return p[Math.abs(name.hashCode()) % p.length];
    }

    public static String apki(int n) {
        if (n == 1) return "1 apka";
        int d = n % 10, t = n % 100;
        if (d >= 2 && d <= 4 && (t < 12 || t > 14)) return n + " apki";
        return n + " apek";
    }
}
