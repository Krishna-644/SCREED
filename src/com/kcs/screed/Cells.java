package com.kcs.screed;

/** Battery drawings on a 72 by 36 sheet. v is the charge from 0 to 1. */
final class Cells {
    static final String[][] ALL = {{"clean", "Clean"}, {"face", "Face"}, {"moon", "Moon"}, {"candle", "Candle"}, {"glass", "Glass"}, {"sprout", "Sprout"}};

    /** How much of the sheet's width a drawing uses. */
    static int width(String id, boolean plug) {
        switch (id) {
            case "face": return plug ? 72 : 60;
            case "clean": return 50;
            case "moon": return 72;
            case "candle": return plug ? 68 : 48;
            case "sprout": return plug ? 70 : 46;
            default: return 46;
        }
    }
    static void draw(String id, Pen p, double t, double v, boolean plug) {
        v = Math.max(.02, Math.min(1, v));
        p.home();
        switch (id) {
            case "clean": clean(p, t, v, plug); break;
            case "moon": moon(p, t, v, plug); break;
            case "candle": candle(p, t, v, plug); break;
            case "glass": glass(p, t, v, plug); break;
            case "sprout": sprout(p, t, v, plug); break;
            default: face(p, t, v, plug);
        }
        p.home();
    }
    private static double sin(double a) { return Math.sin(a); }
    private static double mod(double a, double b) { return ((a % b) + b) % b; }

    private static void clean(Pen p, double t, double v, boolean plug) {
        p.rbox(3, 8, 41, 28, 6.5); p.ink(1, 2, false);
        double w = Math.max(3, 31 * v);
        p.rbox(6.5, 11.5, 6.5 + w, 24.5, Math.min(3.6, w / 2)); p.fill(plug ? .55 + .3 * sin(t * 2.4) : .9, true);
        p.m(45.5, 15.5).l(45.5, 20.5); p.ink(1, 2.6, false);
        if (plug) { p.m(23.4, 9.5).l(17.6, 19).l(21.8, 19).l(20.6, 26.5).l(26.4, 17).l(22.2, 17).z().fill(1, false); }
    }

    private static void face(Pen p, double t, double v, boolean plug) {
        double x = plug ? 15 : 3, w = 46;
        if (plug) {
            double n = 1.2 * sin(t * 3);
            p.at(n, 0, 0, 1);
            p.m(4, 10).l(4, 14); p.m(9, 10).l(9, 14); p.ink();
            p.m(1.5, 15).l(11.5, 15).c(11.5, 20.5, 9.5, 22.5, 6.5, 22.5).c(3.5, 22.5, 1.5, 20.5, 1.5, 15).z().fill(1, false);
            p.m(6.5, 22).l(6.5, 28); p.ink();
            p.home();
        }
        p.rbox(x, 5, x + w, 31, 8); p.ink(1, 2.2, false);
        double full = w - 8, fw = Math.max(3.4, full * v);
        if (plug) fw = Math.max(fw, 3.4 + (full - 3.4) * mod(t * .35, 1) * .999);
        p.rbox(x + 4, 9, x + 4 + fw, 27, Math.min(4.5, fw / 2)); p.fill(plug && fw > full * v ? .28 : .42, true);
        p.m(x + w + 3, 14).c(x + w + 6, 14.5, x + w + 6, 21.5, x + w + 3, 22).z().fill(1, false);
        double look = 1.6 * sin(t * .7) * (sin(t * .31) > 0 ? 1 : 0), blink = mod(t, 3.7) < .16 ? .12 : 1, cx = x + w / 2 + look;
        p.o(cx - 10, 17, 2.3, 2.3 * blink); p.fill(1, false);
        p.o(cx + 10, 17, 2.3, 2.3 * blink); p.fill(1, false);
        if (plug || v > .5) p.m(cx - 3.2, 18).c(cx - 2.6, 22, cx + 2.6, 22, cx + 3.2, 18);
        else if (v > .2) p.m(cx - 3.6, 19.4).l(cx + 3.6, 19.4);
        else p.m(cx - 3.2, 21.4).c(cx - 2.6, 17.4, cx + 2.6, 17.4, cx + 3.2, 21.4);
        p.ink(1, 2, false);
        if (!plug && v <= .2) { double q = mod(t * .6, 1); p.o(cx + 15.5, 12 + 5 * q, 1.1, 1.6); p.ink(1 - q, 1.2, true); }
    }

    /** Full moon at 100, a thin crescent near empty. */
    private static void moon(Pen p, double t, double v, boolean plug) {
        double x = 18, y = 18, r = 13, k = r * (2 * v - 1);
        p.o(x, y, r, r); p.ink(.45, 1.5, false);
        p.arc(x, y, r, r, 90, 180).c(x + k * .5523, y - r, x + k, y - r * .5523, x + k, y).c(x + k, y + r * .5523, x + k * .5523, y + r, x, y + r).z().fill(.9, true);
        double[][] s = {{42, 10}, {55, 20}, {44, 28}, {64, 9}};
        for (int i = 0; i < 4; i++) {
            double q = plug ? mod(t * .9 - i * .25, 1) : .5 + .5 * sin(t * 1.4 + i * 1.8), z = 1.4 + 1.8 * (plug ? sin(q * Math.PI) : q);
            p.m(s[i][0] - z, s[i][1]).l(s[i][0] + z, s[i][1]); p.m(s[i][0], s[i][1] - z).l(s[i][0], s[i][1] + z); p.ink(.3 + .7 * (plug ? sin(q * Math.PI) : q), 1.5, plug);
        }
    }

    /** Burns down as the charge goes. */
    private static void candle(Pen p, double t, double v, boolean plug) {
        double top = 30 - 3 - 13 * v, f = (plug ? 1.15 : .75 + .3 * v) * (1 + .07 * sin(t * 9) + .05 * sin(t * 14.3)), lean = .9 * sin(t * 2.3) + .5 * sin(t * 5.1), x = 24;
        p.m(8, 30).l(40, 30); p.ink(1, 2.2, false);
        p.m(12, 30).c(13, 34, 35, 34, 36, 30); p.ink();
        p.m(x - 6, 30).l(x - 6, top + 2).c(x - 6, top + .6, x - 5.2, top, x - 4, top).l(x + 4, top).c(x + 5.2, top, x + 6, top + .6, x + 6, top + 2).l(x + 6, 30); p.ink();
        if (v > .25) { p.m(x + 2, top).c(x + 2, top + 5.5, x - 1.4, top + 5.5, x - 1.4, top); p.ink(.7, 1.5, false); }
        p.m(x, top).l(x, top - 2); p.ink(1, 1.5, false);
        double b = top - 2, h = 10 * f;
        p.m(x, b).c(x - 5 * f, b - 1, x - 3.4 * f + lean, b - h * .55, x + lean, b - h).c(x + 3.4 * f + lean * .4, b - h * .55, x + 5 * f, b - 1, x, b).z().fill(.9, true);
        for (int i = 0; i < (plug ? 4 : 2); i++) { double q = mod(t * .5 + i * .27, 1); p.o(48 + 4 * sin(t + i * 2) + i * 5, 27 - 20 * q, 1.1, 1.1); p.fill((1 - q) * (plug ? .9 : .3) * Math.min(1, q * 6), true); }
    }

    private static void glass(Pen p, double t, double v, boolean plug) {
        double y = 29 - 22 * v, b = 30, x1 = 8, x2 = 38, s = 3 * (30 - y) / 26, w = plug ? 1.5 : .9;
        double l = x1 + 3 - s + 1.8, r = x2 - 3 + s - 1.8;
        p.m(l, y + w * sin(t * 2.2));
        for (int i = 1; i <= 10; i++) p.l(l + (r - l) * i / 10, y + w * sin(t * 2.2 + i * .62));
        p.l(x2 - 4.2, b - 1).c(x2 - 4.5, b + 1.4, x2 - 5, b + 1.4, x2 - 6, b + 1.4).l(x1 + 6, b + 1.4).c(x1 + 5, b + 1.4, x1 + 4.5, b + 1.4, x1 + 4.2, b - 1).z().fill(.45, true);
        p.m(l, y + w * sin(t * 2.2));
        for (int i = 1; i <= 10; i++) p.l(l + (r - l) * i / 10, y + w * sin(t * 2.2 + i * .62));
        p.ink(1, 1.6, true);
        p.m(x1, 4).l(x1 + 2.8, 30).c(x1 + 3, 32.4, x1 + 4, 33.4, x1 + 6.4, 33.4).l(x2 - 6.4, 33.4).c(x2 - 4, 33.4, x2 - 3, 32.4, x2 - 2.8, 30).l(x2, 4); p.ink(1, 2.2, false);
        if (plug) for (int i = 0; i < 2; i++) { double q = mod(t * .9 + i * .5, 1), yy = -3 + (y + 3) * q * q; p.m(23, yy - 2.6).c(24.8, yy - .6, 25, yy + 1.4, 23, yy + 1.4).c(21, yy + 1.4, 21.2, yy - .6, 23, yy - 2.6).z().fill(yy < y - 1 ? 1 : 0, true); }
        else for (int i = 0; i < 3; i++) { double q = mod(t * .25 + i * .33, 1), yy = b - 2 - (b - 2 - y) * q; if (b - y > 7) { p.o(17 + i * 6 + sin(t * 2 + i), yy, .9, .9); p.ink(.8 * sin(q * Math.PI), 1.1, true); } }
    }

    /** Five leaves. They drop one by one, and the stem droops. */
    private static void sprout(Pen p, double t, double v, boolean plug) {
        double sway = .9 * sin(t * 1.1), d = Math.pow(1 - v, 1.6) * 13, x = 22;
        double cx = x + sway * .4, cy = 14, ex = x + sway + d, ey = 8.5 + d * .65;
        p.m(x - 7, 25).l(x + 7, 25).l(x + 5.2, 33.5).l(x - 5.2, 33.5).z(); p.ink();
        p.m(x - 8.5, 25).l(x + 8.5, 25); p.ink(1, 2.4, false);
        p.m(x, 25).q(cx, cy - 4, ex, ey); p.ink(1, 1.8, false);
        int n = (int) Math.ceil(v * 5 - .02);
        for (int i = 0; i < n; i++) {
            double u = i == 4 ? 1 : .28 + i * .19, a = (1 - u) * (1 - u), b = 2 * u * (1 - u), c = u * u;
            double px = a * x + b * cx + c * ex, py = a * 25 + b * (cy - 4) + c * ey;
            double side = i % 2 == 0 ? 1 : -1, an = i == 4 ? -90 + d * 8 + sway * 3 : side > 0 ? -28 + d * 3 + 3 * sin(t * 1.3 + i) : 208 - d * 3 - 3 * sin(t * 1.3 + i), z = i == 4 ? .8 : 1 - i * .07;
            p.at(px, py, an, z);
            p.m(0, 0).c(3, -4.4, 8, -4, 11, 0).c(8, 4, 3, 4.4, 0, 0).z().fill(i % 2 == 0 ? .9 : .5, true);
        }
        p.home();
        if (plug) {
            p.o(56, 11, 4.4, 4.4); p.ink(1, 1.8, true);
            for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4 + t * .4, r = 8.6 + .9 * sin(t * 3 + i * Math.PI); p.m(56 + 6.8 * Math.cos(a), 11 + 6.8 * sin(a)).l(56 + r * Math.cos(a), 11 + r * sin(a)); }
            p.ink(1, 1.6, true);
        } else if (v <= .2) { double q = mod(t * .22, 1); p.at(40 + 5 * sin(q * 9), 10 + 22 * q, 40 * sin(q * 9), .8).m(0, 0).c(3, -4.4, 8, -4, 11, 0).c(8, 4, 3, 4.4, 0, 0).z().fill(.6 * sin(q * Math.PI), true); p.home(); }
    }
    private Cells() {}
}
