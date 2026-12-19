package com.kcs.screed;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.view.View;

/** Draws one icon as a line glyph or a tinted mask, bare or on a tinted shape. */
final class IconView extends View {
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG), img = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    private final String shape;
    private final boolean lightInk;
    private String glyph;
    private Bitmap mask;

    /** shape: line (none), disc, square. */
    IconView(Context c, String shape, int ink, int back) {
        super(c);
        this.shape = shape;
        lightInk = Tones.lch(ink)[0] > .6;
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(1.6f);
        pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setColor(ink);
        fill.setColor(back);
        img.setColorFilter(new PorterDuffColorFilter(ink, PorterDuff.Mode.SRC_IN));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    IconView glyph(String g) { glyph = g; mask = null; invalidate(); return this; }
    IconView app(App a) {
        glyph = a.glyph;
        mask = !lightInk && a.maskLight != null ? a.maskLight : a.mask;
        invalidate();
        return this;
    }
    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), s = Math.min(w, h);
        if (!shape.equals("line")) {
            r.set((w - s) / 2, (h - s) / 2, (w + s) / 2, (h + s) / 2);
            float k = shape.equals("disc") ? s / 2 : s * .3f;
            c.drawRoundRect(r, k, k, fill);
            s *= .54f;
        }
        if (glyph != null) {
            c.save();
            c.translate((w - s) / 2, (h - s) / 2);
            c.scale(s / 24, s / 24);
            c.drawPath(Icons.path(glyph), pen);
            c.restore();
        } else if (mask != null) {
            float k = s * .92f;
            r.set((w - k) / 2, (h - k) / 2, (w + k) / 2, (h + k) / 2);
            c.drawBitmap(mask, null, r, img);
        }
    }
}
