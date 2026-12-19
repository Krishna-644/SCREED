package com.kcs.screed;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Backgrounds, and the colours found in them. */
final class Wall {
    static File file(Context c) { return new File(c.getFilesDir(), "wall.jpg"); }

    /** Copies a picked photo into the app, turned upright and no larger than the screen needs. Off the main thread. */
    static boolean take(Context c, Uri u) {
        try (InputStream in = c.getContentResolver().openInputStream(u)) {
            if (in == null) return false;
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[65536];
            for (int n; (n = in.read(b)) > 0; ) { o.write(b, 0, n); if (o.size() > 60_000_000) return false; }
            byte[] d = o.toByteArray();
            BitmapFactory.Options f = new BitmapFactory.Options();
            f.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(d, 0, d.length, f);
            if (f.outWidth <= 0) return false;
            f.inJustDecodeBounds = false;
            f.inSampleSize = 1;
            while (Math.min(f.outWidth, f.outHeight) / (f.inSampleSize * 2) >= 1080) f.inSampleSize *= 2;
            while ((long) f.outWidth * f.outHeight / f.inSampleSize / f.inSampleSize > 12_000_000) f.inSampleSize *= 2;
            Bitmap p = BitmapFactory.decodeByteArray(d, 0, d.length, f);
            if (p == null) return false;
            int deg = 0;
            try {
                int e = new ExifInterface(new ByteArrayInputStream(d)).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
                deg = e == 6 ? 90 : e == 3 ? 180 : e == 8 ? 270 : 0;
            } catch (IOException ignored) { }
            if (deg != 0) { Matrix m = new Matrix(); m.postRotate(deg); p = Bitmap.createBitmap(p, 0, 0, p.getWidth(), p.getHeight(), m, true); }
            File t = new File(c.getFilesDir(), "wall.tmp");
            try (FileOutputStream w = new FileOutputStream(t)) { p.compress(Bitmap.CompressFormat.JPEG, 90, w); }
            return t.renameTo(file(c));
        } catch (IOException | RuntimeException | OutOfMemoryError e) { return false; }
    }

    /** Up to four colours of a photo, strongest hue families first. */
    static List<Integer> colours(Bitmap b) {
        Bitmap s = Bitmap.createScaledBitmap(b, 64, 64, true);
        int[] px = new int[4096];
        s.getPixels(px, 0, 64, 0, 0, 64, 64);
        double[] w = new double[24], L = new double[24], A = new double[24], B = new double[24];
        for (int p : px) {
            double[] k = Tones.lch(p);
            if (k[0] < .18 || k[0] > .97 || k[1] < .025) continue;
            int i = (int) (k[2] / 15) % 24;
            double v = .02 + k[1];
            w[i] += v; L[i] += v * k[0]; A[i] += v * k[1] * Math.cos(Math.toRadians(k[2])); B[i] += v * k[1] * Math.sin(Math.toRadians(k[2]));
        }
        List<Integer> o = new ArrayList<>();
        boolean[] used = new boolean[24];
        while (o.size() < 4) {
            int best = -1;
            for (int i = 0; i < 24; i++) if (!used[i] && w[i] > 1.2 && (best < 0 || w[i] > w[best])) best = i;
            if (best < 0) break;
            for (int d = -2; d <= 2; d++) used[(best + d + 24) % 24] = true;
            double a = A[best] / w[best], c = B[best] / w[best];
            o.add(Tones.of((Math.toDegrees(Math.atan2(c, a)) + 360) % 360, Math.max(.09, Math.hypot(a, c)), 55));
        }
        if (o.isEmpty()) o.add(0xFF7C7E7A);
        return o;
    }

    /** Colours Android found in the phone's own wallpaper. Needs no permission. */
    static List<Integer> phone(Context c) {
        List<Integer> o = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 27) try {
            WallpaperColors k = WallpaperManager.getInstance(c).getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
            if (k != null) for (Color x : new Color[] {k.getPrimaryColor(), k.getSecondaryColor(), k.getTertiaryColor()}) {
                if (x == null) continue;
                int v = x.toArgb() | 0xFF000000;
                boolean near = false;
                for (int y : o) { double[] p = Tones.lch(v), q = Tones.lch(y); double d = Math.abs(p[2] - q[2]); near |= Math.min(d, 360 - d) < 18 && Math.abs(p[1] - q[1]) < .05; }
                if (!near) o.add(v);
            }
        } catch (RuntimeException ignored) { }
        if (o.isEmpty() && Build.VERSION.SDK_INT >= 31) o.add(c.getColor(android.R.color.system_accent1_500));
        // lead with the most colourful one, as Android does
        o.sort((a, b) -> Double.compare(Math.min(.1, Tones.lch(b)[1]), Math.min(.1, Tones.lch(a)[1])));
        return o;
    }

    /** Photo, centre-cropped, under a wash of the theme's surface colour so text stays readable. */
    static final class Photo extends Drawable {
        private final Bitmap b;
        private final int wash;
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        Photo(Bitmap b, int wash) { this.b = b; this.wash = wash; }
        @Override public void draw(Canvas c) {
            float w = getBounds().width(), h = getBounds().height(), k = Math.max(w / b.getWidth(), h / b.getHeight());
            Matrix m = new Matrix();
            m.setScale(k, k);
            m.postTranslate((w - b.getWidth() * k) / 2, (h - b.getHeight() * k) / 2);
            c.drawBitmap(b, m, p);
            c.drawColor(wash);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
    private Wall() {}
}
