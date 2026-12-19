package com.kcs.screed;

import android.content.Context;
import android.graphics.Canvas;

/** The battery drawing on home. */
final class CellView extends PenView {
    private final String id;
    private double level = -1;
    private boolean plug, demo;
    CellView(Context c, String id, int ink, int accent) { super(c, id, ink, accent); this.id = id; }
    void set(double v, boolean plug) {
        if (v == level && plug == this.plug) return;
        boolean change = plug != this.plug;
        level = v; this.plug = plug;
        setContentDescription("Battery " + Math.round(v * 100) + " percent" + (plug ? ", charging" : ""));
        if (change) { requestLayout(); wake(); } else invalidate();
    }
    @Override protected void onMeasure(int w, int h) {
        if (MeasureSpec.getMode(w) == MeasureSpec.EXACTLY) { super.onMeasure(w, h); return; }
        int y = MeasureSpec.getSize(h);
        setMeasuredDimension(Math.round(Cells.width(id, plug) * y / 36f), y);
    }
    /** In settings: runs down from full, then charges. */
    void demo() { demo = loop = true; }
    @Override protected void draw(Canvas c, Pen p, double t) {
        float k = getHeight() / 36f;
        double v = level < 0 ? .6 : level;
        boolean on = plug;
        c.save();
        if (demo) { double q = t % 9; on = q > 7; v = on ? .08 + (q - 7) / 2 * .5 : 1 - q / 7 * .95; c.translate((getWidth() - 56 * k) / 2, (getHeight() - 36 * k) / 2); }
        else c.translate(0, (getHeight() - 36 * k) / 2);
        c.scale(k, k);
        Cells.draw(id, p, t, v, on);
        c.restore();
    }
}
