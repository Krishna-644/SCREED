package com.kcs.screed;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

/** A thick rounded slider with a bar handle. Colours along the track are optional. */
final class Slide extends View {
    interface Listener { void at(float v, boolean done); }
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Look k;
    private final float dp;
    private final Listener cb;
    private int[] track;
    private float v;

    Slide(Context c, Look k, float v, Listener cb) {
        super(c);
        this.k = k; this.v = v; this.cb = cb;
        dp = getResources().getDisplayMetrics().density;
    }
    void track(int[] colours) { track = colours; invalidate(); }
    private float x() { return 8 * dp + v * (getWidth() - 16 * dp); }
    @Override protected void onDraw(Canvas c) {
        float x = x(), m = getHeight() / 2f, h = 9 * dp, g = 6 * dp;
        if (track != null) p.setShader(new LinearGradient(0, 0, getWidth(), 0, track, null, Shader.TileMode.CLAMP));
        p.setColor(k.primary);
        if (x - g > h) c.drawRoundRect(0, m - h, x - g, m + h, h, h, p);
        if (track == null) p.setColor(k.tint);
        if (x + g < getWidth() - h) c.drawRoundRect(x + g, m - h, getWidth(), m + h, h, h, p);
        p.setShader(null);
        p.setColor(k.primary);
        c.drawRoundRect(x - 2 * dp, m - 20 * dp, x + 2 * dp, m + 20 * dp, 2 * dp, 2 * dp, p);
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
        v = Math.max(0, Math.min(1, (e.getX() - 8 * dp) / (getWidth() - 16 * dp)));
        invalidate();
        if (a != MotionEvent.ACTION_CANCEL) cb.at(v, a == MotionEvent.ACTION_UP);
        return true;
    }
}
