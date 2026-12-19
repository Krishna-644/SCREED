package com.kcs.screed;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Collections;
import java.util.List;

/** The letter edge. Letters bow out of the way of the thumb. First entry is home (*), last is settings (.). */
final class Rail extends View {
    interface Listener { void pick(String key); void done(String key); }
    private final int ink, accent;
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG), pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private final boolean right;
    private final Listener cb;
    private List<String> keys = Collections.emptyList();
    private float step, top, y, bow;
    private int cur = -1;
    private ValueAnimator anim;

    Rail(Context c, int ink, int accent, Typeface tf, boolean right, float textPx, Listener cb) {
        super(c);
        this.cb = cb;
        this.ink = ink;
        this.accent = accent;
        this.right = right;
        dp = getResources().getDisplayMetrics().density;
        text.setColor(ink);
        text.setTypeface(tf);
        text.setTextSize(textPx);
        text.setTextAlign(Paint.Align.CENTER);
        pen.setColor(ink);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(1.6f);
        setContentDescription("Letters");
    }
    void keys(List<String> k) { keys = k; measureKeys(); invalidate(); }
    private void measureKeys() {
        if (keys.isEmpty() || getHeight() == 0) return;
        step = Math.min(23 * dp, getHeight() * .9f / keys.size());
        top = getHeight() - step * keys.size() - 8 * dp;
        top = Math.min(top, getHeight() * .55f - step * keys.size() / 2);
        top = Math.max(top, 4 * dp);
    }
    @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
        measureKeys();
        // keep the system back swipe off the letters
        if (Build.VERSION.SDK_INT >= 29) setSystemGestureExclusionRects(Collections.singletonList(new Rect(edge(0), 0, edge(1), b - t)));
    }
    private int edge(int i) { int w = Math.round(64 * dp); return right ? getWidth() - (i == 0 ? w : 0) : (i == 0 ? 0 : w); }

    @Override protected void onDraw(Canvas c) {
        float x = right ? getWidth() - 30 * dp : 30 * dp, base = -(text.ascent() + text.descent()) / 2, s = text.getTextSize();
        for (int i = 0; i < keys.size(); i++) {
            float cy = top + (i + .5f) * step, d = (cy - y) / (46 * dp), w = bow * (float) Math.exp(-d * d / 2), seen = Math.max(0, Math.min(1, w));
            c.save();
            c.translate(x + (right ? -1 : 1) * 66 * dp * w, cy);
            c.scale(1 + .5f * w, 1 + .5f * w);
            String k = keys.get(i);
            int col = mix(ink, accent, seen);
            text.setColor(col);
            pen.setColor(col);
            if (k.equals("*") || k.equals(".")) {
                float g = s * 1.05f / 24;
                c.translate(-12 * g, -12 * g);
                c.scale(g, g);
                c.drawPath(Icons.path(k.equals("*") ? "star" : "gear"), pen);
            } else c.drawText(k, 0, base, text);
            c.restore();
        }
    }
    private static int mix(int a, int b, float t) {
        int o = 0;
        for (int s = 24; s >= 0; s -= 8) o |= Math.round((a >>> s & 255) * (1 - t) + (b >>> s & 255) * t) << s;
        return o;
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (right ? e.getX() < edge(0) : e.getX() > edge(1)) return false;
                if (e.getY() < top - 56 * dp || e.getY() > top + step * keys.size() + 56 * dp) return false;
                cur = -1;
                y = e.getY();
                ease(1);
                // fall through
            case MotionEvent.ACTION_MOVE:
                y = e.getY();
                select(Math.max(0, Math.min(keys.size() - 1, (int) Math.floor((y - top) / step))));
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                ease(0);
                if (cur >= 0) cb.done(keys.get(cur));
                return true;
            case MotionEvent.ACTION_CANCEL:
                ease(0);
                return true;
            default: return true;
        }
    }
    private void select(int i) { if (i == cur || keys.isEmpty()) return; cur = i; cb.pick(keys.get(i)); }
    private void ease(float to) {
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(bow, to);
        anim.setDuration(to > 0 ? 160 : 420);
        if (Motion.level > 0) anim.setInterpolator(to > 0 ? Motion.SOFT : Motion.BOUNCE);
        anim.addUpdateListener(a -> { bow = (float) a.getAnimatedValue(); invalidate(); });
        anim.start();
    }
    /* TalkBack: swipe up and down steps through the letters */
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo n) {
        super.onInitializeAccessibilityNodeInfo(n);
        n.setClassName("android.widget.SeekBar");
        n.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        n.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int a, android.os.Bundle b) {
        int d = a == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 1 : a == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD ? -1 : 0;
        if (d == 0) return super.performAccessibilityAction(a, b);
        select(Math.max(0, Math.min(keys.size() - 1, cur + d)));
        announceForAccessibility(keys.get(cur).equals("*") ? "Home" : keys.get(cur).equals(".") ? "Settings" : keys.get(cur));
        return true;
    }
}
