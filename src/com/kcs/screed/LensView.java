package com.kcs.screed;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.SystemClock;

/** Draws around the front camera, over everything else on home. Only as large as it needs to be. */

final class LensView extends PenView {
    private static final int BOX = 136; // dp, room for the charging ripple
    private final String id;
    private final float dp = getResources().getDisplayMetrics().density;
    private final Paint black = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float x, y, r;
    private double level = .6;
    private boolean plug, demo, placed;
    private long burst = -100_000;

    LensView(Context c, String id, int ink, int accent) { super(c, id, ink, accent); this.id = id; setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
    /** dx, dy and dr are in half dps. */
    void place(Rect hole, int dx, int dy, int dr) {
        placed = hole != null;
        if (placed) {
            int b = Math.round(BOX * dp);
            android.widget.FrameLayout.LayoutParams l = new android.widget.FrameLayout.LayoutParams(b, b, android.view.Gravity.TOP | android.view.Gravity.LEFT);
            x = hole.exactCenterX() + dx * dp / 2; y = hole.exactCenterY() + dy * dp / 2; r = Math.max(4, hole.width() / 2f / dp + dr / 2f);
            l.leftMargin = Math.round(x - b / 2f); l.topMargin = Math.round(y - b / 2f);
            x -= l.leftMargin; y -= l.topMargin;
            setLayoutParams(l);
        }
        invalidate();
    }
    void set(double v, boolean plug) { level = v; this.plug = plug; invalidate(); }
    void burst() { burst = SystemClock.uptimeMillis(); wake(); }
    void demo() { demo = loop = true; black.setColor(0xFF000000); }
    @Override protected boolean busy() { return SystemClock.uptimeMillis() - burst < 2200; }
    @Override protected void draw(Canvas c, Pen p, double t) {
        if (!placed && !demo) return;
        c.save();
        if (demo) { c.translate(getWidth() / 2f, getHeight() / 2f); c.scale(.86f, .86f); } else c.translate(x, y);
        c.scale(dp, dp);
        Lens.draw(id, p, t, demo ? 10 : r, demo ? .64 : level, plug, (SystemClock.uptimeMillis() - burst) / 1000d);
        if (demo) c.drawCircle(0, 0, 10, black);
        c.restore();
    }
}
