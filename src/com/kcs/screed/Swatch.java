package com.kcs.screed;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** One colour choice, shown as the three tones it will produce. */
final class Swatch extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Main m;
    private final boolean on;
    private Look k;
    Swatch(Main m, int seed, boolean on) { super((Context) m); this.m = m; this.on = on; seed(seed); }
    void seed(int seed) { k = new Look(seed, m.look.dark, false); invalidate(); }
    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), g = m.px(on ? 7 : 3), r = w / 2 - g;
        if (on) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(m.px(2.5f)); p.setColor(m.look.primary); c.drawCircle(w / 2, w / 2, w / 2 - m.px(2), p); p.setStyle(Paint.Style.FILL); }
        p.setColor(k.primary);
        c.drawArc(g, g, g + 2 * r, g + 2 * r, 180, 180, true, p);
        p.setColor(k.tint);
        c.drawArc(g, g, g + 2 * r, g + 2 * r, 90, 90, true, p);
        p.setColor(k.mono ? k.onSoft : k.onSoftTint & 0xFFFFFF | 0xB0000000);
        c.drawArc(g, g, g + 2 * r, g + 2 * r, 0, 90, true, p);
    }
}
