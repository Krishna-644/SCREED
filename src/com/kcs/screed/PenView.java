package com.kcs.screed;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import java.util.HashMap;
import java.util.Map;

/**
 * A view that plays a drawing made with a Pen, at about 30 frames a second and only while it can be seen.
 * Unless set to play all the time, it eases to a stop after ten seconds and then costs nothing.
 */
abstract class PenView extends View {
    static boolean always;
    private static final Map<String, Double> CLOCKS = new HashMap<>(); // so a redraw carries on where it was
    private static final long PLAY = 10_000;
    private final Pen pen;
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG), clear = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final String id;
    private Canvas to;
    private double t;
    private long last, woke;
    private boolean shown, queued;
    protected boolean loop;
    protected double speed = 1;

    PenView(Context c, String id, int ink, int accent) {
        super(c);
        this.id = getClass().getSimpleName() + id;
        Double k = CLOCKS.get(this.id);
        t = k != null ? k : 3;
        stroke.setStrokeJoin(Paint.Join.ROUND);
        stroke.setStrokeCap(cap());
        clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        pen = new Pen() {
            @Override protected void M(double x, double y) { path.moveTo((float) x, (float) y); }
            @Override protected void L(double x, double y) { path.lineTo((float) x, (float) y); }
            @Override protected void C(double a, double b, double c, double d, double x, double y) { path.cubicTo((float) a, (float) b, (float) c, (float) d, (float) x, (float) y); }
            @Override protected void Z() { path.close(); }
            private void paint(Paint.Style s, double al, boolean hue) {
                if (al > .004) { stroke.setStyle(s); stroke.setColor(Look.alpha(hue ? accent : ink, Math.min(1, al))); to.drawPath(path, stroke); }
                path.rewind();
            }
            @Override void ink(double al, double w, boolean hue) { stroke.setStrokeWidth((float) w * weight()); paint(Paint.Style.STROKE, al, hue); }
            @Override void fill(double al, boolean hue) { paint(Paint.Style.FILL, al, hue); }
            @Override Pen wipe() { to.drawPath(path, clear); return this; }
        };
    }
    protected Paint.Cap cap() { return Paint.Cap.ROUND; }
    protected float weight() { return 1; }
    /* All drawings share one beat, so three of them cost one screen refresh and not three. */
    private static final java.util.ArrayList<PenView> PLAYING = new java.util.ArrayList<>();
    private static final android.os.Handler BEAT = new android.os.Handler(android.os.Looper.getMainLooper());
    private static void next(PenView v) {
        if (PLAYING.isEmpty()) BEAT.postDelayed(PenView::beat, 32);
        PLAYING.add(v);
    }
    private static void beat() {
        PenView[] all = PLAYING.toArray(new PenView[0]);
        PLAYING.clear();
        for (PenView v : all) v.invalidate();
    }
    /** Draws at time t, in seconds. */
    protected abstract void draw(Canvas c, Pen p, double t);
    /** Things that must finish even when the ten seconds are up. */
    protected boolean busy() { return false; }

    /** Plays again from where it stopped. */
    void wake() {
        long now = SystemClock.uptimeMillis();
        if (now - woke > PLAY || woke == 0) last = now;
        // a touch while playing only extends it, so there is no second ease-in
        woke = now - woke < PLAY ? Math.max(woke, now - 600) : now;
        if (shown && !queued) invalidate();
    }
    private boolean calm() {
        return ((PowerManager) getContext().getSystemService(Context.POWER_SERVICE)).isPowerSaveMode()
                || Settings.Global.getFloat(getContext().getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1) == 0;
    }
    @Override public void onVisibilityAggregated(boolean v) {
        super.onVisibilityAggregated(v);
        shown = v && !calm();
        if (shown) { woke = 0; wake(); }
    }
    @Override protected void onDraw(Canvas c) {
        queued = false;
        long now = SystemClock.uptimeMillis(), on = now - woke;
        double rate = loop || always ? 1 : Math.min(1, Math.min((on + 120) / 600d, (PLAY - on) / 1500d));
        if (!shown) rate = 0;
        if (rate > 0) t += Math.min(.1, (now - last) / 1000d) * rate * speed;
        last = now;
        CLOCKS.put(id, t);
        to = c;
        draw(c, pen, t);
        if (shown && (rate > 0 || busy())) { queued = true; next(this); }
    }
}
