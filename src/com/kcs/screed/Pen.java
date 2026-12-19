package com.kcs.screed;

/** A small line-drawing surface with no Android types, so scenes can be previewed on a computer too. */
abstract class Pen {
    private double cos = 1, sin, sc = 1, ox, oy;
    protected abstract void M(double x, double y);
    protected abstract void L(double x, double y);
    protected abstract void C(double a, double b, double c, double d, double x, double y);
    protected abstract void Z();
    /** Strokes the current path and starts a new one. */
    abstract void ink(double alpha, double width, boolean accent);
    /** Fills the current path and starts a new one. */
    abstract void fill(double alpha, boolean accent);
    /** Wipes whatever is behind the current path, and keeps the path. */
    abstract Pen wipe();

    private double px, py;
    private double X(double x, double y) { return ox + sc * (x * cos - y * sin); }
    private double Y(double x, double y) { return oy + sc * (x * sin + y * cos); }
    Pen at(double x, double y, double deg, double s) { double r = Math.toRadians(deg); cos = Math.cos(r); sin = Math.sin(r); sc = s; ox = x; oy = y; return this; }
    Pen home() { return at(0, 0, 0, 1); }
    Pen m(double x, double y) { M(X(x, y), Y(x, y)); px = x; py = y; return this; }
    Pen l(double x, double y) { L(X(x, y), Y(x, y)); px = x; py = y; return this; }
    Pen c(double a, double b, double c, double d, double x, double y) { C(X(a, b), Y(a, b), X(c, d), Y(c, d), X(x, y), Y(x, y)); px = x; py = y; return this; }
    Pen q(double a, double b, double x, double y) { return c(px + (a - px) * 2 / 3, py + (b - py) * 2 / 3, x + (a - x) * 2 / 3, y + (b - y) * 2 / 3, x, y); }
    Pen z() { Z(); return this; }
    Pen poly(double... v) { m(v[0], v[1]); for (int i = 2; i < v.length; i += 2) l(v[i], v[i + 1]); return this; }
    Pen box(double x, double y, double x2, double y2) { return poly(x, y, x2, y, x2, y2, x, y2).z(); }
    /** Rounded box. */
    Pen rbox(double x, double y, double x2, double y2, double r) {
        double k = r * .4477;
        return m(x + r, y).l(x2 - r, y).c(x2 - k, y, x2, y + k, x2, y + r).l(x2, y2 - r).c(x2, y2 - k, x2 - k, y2, x2 - r, y2)
                .l(x + r, y2).c(x + k, y2, x, y2 - k, x, y2 - r).l(x, y + r).c(x, y + k, x + k, y, x + r, y).z();
    }
    /** Ellipse arc in degrees, clockwise from the right. */
    Pen arc(double x, double y, double rx, double ry, double from, double sweep) {
        int n = Math.max(1, (int) Math.ceil(Math.abs(sweep) / 45));
        double st = Math.toRadians(sweep / n), k = 4 / 3d * Math.tan(st / 4), a = Math.toRadians(from);
        m(x + rx * Math.cos(a), y + ry * Math.sin(a));
        for (int i = 0; i < n; i++, a += st) {
            double b = a + st;
            c(x + rx * (Math.cos(a) - k * Math.sin(a)), y + ry * (Math.sin(a) + k * Math.cos(a)), x + rx * (Math.cos(b) + k * Math.sin(b)), y + ry * (Math.sin(b) - k * Math.cos(b)), x + rx * Math.cos(b), y + ry * Math.sin(b));
        }
        return this;
    }
    Pen o(double x, double y, double rx, double ry) { return arc(x, y, rx, ry, 0, 360).z(); }
    void ink() { ink(1, 2, false); }
    void ink(double alpha) { ink(alpha, 2, false); }
    void hue() { ink(1, 2, true); }
    void hue(double alpha) { ink(alpha, 2, true); }
}
