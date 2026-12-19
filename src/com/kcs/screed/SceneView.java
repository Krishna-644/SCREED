package com.kcs.screed;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

/** One of the line scenes. */
final class SceneView extends PenView {
    private final String id;
    SceneView(Context c, String id, int ink, int accent, double speed) { super(c, id, ink, accent); this.id = id; this.speed = speed; }
    SceneView loop() { loop = true; return this; }
    @Override protected Paint.Cap cap() { return Paint.Cap.BUTT; }
    @Override protected float weight() { return .85f; }
    @Override protected void draw(Canvas c, Pen p, double t) {
        float k = Math.min(getWidth() / 200f, getHeight() / 150f);
        int s = c.saveLayer(0, 0, getWidth(), getHeight(), null);
        c.translate((getWidth() - 200 * k) / 2, (getHeight() - 150 * k) / 2);
        c.scale(k, k);
        Scenes.draw(id, p, t);
        c.restoreToCount(s);
    }
}
