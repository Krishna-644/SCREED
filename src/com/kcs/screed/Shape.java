package com.kcs.screed;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Draws a glyph string with every corner eased. Cut corners become true curves, square ones get a small radius. */
final class Shape {
    private static final double K = .5523;

    static void draw(String d, Pen p) {
        Matcher m = Pattern.compile("[A-Za-z]|-?(?:\\d+\\.?\\d*|\\.\\d+)").matcher(d);
        List<String> t = new ArrayList<>();
        while (m.find()) t.add(m.group());
        List<double[]> pts = new ArrayList<>(); // x, y, or x, y, and two controls for a curve into that point
        boolean curved = false;
        double x = 0, y = 0;
        char c = 'M';
        for (int i = 0; i < t.size(); ) {
            if (Character.isLetter(t.get(i).charAt(0))) c = t.get(i++).charAt(0);
            if (c == 'Z') { emit(p, pts, true, curved); curved = false; if (!pts.isEmpty()) { x = pts.get(0)[0]; y = pts.get(0)[1]; } pts.clear(); continue; }
            if (c == 'H') x = n(t, i++);
            else if (c == 'V') y = n(t, i++);
            else if (c == 'C') {
                double[] v = {n(t, i + 4), n(t, i + 5), n(t, i), n(t, i + 1), n(t, i + 2), n(t, i + 3)};
                i += 6; x = v[0]; y = v[1]; pts.add(v); curved = true;
                continue;
            } else if (c == 'a') { // half circle down or up, as two quarter curves
                double r = n(t, i), dy = n(t, i + 6), s = dy > 0 ? -1 : 1;
                i += 7;
                pts.add(new double[] {x + s * r, y + dy / 2, x + s * r * K, y, x + s * r, y + dy / 2 * (1 - K)});
                pts.add(new double[] {x, y + dy, x + s * r, y + dy / 2 * (1 + K), x + s * r * K, y + dy});
                y += dy; curved = true;
                continue;
            } else {
                double a = n(t, i), b = n(t, i + 1);
                i += 2;
                if (c == 'l') { a += x; b += y; }
                x = a; y = b;
                if (c == 'M') { emit(p, pts, false, curved); curved = false; pts.clear(); c = 'L'; }
            }
            pts.add(new double[] {x, y});
        }
        emit(p, pts, false, curved);
    }
    private static double n(List<String> t, int i) { return Double.parseDouble(t.get(i)); }

    private static void emit(Pen p, List<double[]> v, boolean closed, boolean curved) {
        if (v.isEmpty()) return;
        if (curved) {
            p.m(v.get(0)[0], v.get(0)[1]);
            for (int i = 1; i < v.size(); i++) { double[] q = v.get(i); if (q.length > 2) p.c(q[2], q[3], q[4], q[5], q[0], q[1]); else p.l(q[0], q[1]); }
            if (closed) p.z();
            return;
        }
        // each corner: where it starts, its tip, where it ends
        List<double[]> cut = new ArrayList<>();
        int n = v.size();
        boolean[] gone = new boolean[n];
        for (int i = 0; i < n; i++) {
            if (gone[i]) continue;
            double[] a = v.get(i), b = at(v, i + 1, closed), o = at(v, i - 1, closed), q = at(v, i + 2, closed);
            if (b != null && o != null && q != null && n > 3) {
                double dx = Math.abs(b[0] - a[0]), dy = Math.abs(b[1] - a[1]);
                boolean h1 = o[1] == a[1] && o[0] != a[0], v1 = o[0] == a[0] && o[1] != a[1], h2 = b[1] == q[1] && b[0] != q[0], v2 = b[0] == q[0] && b[1] != q[1];
                if (dx > .5 && dy > .5 && dx <= 4.6 && dy <= 4.6 && (h1 && v2 || v1 && h2) && !gone[(i + 1) % n]) {
                    cut.add(new double[] {a[0], a[1], h1 ? b[0] : a[0], h1 ? a[1] : b[1], b[0], b[1], 1});
                    gone[(i + 1) % n] = true;
                    if (i + 1 >= n) cut.remove(0);
                    continue;
                }
            }
            cut.add(new double[] {a[0], a[1], a[0], a[1], a[0], a[1], 0});
        }
        int k = cut.size();
        for (int i = 0; i < k; i++) {
            double[] c = cut.get(i);
            if (c[6] == 1 || !closed && (i == 0 || i == k - 1)) continue;
            double[] o = cut.get((i + k - 1) % k), q = cut.get((i + 1) % k);
            double ox = o[6] == 1 ? o[4] : o[2], oy = o[6] == 1 ? o[5] : o[3], qx = q[0], qy = q[1];
            if (q[6] == 0) { qx = q[2]; qy = q[3]; }
            double l1 = Math.hypot(ox - c[2], oy - c[3]), l2 = Math.hypot(qx - c[2], qy - c[3]);
            boolean square = Math.abs((ox - c[2]) * (qx - c[2]) + (oy - c[3]) * (qy - c[3])) < .01;
            double r = Math.min(square ? 2.2 : 1.3, Math.min(l1, l2) * .45);
            if (l1 == 0 || l2 == 0) continue;
            c[0] = c[2] + (ox - c[2]) / l1 * r; c[1] = c[3] + (oy - c[3]) / l1 * r;
            c[4] = c[2] + (qx - c[2]) / l2 * r; c[5] = c[3] + (qy - c[3]) / l2 * r;
        }
        double[] f = cut.get(0);
        p.m(f[4], f[5]);
        for (int i = 1; i < k; i++) turn(p, cut.get(i));
        if (closed) { turn(p, f); p.z(); }
    }
    private static double[] at(List<double[]> v, int i, boolean closed) { int n = v.size(); return closed ? v.get((i + n) % n) : i < 0 || i >= n ? null : v.get(i); }
    private static void turn(Pen p, double[] c) {
        p.l(c[0], c[1]);
        if (c[0] != c[4] || c[1] != c[5]) p.c(c[0] + (c[2] - c[0]) * K, c[1] + (c[3] - c[1]) * K, c[4] + (c[2] - c[4]) * K, c[5] + (c[3] - c[5]) * K, c[4], c[5]);
    }
    private Shape() {}
}
