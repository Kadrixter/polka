package pl.kadrixter.polka;

/** Porównywanie wersji typu 1.6.1 / v2.0 / 0.55. */
public final class Versions {
    private Versions() {}

    public static boolean newer(String a, String b) {
        int[] x = parse(a), y = parse(b);
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int xi = i < x.length ? x[i] : 0, yi = i < y.length ? y[i] : 0;
            if (xi != yi) return xi > yi;
        }
        return false;
    }

    private static int[] parse(String v) {
        String[] parts = v.replaceAll("[^0-9.]", "").split("\\.");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try { out[i] = Integer.parseInt(parts[i]); } catch (Exception e) { out[i] = 0; }
        }
        return out;
    }

    public static String strip(String tag) {
        return tag == null ? null : tag.replaceFirst("^[vV]", "");
    }
}
