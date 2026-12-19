package com.kcs.screed;

/** The line drawings beside the clock. Each is drawn on a 200 by 150 sheet at time t, in seconds. */
final class Scenes {
    static final String[][] ALL = {{"boat", "Boat"}, {"kite", "Kite"}, {"auto", "Auto ride"}, {"crane", "Crane"},
        {"smoke", "Incense"}, {"cat", "Cat and firefly"}, {"rain", "Umbrella"}, {"orbit", "Planet"}};

    static void draw(String id, Pen p, double t) {
        p.home();
        switch (id) {
            case "kite": kite(p, t); break;
            case "auto": auto(p, t); break;
            case "crane": crane(p, t); break;
            case "smoke": smoke(p, t); break;
            case "cat": cat(p, t); break;
            case "rain": rain(p, t); break;
            case "orbit": orbit(p, t); break;
            default: boat(p, t);
        }
        p.home();
    }

    private static double sin(double v) { return Math.sin(v); }
    private static double cos(double v) { return Math.cos(v); }
    private static double mod(double a, double b) { return ((a % b) + b) % b; }
    private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
    private static double ease(double v) { v = clamp(v); return v * v * (3 - 2 * v); }
    private static double span(double v, double a, double b) { return ease((v - a) / (b - a)); }

    /* ---- boat ---- */
    private static double sea(double x, double t) { return 112 + 3.2 * sin(x * .062 - t * 1.25) + 1.6 * sin(x * .12 - t * 1.9 + 1); }
    private static void swell(Pen p, double y, double amp, double k, double ph, double x0, double x1, double al) {
        for (double x = x0; x < x1; x += 8) {
            double e = Math.min(x - x0, x1 - 8 - x) / 34;
            p.m(x, y + amp * sin(x * k - ph));
            for (double u = x + 2; u <= x + 8.4; u += 2) p.l(u, y + amp * sin(u * k - ph));
            p.ink(al * clamp(e + .12));
        }
    }
    private static void boat(Pen p, double t) {
        p.o(163, 98, 17, 17); p.hue();
        for (int i = 0; i < 2; i++) {
            double x = 24 + i * 17 + 8 * sin(t * .2 + i), y = 34 + i * 9 + 3 * sin(t * .7 + i * 2), f = 3.5 * sin(t * 5 + i * 2);
            p.m(x - 7, y - 2 - f).q(x - 3, y - 4 - f * .4, x, y).q(x + 3, y - 4 - f * .4, x + 7, y - 2 - f); p.ink(.75);
        }
        double bx = 96 + 12 * sin(t * .22), by = sea(bx, t) - 4, an = Math.toDegrees(Math.atan((sea(bx + 14, t) - sea(bx - 14, t)) / 28)) * .9 - 3 + 1.5 * sin(t * .8);
        p.at(bx, by, an, 1);
        p.m(-36, -8).l(37, -9).q(31, 7, 20, 10).l(-24, 10).q(-32, 4, -36, -8).z().wipe().ink();
        p.m(-32, -2).l(33, -3); p.ink(.6);
        p.m(0, -9).l(0, -84); p.ink();
        double b = 3 * sin(t * 1.1);
        p.m(4, -79).c(22 + b, -60, 35 + b, -36, 33, -16).q(18, -20, 4, -16).z().wipe().hue();
        p.m(4, -42).q(18 + b * .5, -44, 26 + b, -43); p.hue(.55);
        p.m(-4, -71).c(-12 + b * .5, -50, -22 + b * .5, -30, -31, -13).q(-16, -17, -4, -14).z().wipe().ink();
        p.m(0, -84).q(5, -87 + 2 * sin(t * 6), 9, -84 + 2 * sin(t * 6 - 1)).q(12, -82 + 2 * sin(t * 6 - 2), 16, -84 + 2 * sin(t * 6 - 3)); p.hue();
        p.home();
        p.m(-4, sea(-4, t));
        for (double x = 0; x <= 204; x += 4) p.l(x, sea(x, t));
        p.l(204, 154).l(-4, 154).z().wipe();
        p.ink(0);
        for (double x = 2; x < 198; x += 7) {
            p.m(x, sea(x, t));
            for (double u = x + 1.75; u <= x + 7.4; u += 1.75) p.l(u, sea(u, t));
            p.ink(clamp(Math.min(x, 191 - x) / 30 + .1));
        }
        swell(p, 124, 2.2, .085, t * 1.6, 26 + 5 * sin(t * .4), 92, .7);
        swell(p, 125, 2.2, .085, t * 1.6, 112, 178 + 5 * sin(t * .3), .55);
        swell(p, 136, 1.8, .1, t * 1.9, 58, 148, .45);
    }

    /* ---- kite over the rooftops ---- */
    private static void patang(Pen p, double al, boolean hue) {
        p.m(0, -25).l(21, 0).l(0, 25).l(-21, 0).z().wipe().ink(al, 2, hue);
        p.m(0, -25).l(0, 25); p.ink(al * .8, 2, hue);
        p.m(-21, 0).q(0, -24, 21, 0); p.ink(al * .8, 2, hue);
        p.m(0, 25).l(7, 34).l(-7, 34).z(); p.ink(al, 2, hue);
    }
    private static void kite(Pen p, double t) {
        double x2 = 46 + 7 * sin(t * .6 + 2), y2 = 30 + 5 * sin(t * .9);
        p.m(x2, y2).q(74, 92, 112, 146); p.ink(.35, 1.3, false);
        p.at(x2, y2, -14 + 9 * sin(t * .8), .5); patang(p, .7, false); p.home();
        double x = 138 + 15 * sin(t * .7) + 4 * sin(t * 1.9), y = 46 + 9 * sin(t * 1.1 + 1), an = 18 + 13 * sin(t * .9 + .5);
        p.m(52, 119).q(110 + 6 * sin(t), 112, x, y); p.ink(.7, 1.4, false);
        p.at(x, y, an, 1); patang(p, 1, true);
        p.m(0, 34);
        for (int i = 1; i <= 16; i++) p.l((i * .55) * sin(i * .55 - t * 4), 34 + i * 1.7);
        p.hue(.8);
        p.home();
        // parapet, water tank on its stand, aerial, string reel
        p.poly(2, 148, 2, 128, 78, 128, 78, 148).wipe().ink();
        p.poly(78, 138, 128, 138, 128, 148); p.ink(.6);
        p.m(10, 104).q(21, 98, 32, 104).l(32, 121).l(10, 121).z().wipe().ink();
        p.poly(10, 110, 32, 110); p.poly(10, 115.5, 32, 115.5); p.ink(.6);
        p.poly(13, 121, 13, 128); p.poly(29, 121, 29, 128); p.ink();
        p.poly(104, 138, 104, 118); p.poly(97, 121, 111, 121); p.poly(99, 125, 109, 125); p.ink(.6);
        p.o(50, 121, 4, 6); p.poly(42, 121, 46, 121); p.poly(54, 121, 59, 121); p.ink();
    }

    /* ---- autorickshaw ---- */
    private static void wheel(Pen p, double x, double y, double r, double a) {
        p.o(x, y, r, r).wipe().ink();
        for (int i = 0; i < 3; i++) { double q = a + i * Math.PI / 3; p.m(x - cos(q) * r * .6, y - sin(q) * r * .6).l(x + cos(q) * r * .6, y + sin(q) * r * .6); }
        p.ink(.7, 1.5, false);
    }
    private static void palm(Pen p, double x, double h, double sway, double al) {
        double tx = x + 8 + sway, ty = 130 - h;
        p.m(x, 130).q(x + 1, 130 - h * .55, tx, ty); p.ink(al);
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(-170 + i * 32), r = 19;
            p.m(tx, ty).q(tx + cos(a) * r * .7, ty + sin(a) * r * .7 - 5, tx + cos(a) * r + sway * .5, ty + sin(a) * r * .5 + 7);
        }
        p.ink(al);
    }
    private static void auto(Pen p, double t) {
        palm(p, mod(210 - t * 16, 270) - 35, 72, 2 * sin(t), .45);
        palm(p, mod(80 - t * 16, 270) - 35, 56, 2 * sin(t + 1), .45);
        double pole = mod(150 - t * 16, 270) - 35;
        p.poly(pole, 130, pole, 44); p.poly(pole - 9, 50, pole + 9, 50); p.ink(.35);
        double b = .9 * sin(t * 11) + .5 * sin(t * 17);
        p.at(0, b, 0, 1);
        p.m(50, 76).q(50, 58, 66, 57).l(112, 56).q(124, 56, 129, 66).l(139, 92).q(151, 95, 152, 108).l(151, 118).l(58, 118).q(48, 118, 48, 106).z().wipe().ink();
        p.m(50, 76).l(133, 76); p.hue();
        p.m(66, 57).q(62, 66, 62, 76); p.hue(.7);
        p.m(88, 56.5).l(88, 76); p.hue(.7);
        p.m(98, 76).l(98, 100).q(98, 106, 92, 106).l(74, 106); p.ink();
        p.m(106, 56).l(106, 76).l(112, 118); p.ink(.8);
        p.o(117, 80, 6, 6.5).wipe().ink();
        p.m(112, 88).q(108, 98, 112, 108); p.m(114, 92).l(130, 96); p.ink();
        p.m(133, 88).l(128, 97).l(134, 112); p.ink(.8);
        p.o(149, 102, 3, 4).wipe().hue();
        p.m(48, 104).l(94, 104); p.ink(.5);
        p.home();
        wheel(p, 68, 121, 9.5, t * 5);
        wheel(p, 141, 121, 9.5, t * 5);
        p.at(0, b, 0, 1).arc(141, 121, 14, 14, 200, 130); p.ink();
        p.home();
        p.m(8, 131).l(192, 131); p.ink(.9);
        for (int i = 0; i < 5; i++) { double x = mod(i * 44 - t * 62, 220) - 14; if (x > 4 && x < 176) { p.poly(x, 140, x + 18, 140); p.ink(.5 * clamp(Math.min(x, 176 - x) / 24)); } }
        for (int i = 0; i < 3; i++) { double q = mod(t * .8 + i / 3d, 1); p.o(42 - q * 30, 114 - q * 10, 2 + q * 5, 2 + q * 5); p.ink(.6 * (1 - q), 1.5, false); }
    }

    /* ---- tower crane stacking floors ---- */
    private static void floor(Pen p, double x, double y, double al, boolean hue) {
        p.box(x - 27, y, x + 27, y + 4).wipe().ink(al, 2, hue);
        for (int i = -1; i <= 1; i++) p.poly(x + i * 22, y + 4, x + i * 22, y + 14);
        p.ink(al, 2, hue);
    }
    private static void crane(Pen p, double t) {
        double per = 7, q = t / per;
        int n = (int) mod(Math.floor(q), 6);
        double f = mod(q, 1), gone = n == 5 ? 1 - span(f, .45, .9) : 1;
        double tx, ty, ground = 138;
        boolean load = n < 5 && f < .62;
        double top = ground - 14 * (n + 1);
        if (n == 5) { tx = 118; ty = 60; }
        else if (f < .16) { tx = 118; ty = ground - 14 + (40 - ground + 14) * span(f, .02, .16); }
        else if (f < .4) { tx = 118 - 56 * span(f, .16, .4); ty = 40; }
        else if (f < .62) { tx = 62; ty = 40 + (top - 40) * span(f, .42, .61); }
        else { tx = 62 + 56 * span(f, .74, .92); ty = f < .74 ? top + (40 - top) * span(f, .64, .74) : 40 + (ground - 14 - 40) * span(f, .92, 1); }
        if (n == 5) { tx = 118; ty = f < .9 ? 124 : 124; }
        // tower
        p.poly(150, 140, 150, 30); p.poly(162, 140, 162, 30); p.ink();
        for (int i = 0; i < 9; i++) { double y = 140 - i * 12; if (i % 2 == 0) p.m(150, y).l(162, y - 12); else p.m(162, y).l(150, y - 12); }
        p.ink(.6, 1.5, false);
        p.poly(30, 24, 190, 24); p.poly(30, 30, 190, 30); p.poly(30, 24, 30, 30); p.poly(190, 24, 190, 30); p.ink();
        for (int i = 0; i < 10; i++) p.m(30 + i * 12, 30).l(36 + i * 12, 24).l(42 + i * 12, 30);
        p.ink(.5, 1.3, false);
        p.m(156, 8).l(70, 24); p.m(156, 8).l(186, 24); p.ink(.7, 1.5, false);
        p.poly(150, 24, 156, 8, 162, 24); p.ink();
        p.box(176, 30, 187, 42); p.ink();
        p.box(140, 30, 150, 43); p.ink();
        for (int i = 0; i < Math.min(n, 5); i++) floor(p, 62, ground - 14 * (i + 1), gone, false);
        p.box(tx - 5, 30, tx + 5, 34); p.ink();
        p.poly(tx, 34, tx, ty - 8); p.ink(.9, 1.4, false);
        p.poly(tx - 20, ty, tx, ty - 8, tx + 20, ty); p.ink(load ? 1 : .0, 1.4, true);
        if (load) floor(p, tx, ty, 1, true);
        else if (n < 5) { p.arc(tx, ty - 5, 3, 3, -90, 230); p.hue(); floor(p, 118, ground - 14, n == 4 ? 0 : span(f, .7, .85), true); }
        else floor(p, 118, ground - 14, span(f, .8, 1), true);
        p.poly(16, 139, 184, 139); p.ink();
    }

    /* ---- concrete block with an incense stick ---- */
    private static void block(Pen p, double x, double y, double x2, double y2, double d) {
        p.poly(x, y, x + d, y - d * .6, x2 + d, y - d * .6, x2 + d, y2 - d * .6, x2, y2, x, y2).z().wipe().ink();
        p.poly(x, y, x2, y, x2, y2); p.poly(x2, y, x2 + d, y - d * .6); p.ink();
    }
    private static void smoke(Pen p, double t) {
        for (int s = 0; s < 3; s++) {
            double px = 0, py = 0;
            for (int i = 0; i <= 34; i++) {
                double h = i / 34d, y = 62 - 60 * h;
                double x = 108 + (4 + 30 * h) * h * sin(h * (5 + s * .7) - t * (1.1 + s * .13) + s * 2.1) + 10 * h * sin(t * .3) + (s - 1) * 5 * h;
                if (i > 0) { p.m(px, py).l(x, y); p.ink((1 - h) * (s == 0 ? .95 : .5) * clamp(h * 6 + .3), 2, false); }
                px = x; py = y;
            }
        }
        block(p, 66, 112, 122, 142, 16);
        block(p, 46, 88, 136, 112, 16);
        for (int i = 0; i < 6; i++) p.box(55 + i * 13, 95, 61 + i * 13, 105);
        p.ink(.7);
        p.box(84, 122, 102, 142); p.ink();
        p.poly(112, 120, 112, 134); p.ink(.6);
        p.o(101, 83, 4, 1.8); p.ink(.8, 1.5, false);
        p.poly(101, 83, 107.4, 64); p.ink();
        p.o(108, 62, 1.6 + .5 * sin(t * 2.2), 1.6 + .5 * sin(t * 2.2)); p.ink(1, 2.4, true);
        p.poly(20, 142, 180, 142); p.ink();
    }

    /* ---- cat watching a firefly ---- */
    private static void cat(Pen p, double t) {
        p.o(160, 32, 16, 16); p.ink(.9);
        p.o(155, 28, 3, 3); p.o(165, 37, 4, 4); p.ink(.5, 1.5, false);
        double[][] st = {{22, 26}, {52, 14}, {118, 18}, {186, 66}, {30, 66}};
        for (int i = 0; i < st.length; i++) { double r = 2.6 + 1.2 * sin(t * 1.3 + i * 2), x = st[i][0], y = st[i][1]; p.m(x - r, y).l(x + r, y); p.m(x, y - r).l(x, y + r); p.ink(.35 + .35 * sin(t * 1.3 + i * 2) * .9, 1.5, false); }
        double fx = 112 + 62 * sin(t * .45), fy = 52 + 20 * sin(t * .83 + 1) + 5 * sin(t * 2.1);
        // wall
        p.poly(6, 112, 194, 112); p.ink();
        p.poly(6, 122, 194, 122); p.ink(.6);
        p.poly(40, 122, 40, 136); p.poly(92, 122, 92, 136); p.poly(146, 122, 146, 136); p.poly(20, 136, 180, 136); p.poly(66, 136, 66, 148); p.poly(120, 136, 120, 148); p.ink(.35, 1.5, false);
        // body, from behind
        p.m(78, 70).c(62, 82, 56, 100, 62, 112).l(112, 112).c(118, 100, 112, 82, 98, 70).z().wipe().ink();
        double w = 9 * sin(t * 1.4);
        p.m(106, 109).c(120, 110, 122, 122, 119 + w * .3, 130).c(116 + w * .6, 138, 122 + w, 144, 129 + w, 139); p.ink(1, 2.6, false);
        double look = (fx - 88) * .16, ear = mod(t, 5.3) < .35 ? 3 * sin(mod(t, 5.3) / .35 * Math.PI * 2) : 0;
        p.at(88, 68, look, 1);
        p.m(-17, -10).c(-19, -20, -17, -27, -16 + ear, -37).q(-11, -34, -7, -28).q(0, -30, 7, -28).q(11, -34, 16 - ear, -37).c(17, -27, 19, -20, 17, -10).c(13, 3, -13, 3, -17, -10).z().wipe().ink();
        p.m(17, -9).l(27, -12); p.m(17, -6).l(26, -5); p.m(-17, -9).l(-27, -12); p.m(-17, -6).l(-26, -5); p.ink(.6, 1.3, false);
        p.home();
        double g = .55 + .45 * sin(t * 3);
        p.o(fx, fy, 1.6, 1.6); p.ink(1, 2.4, true);
        p.o(fx, fy, 5 + g, 5 + g); p.ink(.5 * g, 1.3, true);
        double f = 3 * sin(t * 22);
        p.m(fx, fy - 1).l(fx - 4, fy - 5 - f); p.m(fx, fy - 1).l(fx + 4, fy - 5 + f); p.ink(.6, 1.2, false);
    }

    /* ---- umbrella in the rain ---- */
    private static void rain(Pen p, double t) {
        double cx = 100, cy = 78, an = 8 + 4 * sin(t * .8);
        p.m(54, 25).c(41, 25, 39, 11, 53, 11).c(56, 1, 76, 1, 80, 9).c(90, 4, 102, 11, 97, 18).c(104, 22, 98, 25, 92, 25).z();
        p.ink(.8);
        for (int i = 0; i < 30; i++) {
            double x0 = mod(i * 53.7, 190) + 4, sp = 78 + mod(i * 17, 30), y = mod(t * sp + i * 41.3, 150), x = x0 - y * .16;
            double dx = (x - cx - 4) / 45, roof = Math.abs(dx) < 1 ? cy - 42 * Math.sqrt(1 - dx * dx) : 999;
            if (y < 26 && x > 40 && x < 112) continue;
            if (y + 8 > roof) { if (y + 8 < roof + 7) { p.m(x - 3, roof - 3).l(x - 5, roof - 6); p.m(x + 1, roof - 3).l(x + 4, roof - 6); p.ink(.6, 1.3, false); } continue; }
            if (y > 130) continue;
            p.m(x, y).l(x - 1.4, y + 9); p.ink(.55, 1.5, false);
        }
        p.at(cx, cy, an, 1);
        p.m(0, -10).l(0, 44).c(0, 54, -13, 54, -13, 45); p.ink();
        p.m(-46, 0).c(-42, -32, -20, -43, 0, -43).c(20, -43, 42, -32, 46, 0).q(38, -8, 30.6, 0).q(23, -8, 15.3, 0).q(7.6, -8, 0, 0).q(-7.6, -8, -15.3, 0).q(-23, -8, -30.6, 0).q(-38, -8, -46, 0).z().wipe().hue();
        p.m(0, -43).q(-13, -28, -15.3, 0); p.m(0, -43).q(13, -28, 15.3, 0); p.hue(.6);
        p.m(0, -43).l(0, -49); p.hue();
        p.home();
        for (int i = 0; i < 5; i++) { double q = mod(t * .55 + i * .37, 1), x = 22 + mod(i * 47 + Math.floor(t * .55 + i * .37) * 31, 158); p.o(x, 139 + (i % 2) * 5, 2 + 13 * q, .8 + 3.4 * q); p.ink(.75 * (1 - q), 1.5, false); }
    }

    /* ---- ringed planet ---- */
    private static void moon(Pen p, double a, double rx, double ry, double r, boolean front, boolean hue) {
        if (sin(a) > 0 != front) return;
        p.o(cos(a) * rx, sin(a) * ry, r, r).wipe().ink(1, 2, hue);
    }
    private static void orbit(Pen p, double t) {
        double[][] st = {{20, 30}, {44, 118}, {66, 16}, {150, 128}, {182, 34}, {128, 12}, {16, 84}};
        for (int i = 0; i < st.length; i++) { double r = i % 3 == 0 ? 3 : 1.6, al = .4 + .35 * sin(t * 1.1 + i * 1.9); p.m(st[i][0] - r, st[i][1]).l(st[i][0] + r, st[i][1]); p.m(st[i][0], st[i][1] - r).l(st[i][0], st[i][1] + r); p.ink(al, 1.5, false); }
        double c = mod(t, 9) / 1.3;
        if (c < 1) { double x = 178 - 90 * c, y = 12 + 34 * c; p.m(x, y).l(x + 18 * (1 - c) + 4, y - 7 * (1 - c) - 1.5); p.hue(sin(c * Math.PI)); }
        double a = t * .6, b = t * .95 + 2, y = 75 + 2 * sin(t * .5);
        p.at(100, y, -18, 1);
        moon(p, a, 82, 25, 5, false, false);
        p.arc(0, 0, 60, 15, 180, 180); p.hue(); p.arc(0, 0, 49, 11, 180, 180); p.hue(.6);
        moon(p, b, 70, 20, 3, false, true);
        p.o(0, 0, 33, 33).wipe().ink();
        double s = mod(t * 5, 40);
        for (int i = -2; i <= 2; i++) { double yy = i * 12 - 1, h = Math.sqrt(Math.max(0, 33 * 33 - yy * yy)); if (i == 0) continue; p.m(-h, yy).q(0, yy + 8, h * .35 - Math.abs(i) * 4, yy + 6.5); p.ink(.5, 1.5, false); }
        p.o(10, -15, 5, 3); p.ink(.6, 1.5, false);
        // front of the rings passes over the planet
        p.arc(0, 0, 60, 15, 0, 180).arc(0, 0, 49, 11, 0, 180); 
        p.ink(0);
        p.arc(0, 0, 60, 15, 0, 180); p.hue(); p.arc(0, 0, 49, 11, 0, 180); p.hue(.6);
        moon(p, b, 70, 20, 3, true, true);
        moon(p, a, 82, 25, 5, true, false);
    }
    private Scenes() {}
}
