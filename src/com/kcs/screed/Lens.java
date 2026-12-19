package com.kcs.screed;

/** Small drawings around the front camera. The camera sits at 0, 0 with radius r; one unit is one dp. */
final class Lens {
    static final String[][] ALL = {{"orbit", "Planet"}, {"eye", "Eye"}, {"sun", "Sun"}, {"cat", "Cat"}, {"ring", "Battery ring"},
        {"flower", "Flower"}, {"vinyl", "Record"}, {"koi", "Koi"}, {"wheel", "Big wheel"}, {"turtle", "Turtle"}, {"octopus", "Octopus"}, {"bee", "Bee"}, {"plane", "Paper plane"}, {"gears", "Gears"}, {"jelly", "Jelly"}};

    /** burst: seconds since the charger went in, or a large number. */
    static void draw(String id, Pen p, double t, double r, double v, boolean plug, double burst) {
        switch (id) {
            case "eye": eye(p, t, r); break;
            case "sun": sun(p, t, r); break;
            case "cat": cat(p, t, r); break;
            case "ring": ring(p, t, r, v, plug); break;
            case "orbit": orbit(p, t, r); break;
            case "flower": flower(p, t, r); break;
            case "vinyl": vinyl(p, t, r); break;
            case "koi": koi(p, t, r); break;
            case "wheel": wheel(p, t, r); break;
            case "turtle": turtle(p, t, r); break;
            case "octopus": octopus(p, t, r); break;
            case "bee": bee(p, t, r); break;
            case "plane": plane(p, t, r); break;
            case "gears": gears(p, t, r); break;
            case "jelly": jelly(p, t, r); break;
            default:
        }
        p.home();
        for (int i = 0; i < 3; i++) {
            double q = (burst - i * .28) / 1.3;
            if (q > 0 && q < 1) { double z = r + 4 + 46 * (1 - (1 - q) * (1 - q)); p.o(0, 0, z, z); p.ink(1 - q, 2, true); }
        }
    }
    private static double sin(double a) { return Math.sin(a); }
    private static double cos(double a) { return Math.cos(a); }
    private static double mod(double a, double b) { return ((a % b) + b) % b; }

    private static void orbit(Pen p, double t, double r) {
        double c = cos(Math.toRadians(-16)), s = sin(Math.toRadians(-16)), a = t * .9, R = r + 17, e = r * .62;
        p.o(0, 0, r + 3, r + 3); p.ink(.9, 1.6, false);
        for (int k = 0; k < 2; k++) { // ring, left out where it would pass behind the camera
            double q = k == 0 ? 1 : .86;
            for (int i = 0; i < 48; i++) {
                double u = i * Math.PI / 24, w = u + Math.PI / 24, x = R * q * cos(u), y = e * q * sin(u), x2 = R * q * cos(w), y2 = e * q * sin(w);
                if (Math.hypot(x, y) < r + 4.2 && y < 1) continue;
                if (Math.hypot(x, y) < r + 1) continue;
                p.m(x * c - y * s, x * s + y * c).l(x2 * c - y2 * s, x2 * s + y2 * c);
            }
            p.ink(k == 0 ? 1 : .5, 1.6, true);
        }
        double mx = (R + 8) * cos(a), my = (e + 5) * sin(a);
        if (!(sin(a) < 0 && Math.hypot(mx, my) < r + 6)) { p.o(mx * c - my * s, mx * s + my * c, 2.6, 2.6).fill(1, false); }
    }

    private static void eye(Pen p, double t, double r) {
        double b = mod(t, 4.3), shut = b < .22 ? sin(b / .22 * Math.PI) : b > .34 && b < .5 && mod(Math.floor(t / 4.3), 3) == 0 ? sin((b - .34) / .16 * Math.PI) : 0;
        double w = r + 17, h = (r + 5.5) * (1 - .55 * shut), lift = 1.2 * sin(t * .8);
        p.m(-w, 0).c(-w * .52, -h * 1.34, w * .52, -h * 1.34, w, 0); p.ink(1, 2.2, false);
        p.m(-w, 0).c(-w * .52, h * 1.34, w * .52, h * 1.34, w, 0); p.ink(1, 1.8, false);
        p.o(0, 0, r + 2.4, (r + 2.4)); p.ink(1 - .7 * shut, 1.6, true);
        for (int i = -2; i <= 2; i++) {
            double u = .5 + i * .16, q = 1 - u, x = -w * q * q * q + 3 * q * q * u * -w * .52 + 3 * q * u * u * w * .52 + w * u * u * u, y = -3 * q * u * h * 1.34;
            double an = -Math.PI / 2 + i * .34, l = 4.6;
            p.m(x + cos(an) * 2, y + sin(an) * 2).l(x + cos(an) * (2 + l), y + sin(an) * (2 + l) + shut * 4);
        }
        p.ink(.85, 1.6, false);
        p.m(-w * .62, h + 6 + lift).q(0, h + 11 + lift, w * .62, h + 6 + lift); p.ink(.35, 1.5, false);
    }

    private static void sun(Pen p, double t, double r) {
        p.o(0, 0, r + 3, r + 3); p.ink(1, 2, true);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + t * .22, z = r + (i % 2 == 0 ? 12.5 : 9.5) + 1.6 * sin(t * 2 + i * 2.1), q = r + 6.6;
            p.m(q * cos(a), q * sin(a)).l(z * cos(a), z * sin(a));
        }
        p.ink(1, 2, true);
    }

    private static void cat(Pen p, double t, double r) {
        double k = r + 3.5, e = mod(t, 4.1) < .4 ? 2.2 * sin(mod(t, 4.1) / .4 * Math.PI * 2) : 0, w = 1.4 * sin(t * 1.7);
        p.arc(0, 0, k, k, -32, 244); p.ink(1, 2, false);
        p.m(-k * .85, -k * .53).c(-k * 1.02, -k * .95, -k * 1.0, -k * 1.3, -k * .92 + e, -k * 1.55).c(-k * .62, -k * 1.4, -k * .46, -k * 1.2, -k * .34, -k * .98);
        p.q(0, -k * 1.06, k * .34, -k * .98);
        p.c(k * .46, -k * 1.2, k * .62, -k * 1.4, k * .92 - e, -k * 1.55).c(k * 1.0, -k * 1.3, k * 1.02, -k * .95, k * .85, -k * .53); p.ink(1, 2, false);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) { double y = (i - 1) * 3.6 + 2.5; p.m(s * (k + 2.5), y).l(s * (k + 12), y + (i - 1) * 2.6 + w * s * .6); }
        p.ink(.8, 1.5, false);
        p.m(-k * .5, k + 4).c(-k * 1.2, k + 12 + w, k * 1.1, k + 9 - w, k * .8 + w, k + 17); p.ink(0);
    }

    private static void ring(Pen p, double t, double r, double v, boolean plug) {
        double k = r + 4.5;
        p.o(0, 0, k, k); p.ink(.22, 3, false);
        p.arc(0, 0, k, k, -90, Math.max(8, 359.9 * v)); p.ink(1, 3, true);
        double a = plug ? t * 2.4 : 2 * Math.PI * v;
        if (plug) { p.arc(0, 0, k + 5, k + 5, Math.toDegrees(a), 70); p.ink(.8, 1.6, true); }
        else { double x = k * sin(a), y = -k * cos(a); p.o(x, y, 2.6 + .5 * sin(t * 2), 2.6 + .5 * sin(t * 2)); p.fill(1, true); }
    }
    private static void flower(Pen p, double t, double r) {
        double k = r + 2.5, l = k + 8.5 + 1.1 * sin(t * 1.3);
        for (int i = 0; i < 8; i++) {
            p.at(0, 0, i * 45 + t * 7 + 3 * sin(t * .9 + i), 1);
            p.m(k - .6, -3.4).c(k + 3, -7, l, -5, l, 0).c(l, 5, k + 3, 7, k - .6, 3.4); p.ink(1, 1.8, true);
            p.m(k + 2.5, 0).l(l - 3.6, 0); p.ink(.5, 1.3, true);
        }
        p.home();
        p.o(0, 0, r + 2, r + 2); p.ink(.9, 1.6, false);
    }

    private static void vinyl(Pen p, double t, double r) {
        p.o(0, 0, r + 10.5, r + 10.5); p.ink(1, 2, false);
        p.o(0, 0, r + 2.5, r + 2.5); p.ink(1, 1.8, true);
        double a = t * 85;
        for (int i = 0; i < 2; i++) { p.arc(0, 0, r + 5.2, r + 5.2, a + i * 180, 70); p.arc(0, 0, r + 7.8, r + 7.8, a + 25 + i * 180, 60); }
        p.ink(.6, 1.4, false);
        double x = r + 22, w = 1.1 * sin(t * 1.1);
        p.o(x, -7, 3, 3); p.ink(1, 1.8, false);
        p.m(x, -4).l(x + .5, 7).l(r + 8 + w, 13.5); p.ink(1, 1.8, false);
        p.m(r + 9.5 + w, 12.8).l(r + 4.8 + w, 15); p.ink(1, 3.2, true);
    }

    private static void koi(Pen p, double t, double r) {
        double k = r + 8.5;
        for (int i = 0; i < 2; i++) {
            double a = t * .85 + i * Math.PI, w = 2.6 * sin(t * 5 + i * 2);
            p.home().arc(0, 0, k, k, Math.toDegrees(a) - 112, 62); p.ink(.28, 1.4, false);
            p.at(k * cos(a), k * sin(a), Math.toDegrees(a) + 90, 1);
            p.m(9, 1.2).c(5, -4.8, -2, -4.2, -7, w * .3 - .4).l(-13, w - 3.4).q(-11, w, -12.4, w + 3.8).l(-7, w * .3 + .4).c(-2, 4.6, 5, 4.6, 9, 1.2).z();
            if (i == 0) p.fill(1, true); else p.ink(1, 1.7, false);
            p.m(1.5, -3.6).l(-1.5, -6.6 - w * .3); p.m(1.5, 3.8).l(-1.5, 6.8 - w * .3); p.ink(.9, 1.5, i == 0);
        }
        p.home();
        double q = mod(t * .4, 1);
        p.o(0, 0, r + 2 + 4 * q, r + 2 + 4 * q); p.ink(.45 * (1 - q), 1.3, false);
    }

    private static void wheel(Pen p, double t, double r) {
        double k = r + 7.5;
        p.m(-4, k - 2).l(-12, k + 15); p.m(4, k - 2).l(12, k + 15); p.m(-16, k + 15).l(16, k + 15); p.ink(.8, 1.8, false);
        p.o(0, 0, k, k); p.ink(1, 1.9, false);
        p.o(0, 0, r + 2.5, r + 2.5); p.ink(.7, 1.5, false);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + t * .35, x = k * cos(a), y = k * sin(a), s = .5 * sin(t * 2 + i);
            p.m((r + 2.5) * cos(a), (r + 2.5) * sin(a)).l(x, y); p.ink(.6, 1.3, false);
            p.m(x - 2.9, y + .6).l(x + 2.9, y + .6).c(x + 2.9 + s, y + 5.6, x - 2.9 + s, y + 5.6, x - 2.9, y + .6).z().fill(1, true);
        }
    }

    private static void turtle(Pen p, double t, double r) {
        double k = r + 7;
        p.at(0, .8 * sin(t * 1.2), -8 + 3 * sin(t * .6), 1);
        for (int i = 0; i < 4; i++) {
            double a = (i == 0 ? -42 : i == 1 ? 42 : i == 2 ? 140 : -140), w = (i < 2 ? 15 : 10) * sin(t * 2.2 + (i == 0 || i == 2 ? 0 : 1.6)), b = Math.toRadians(a), l = i < 2 ? 13 : 8.5;
            double x = k * cos(b), y = k * sin(b), d = Math.toRadians(a + w + (i < 2 ? a * .6 : 0)), n = d + Math.PI / 2;
            p.m(x - 3 * cos(n), y - 3 * sin(n)).c(x + l * cos(d) - 4 * cos(n), y + l * sin(d) - 4 * sin(n), x + l * 1.15 * cos(d) + cos(n), y + l * 1.15 * sin(d) + sin(n), x + 3 * cos(n), y + 3 * sin(n)); p.ink(1, 1.8, false);
        }
        double h = .9 * sin(t * 1.6);
        p.m(k - .4, -3.6).c(k + 5 + h, -6, k + 12 + h, -5, k + 12 + h, 0).c(k + 12 + h, 5, k + 5 + h, 6, k - .4, 3.6); p.ink(1, 1.8, false);
        p.o(k + 8 + h, -1.8, 1, 1); p.fill(1, false);
        p.m(-k, -1.6).l(-k - 5, 0).l(-k, 1.6); p.ink(1, 1.8, false);
        p.o(0, 0, k, k); p.ink(1, 2, true);
        p.o(0, 0, r + 2.2, r + 2.2); p.ink(.8, 1.4, true);
        for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4 + .39; p.m((r + 2.2) * cos(a), (r + 2.2) * sin(a)).l(k * cos(a), k * sin(a)); }
        p.ink(.8, 1.4, true);
        p.home();
    }

    private static void octopus(Pen p, double t, double r) {
        double k = r + 4;
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(28 + i * 24.8), dx = cos(a), dy = sin(a), side = i < 3 ? 1 : -1, l = 20 + 2 * (i % 2);
            double w = 3.6 * sin(t * 1.8 + i * 1.1), w2 = 5 * sin(t * 1.8 + i * 1.1 - 1.2);
            double x = k * dx, y = k * dy;
            p.m(x, y).c(x + dx * l * .4 - dy * w, y + dy * l * .4 + dx * w, x + dx * l * .75 - dy * w2, y + dy * l * .55 + 4, x + dx * l + side * 2, y + dy * l * .6 + 5 + w * .4)
                    .q(x + dx * l + side * 5.5, y + dy * l * .6 + 5 + w * .4, x + dx * l + side * 4.6, y + dy * l * .6 + 1.4 + w * .4);
            p.ink(1, 2, true);
        }
        p.arc(0, 0, k, k, 155, 230); p.ink(1, 2, true);
        for (int i = 0; i < 3; i++) { double q = mod(t * .35 + i * .34, 1); p.o(r + 14 + 3 * sin(t * 1.5 + i * 2) + i * 3, 4 - 22 * q, 1 + .6 * i, 1 + .6 * i); p.ink(.8 * sin(q * Math.PI), 1.2, false); }
    }

    private static double[] loop(double a, double r) { return new double[] {(r + 21) * cos(a), (r + 6.5) * sin(a) + 3 * sin(a * 2)}; }
    private static void trail(Pen p, double a, double r, double gap, double len) {
        for (int i = 0; i < 11; i++) {
            double b = Math.floor((a - .34 - i * gap) / gap) * gap;
            double[] x = loop(b, r), y = loop(b + len, r);
            p.m(x[0], x[1]).l(y[0], y[1]); p.ink(.75 * (1 - i / 11d), 1.5, false);
        }
    }
    private static void bee(Pen p, double t, double r) {
        double a = t * .95;
        double[] b = loop(a, r), n = loop(a + .05, r);
        p.o(0, 0, r + 2.5, r + 2.5); p.ink(.9, 1.6, false);
        trail(p, a, r, .13, .012);
        boolean left = n[0] < b[0];
        double y = b[1] + .9 * sin(t * 9), f = 1.5 + 1.2 * Math.abs(sin(t * 30)), s = left ? -1 : 1;
        p.at(b[0], y, 0, 1);
        p.o(-s * 1.2, -4.4, 2, f + 1.2); p.o(s * 1.8, -4.4, 1.8, f + 1); p.ink(.85, 1.2, false);
        p.o(0, 0, 5, 3.4); p.fill(1, true);
        p.m(-1.6, -3.1).l(-1.6, 3.1); p.m(1.4, -3.1).l(1.4, 3.1); p.ink(1, 1.4, false);
        p.o(s * 5, -.4, 1.7, 1.7); p.fill(1, false);
        p.home();
    }

    private static void plane(Pen p, double t, double r) {
        double a = t * .8;
        double[] b = loop(a, r), n = loop(a + .03, r);
        p.o(0, 0, r + 2.5, r + 2.5); p.ink(.9, 1.6, false);
        trail(p, a, r, .17, .085);
        p.at(b[0], b[1], Math.toDegrees(Math.atan2(n[1] - b[1], n[0] - b[0])), 1);
        double w = 1 + .12 * sin(t * 3);
        p.m(9, 0).l(-6.5, -5.8 * w).l(-3.4, 0).l(-6.5, 5.8 * w).z().fill(1, true);
        p.m(9, 0).l(-3.4, 0); p.ink(.9, 1.2, false);
        p.home();
    }

    private static void cog(Pen p, double x, double y, double in, double out, int n, double turn) {
        double s = 2 * Math.PI / n;
        for (int i = 0; i < n; i++) {
            double a = turn + i * s;
            double[] u = {a - s * .3, a - s * .19, a + s * .19, a + s * .3};
            for (int j = 0; j < 4; j++) { double q = j == 0 || j == 3 ? in : out, X = x + q * cos(u[j]), Y = y + q * sin(u[j]); if (i == 0 && j == 0) p.m(X, Y); else p.l(X, Y); }
        }
        p.z();
    }
    private static void gears(Pen p, double t, double r) {
        double in = r + 4.5, out = r + 8.5, a = t * .5, rat = 12 / 6d, at = Math.toRadians(24), d = out + 7.4;
        cog(p, 0, 0, in, out, 12, a); p.ink(1, 1.9, false);
        // six teeth against twelve: half a tooth out of step where they meet
        cog(p, d * cos(at), d * sin(at), 4.6, 8.6, 6, at + Math.PI + Math.PI / 6 - (a - at) * rat); p.ink(1, 1.8, true);
        p.o(d * cos(at), d * sin(at), 1.8, 1.8); p.ink(1, 1.5, true);
    }

    private static void jelly(Pen p, double t, double r) {
        for (int k = 0; k < 2; k++) {
            for (int i = 0; i <= 72; i++) {
                double a = i * Math.PI / 36, q = r + 5.5 + k * 3.2 + (1.5 + k * .6) * sin(3 * a + t * (1.5 - k * .5) + k) + 1.2 * sin(2 * a - t * 1.1 + k * 2);
                if (i == 0) p.m(q * cos(a), q * sin(a)); else p.l(q * cos(a), q * sin(a));
            }
            p.z().ink(k == 0 ? 1 : .55, k == 0 ? 2 : 1.5, k == 0);
        }
        double a = -2.2 + .2 * sin(t);
        p.arc(0, 0, r + 2.6, r + 2.6, Math.toDegrees(a), 34); p.ink(.8, 1.5, false);
    }
    private Lens() {}
}
