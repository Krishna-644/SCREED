package com.kcs.screed;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import java.io.File;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.Map;

/** Makes every icon fit one line style: own glyph, else the app's one-colour layer, else a conversion. */
final class Icons {
    private static final int N = 144;
    private static final Map<String, Path> PATHS = new HashMap<>();
    private static final Map<String, String> PKG = new HashMap<>();
    private static final String[][] SYSTEM = {
        {"dialer", "phone"}, {"incallui", "phone"}, {"messaging", "bubble"}, {"mms", "bubble"}, {"contacts", "person"},
        {"camera", "cam"}, {"gallery", "hill"}, {"photos", "hill"}, {"calculator", "calc"}, {"calendar", "cal"},
        {"clock", "clock"}, {"settings", "sliders"}, {"documentsui", "folder"}, {"filemanager", "folder"}, {"file", "folder"},
        {"browser", "globe"}, {"weather", "sun"}, {"recorder", "mic"}, {"music", "tune"}, {"notes", "note"}, {"note", "note"},
        {"compass", "pin"}, {"health", "heart"}, {"translate", "lang"}, {"scanner", "scan"}, {"market", "down"}, {"email", "mail"}};

    static {
        String[] m = {"com.whatsapp:ticks", "com.whatsapp.w4b:ticks", "com.instagram.android:frames", "com.google.android.apps.photos:hill",
            "com.google.android.youtube:play", "com.brave.browser:shield", "com.android.chrome:globe", "org.mozilla.firefox:globe",
            "com.reddit.frontpage:thread", "com.google.android.gm:mail", "com.phonepe.app:rupee", "com.google.android.apps.nbu.paisa.user:rupee",
            "com.google.android.apps.maps:pin", "in.amazon.mShop.android.shopping:box", "com.amazon.mShop.android.shopping:box",
            "com.google.android.apps.authenticator2:key", "com.discord:head", "com.google.android.apps.docs:stack", "com.flipkart.android:cart",
            "com.google.android.googlequicksearchbox:lens", "cris.org.in.prs.ima:train", "com.jio.myjio:sim", "com.google.android.keep:note",
            "com.linkedin.android:case", "com.netflix.mediaclient:tv", "com.microsoft.office.outlook:tray", "net.one97.paytm:wallet",
            "com.pinterest:tack", "com.android.vending:down", "com.spotify.music:bars", "in.swiggy.android:bowl", "com.application.zomato:bowl",
            "org.telegram.messenger:send", "com.google.android.apps.translate:lang", "com.truecaller:id", "com.ubercab:car",
            "com.twitter.android:hash", "us.zoom.videomeetings:video", "com.google.android.apps.youtube.music:tune",
            "com.google.android.apps.messaging:bubble", "com.google.android.dialer:phone", "com.google.android.contacts:person",
            "com.google.android.deskclock:clock", "com.google.android.calendar:cal", "com.google.android.calculator:calc",
            "com.google.android.apps.nbu.files:folder", "com.google.android.apps.fitness:heart", "com.amazon.kindle:book"};
        for (String s : m) PKG.put(s.substring(0, s.indexOf(':')), s.substring(s.indexOf(':') + 1));
    }

    /** Built-in glyph for a package. Keyword guesses only apply to apps that came with the phone. */
    static String glyphFor(String pkg, String screen, boolean system) {
        // ColorOS and others keep Phone and Contacts in one package, so look at which screen it opens
        if (system && screen.toLowerCase(java.util.Locale.ROOT).contains("dial")) return "phone";
        String g = PKG.get(pkg);
        if (g != null || !system) return g;
        String p = pkg.toLowerCase(java.util.Locale.ROOT);
        for (String[] k : SYSTEM) if (p.contains(k[0])) return k[1];
        return null;
    }

    static synchronized Path path(String name) {
        Path p = PATHS.get(name);
        if (p != null) return p;
        Path o = new Path();
        String d = Glyphs.get(name);
        Shape.draw(d == null ? Glyphs.get("box") : d, new AndroidPen(o));
        PATHS.put(name, o);
        return o;
    }

    /* ---- disk cache, so a killed launcher process can draw its first frame at once ---- */

    static boolean load(App a, File dir) {
        String h = name(a.key);
        a.mask = BitmapFactory.decodeFile(new File(dir, h + ".png").getPath());
        a.maskLight = BitmapFactory.decodeFile(new File(dir, h + "_l.png").getPath());
        return a.mask != null;
    }
    static void save(App a, File dir) {
        write(a.mask, new File(dir, name(a.key) + ".png"));
        File l = new File(dir, name(a.key) + "_l.png");
        if (a.maskLight != null) write(a.maskLight, l); else l.delete();
    }
    private static String name(String key) { return key.replaceAll("[^A-Za-z0-9.#]", "_"); }
    private static void write(Bitmap b, File f) {
        File t = new File(f.getPath() + ".tmp");
        try (FileOutputStream o = new FileOutputStream(t)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
        catch (java.io.IOException e) { t.delete(); return; }
        t.renameTo(f);
    }

    /* ---- conversion ---- */

    static void convert(App a, Drawable d) {
        int[] px = new int[N * N];
        if (d instanceof AdaptiveIconDrawable) {
            AdaptiveIconDrawable ad = (AdaptiveIconDrawable) d;
            if (Build.VERSION.SDK_INT >= 33 && ad.getMonochrome() != null) {
                float[] f = alpha(render(px, ad.getMonochrome()));
                if (share(f) > .004f && share(f) < .7f) { a.mask = line(f); a.maskLight = null; return; }
            }
            render(px, ad.getBackground(), ad.getForeground());
        } else {
            Bitmap b = Bitmap.createBitmap(N, N, Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, N, N);
            d.draw(new Canvas(b));
            b.getPixels(px, 0, N, 0, 0, N, N);
        }
        fromPixels(a, px);
    }

    /** Adaptive layers are 108 wide with 72 visible. */
    private static int[] render(int[] px, Drawable... layers) {
        Bitmap b = Bitmap.createBitmap(N, N, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        for (Drawable l : layers) if (l != null) { l.setBounds(-N / 4, -N / 4, N + N / 4, N + N / 4); l.draw(c); }
        b.getPixels(px, 0, N, 0, 0, N, N);
        return px;
    }

    private static void fromPixels(App a, int[] px) {
        float cover = 0;
        for (int p : px) if ((p >>> 24) > 127) cover++;
        cover /= N * N;
        // sample just inside the outer edge all the way round: that is the backing colour
        double[][][] m = new double[3][3][4];
        int[][] ring = new int[72][];
        int rn = 0;
        for (int t = 0; t < 72; t++) {
            double an = t * Math.PI / 36, ca = Math.cos(an), sa = Math.sin(an);
            for (int r = 102; r > 6; r--) {
                int x = (int) Math.round(N / 2 + ca * r), y = (int) Math.round(N / 2 + sa * r);
                if (x < 0 || y < 0 || x >= N || y >= N || (px[y * N + x] >>> 24) < 243) continue;
                int X = (int) Math.round(N / 2 + ca * (r - 6)), Y = (int) Math.round(N / 2 + sa * (r - 6));
                ring[rn++] = new int[] {X, Y, px[Y * N + X]};
                break;
            }
        }
        double[][] pl = new double[3][];
        for (int ch = 0; ch < 3; ch++) {    // least squares plane, so gradients count as flat
            double[][] q = m[ch];
            for (int i = 0; i < rn; i++) {
                double[] v = {1, ring[i][0] / (double) N, ring[i][1] / (double) N};
                for (int r = 0; r < 3; r++) { for (int c = 0; c < 3; c++) q[r][c] += v[r] * v[c]; q[r][3] += v[r] * ch(ring[i][2], ch); }
            }
            for (int r = 0; r < 3; r++) q[r][r] += 1e-3;
            for (int r = 0; r < 3; r++) {
                double p = q[r][r];
                for (int c = r; c < 4; c++) q[r][c] /= p;
                for (int s = 0; s < 3; s++) if (s != r) { double k = q[s][r]; for (int c = r; c < 4; c++) q[s][c] -= k * q[r][c]; }
            }
            pl[ch] = new double[] {q[0][3], q[1][3], q[2][3]};
        }
        float bad = 0;
        for (int i = 0; i < rn; i++) if (dist(pl, ring[i][0], ring[i][1], ring[i][2]) > 45) bad++;
        bad /= Math.max(1, rn);
        float[] f = new float[N * N];
        for (int i = 0; i < f.length; i++) if ((px[i] >>> 24) > 153) {
            float t = (float) Math.max(0, Math.min(1, (dist(pl, i % N, i / N, px[i]) - 34) / 40));
            f[i] = t * t * (3 - 2 * t);
        }
        float sum = share(f);
        a.maskLight = null;
        if (cover > .6f && bad < .14f && sum > .015f && sum < .5f) { a.mask = line(f); return; }
        if (cover <= .6f && cover > .01f) { a.mask = trace(px); return; }
        a.mask = picture(px, false);
        a.maskLight = picture(px, true);
    }

    private static int ch(int c, int i) { return (c >> (16 - 8 * i)) & 255; }
    private static double dist(double[][] p, int x, int y, int c) {
        double s = 0;
        for (int i = 0; i < 3; i++) { double d = ch(c, i) - p[i][0] - p[i][1] * x / N - p[i][2] * y / N; s += d * d; }
        return Math.sqrt(s);
    }
    private static float lum(int c) { return (.3f * ch(c, 0) + .59f * ch(c, 1) + .11f * ch(c, 2)) / 255f; }
    private static float[] alpha(int[] px) { float[] f = new float[px.length]; for (int i = 0; i < f.length; i++) f[i] = (px[i] >>> 24) / 255f; return f; }
    private static float share(float[] f) { float s = 0; for (float v : f) if (v > .5f) s++; return s / f.length; }

    /** Scales the drawn part to fill the tile. */
    private static float[] crop(float[] f, boolean smooth) {
        int x0 = N, y0 = N, x1 = 0, y1 = 0;
        for (int i = 0; i < f.length; i++) if (f[i] > (smooth ? .5f : 0)) { int x = i % N, y = i / N; x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); }
        float k = (Math.max(x1 - x0, y1 - y0) + 1f) / (N - 12), ox = (x0 + x1) / 2f, oy = (y0 + y1) / 2f;
        float[] o = new float[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            float u = ox + (x - N / 2f) * k, v = oy + (y - N / 2f) * k;
            if (!smooth) { o[y * N + x] = at(f, Math.round(u), Math.round(v)); continue; }
            int i = (int) Math.floor(u), j = (int) Math.floor(v);
            float p = u - i, q = v - j;
            o[y * N + x] = (at(f, i, j) * (1 - p) + at(f, i + 1, j) * p) * (1 - q) + (at(f, i, j + 1) * (1 - p) + at(f, i + 1, j + 1) * p) * q;
        }
        return o;
    }
    private static float at(float[] f, int x, int y) { return x < 0 || y < 0 || x >= N || y >= N ? 0 : f[y * N + x]; }
    private static float[] reach(float[] f, int r, boolean min) {
        float[] o = new float[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            float m = min ? 1 : 0;
            for (int v = -r; v <= r; v++) for (int u = -r; u <= r; u++) if (u * u + v * v <= r * r + 1) { float z = at(f, x + u, y + v); m = min ? Math.min(m, z) : Math.max(m, z); }
            o[y * N + x] = m;
        }
        return o;
    }
    /** Solid shapes become outlines; strokes already thin stay as they are. */
    private static Bitmap line(float[] f) {
        float[] c = crop(f, true), e = reach(c, 7, true);
        for (int i = 0; i < c.length; i++) c[i] -= e[i];
        return bitmap(c);
    }
    private static Bitmap trace(int[] px) {
        float[] l = new float[N * N];
        for (int i = 0; i < l.length; i++) l[i] = (px[i] >>> 24) > 127 ? .4f + .2f * Math.round(lum(px[i]) * 3) : 0;
        l = crop(l, false);
        float[] hi = reach(l, 3, false), lo = reach(l, 3, true);
        for (int i = 0; i < l.length; i++) l[i] = hi[i] - lo[i] > .1f ? 1 : 0;
        return bitmap(l);
    }
    private static Bitmap picture(int[] px, boolean inv) {
        float a = 1, b = 0;
        for (int p : px) if ((p >>> 24) > 127) { a = Math.min(a, lum(p)); b = Math.max(b, lum(p)); }
        float[] o = new float[N * N];
        for (int i = 0; i < o.length; i++) {
            int x = i % N, y = i / N;
            float l = (lum(px[i]) - a) / Math.max(.01f, b - a);
            if (Math.min(x, N - 1 - x) + Math.min(y, N - 1 - y) >= 30) o[i] = (px[i] >>> 24) / 255f * (.1f + .9f * (inv ? 1 - l : l));
        }
        return bitmap(o);
    }
    private static Bitmap bitmap(float[] f) {
        int[] p = new int[f.length];
        for (int i = 0; i < p.length; i++) p[i] = Math.round(Math.max(0, Math.min(1, f[i])) * 255) << 24 | 0xFFFFFF;
        return Bitmap.createBitmap(p, N, N, Bitmap.Config.ARGB_8888);
    }
    private Icons() {}
}
