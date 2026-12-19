package com.kcs.screed;

/**
 * Tonal colours in the way Android's dynamic colour works: one seed gives a hue and a strength,
 * and every surface is that hue at a fixed lightness (L*), so contrast holds whatever the seed.
 * Hue and chroma are OKLCH.
 */
final class Tones {
    static double[] lch(int rgb) {
        double r = lin((rgb >> 16 & 255) / 255d), g = lin((rgb >> 8 & 255) / 255d), b = lin((rgb & 255) / 255d);
        double l = Math.cbrt(.4122214708 * r + .5363325363 * g + .0514459929 * b), m = Math.cbrt(.2119034982 * r + .6806995451 * g + .1073969566 * b), s = Math.cbrt(.0883024619 * r + .2817188376 * g + .6299787005 * b);
        double L = .2104542553 * l + .793617785 * m - .0040720468 * s, A = 1.9779984951 * l - 2.428592205 * m + .4505937099 * s, B = .0259040371 * l + .7827717662 * m - .808675766 * s;
        return new double[] {L, Math.hypot(A, B), (Math.toDegrees(Math.atan2(B, A)) + 360) % 360};
    }
    private static double lin(double v) { return v <= .04045 ? v / 12.92 : Math.pow((v + .055) / 1.055, 2.4); }
    private static double gam(double v) { return v <= .0031308 ? v * 12.92 : 1.055 * Math.pow(v, 1 / 2.4) - .055; }
    private static double[] rgb(double L, double C, double h) {
        double a = C * Math.cos(Math.toRadians(h)), b = C * Math.sin(Math.toRadians(h));
        double l = L + .3963377774 * a + .2158037573 * b, m = L - .1055613458 * a - .0638541728 * b, s = L - .0894841775 * a - 1.291485548 * b;
        l *= l * l; m *= m * m; s *= s * s;
        return new double[] {4.0767416621 * l - 3.3077115913 * m + .2309699292 * s, -1.2684380046 * l + 2.6097574011 * m - .3413193965 * s, -.0041960863 * l - .7034186147 * m + 1.707614701 * s};
    }
    private static boolean fits(double[] c) { for (double v : c) if (v < -.0005 || v > 1.0005) return false; return true; }
    private static double[] clip(double L, double C, double h) {
        double[] c = rgb(L, C, h);
        if (fits(c)) return c;
        double lo = 0, hi = C;
        for (int i = 0; i < 12; i++) { double m = (lo + hi) / 2; if (fits(rgb(L, m, h))) lo = m; else hi = m; }
        return rgb(L, lo, h);
    }
    /** Colour of the given hue and chroma whose L* is exactly t (0 black, 100 white). */
    static int of(double h, double C, double t) {
        if (t <= 0) return 0xFF000000;
        if (t >= 100) return 0xFFFFFFFF;
        double want = t > 8 ? Math.pow((t + 16) / 116, 3) : t / 903.3, lo = 0, hi = 1;
        double[] c = null;
        for (int i = 0; i < 18; i++) {
            double m = (lo + hi) / 2;
            c = clip(m, C, h);
            if (.2126 * c[0] + .7152 * c[1] + .0722 * c[2] < want) lo = m; else hi = m;
        }
        int o = 0xFF;
        for (double v : c) o = o << 8 | (int) Math.round(255 * Math.max(0, Math.min(1, gam(Math.max(0, v)))));
        return o;
    }
    private Tones() {}
}
