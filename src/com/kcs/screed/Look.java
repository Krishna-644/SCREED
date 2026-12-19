package com.kcs.screed;

/** The colours of the current theme, worked out from one seed. */
final class Look {
    final boolean dark, mono;
    final int surface, card, cardHigh, on, onSoft, line, primary, onPrimary, tint, onTint, soft, onSoftTint;

    /** seed 0 means ink: no colour at all. */
    Look(int seed, boolean dark, boolean black) {
        this.dark = dark;
        double[] k = seed == 0 ? new double[] {0, 0, 0} : Tones.lch(seed);
        mono = seed == 0;
        double h = k[2], c = k[1];
        // greyish seeds stay greyish, real colours are lifted to a useful strength
        double main = c < .02 ? c : Math.max(.085, Math.min(.2, c)), quiet = main * .36, hint = Math.min(.018, main * .13);
        surface = black ? 0xFF000000 : Tones.of(h, hint, dark ? 6 : mono ? 100 : 98);
        card = Tones.of(h, hint * 1.2, dark ? black ? 8 : 12 : 94);
        cardHigh = Tones.of(h, hint * 1.3, dark ? black ? 14 : 18 : 90);
        on = Tones.of(h, hint * .7, dark ? 92 : 8);
        onSoft = Tones.of(h, hint, dark ? 76 : 34);
        line = Tones.of(h, hint, dark ? 32 : 80);
        primary = Tones.of(h, main, dark ? mono ? 92 : 80 : mono ? 8 : 40);
        onPrimary = Tones.of(h, main, dark ? mono ? 10 : 18 : 100);
        tint = Tones.of(h, mono ? 0 : main * .8, dark ? 28 : 88);
        onTint = Tones.of(h, mono ? 0 : main * .6, dark ? 90 : 14);
        soft = Tones.of(h, quiet, dark ? 26 : 90);
        onSoftTint = Tones.of(h, quiet, dark ? 90 : 14);
    }
    static int alpha(int c, double a) { return c & 0xFFFFFF | (int) Math.round(255 * a) << 24; }
}
