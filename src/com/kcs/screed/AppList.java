package com.kcs.screed;

import android.content.Context;
import android.os.SystemClock;
import android.provider.Settings;
import android.widget.ListView;

/** The A to Z list. Glides to a letter on a spring instead of jumping there. */
final class AppList extends ListView {
    /** Where each row starts, in pixels from the first one. */
    int[] tops = new int[0];
    private double goal, speed;
    private long last;
    private boolean going;
    private final Runnable step = this::step;

    AppList(Context c) { super(c); }

    private int at() {
        int f = getFirstVisiblePosition();
        return getChildCount() == 0 || f >= tops.length ? 0 : tops[f] - (getChildAt(0).getTop() - getPaddingTop());
    }
    void to(int row) {
        if (row >= tops.length) return;
        if (Settings.Global.getFloat(getContext().getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1) == 0) { setSelectionFromTop(row, 0); return; }
        goal = tops[row];
        double gap = goal - at(), far = getHeight() * .9;
        if (Math.abs(gap) > far) { // skip the long middle part, then glide the rest
            int near = (int) Math.round(goal - Math.signum(gap) * far), r = 0;
            while (r < tops.length - 1 && tops[r + 1] <= near) r++;
            setSelectionFromTop(r, tops[r] - near);
            layoutChildren();
        }
        if (!going) { going = true; speed = 0; last = SystemClock.uptimeMillis(); postOnAnimation(step); }
    }
    void stop() { going = false; speed = 0; removeCallbacks(step); }
    private void step() {
        if (!going) return;
        long now = SystemClock.uptimeMillis();
        double dt = Math.min(.032, (now - last) / 1000d), x = at(), w = 21, z = Motion.level > 1 ? .78 : 1;
        last = now;
        double nx = x;
        for (int i = 0; i < 4; i++) { speed += (w * w * (goal - nx) - 2 * z * w * speed) * dt / 4; nx += speed * dt / 4; }
        int d = (int) Math.round(nx - x);
        if (Math.abs(goal - x) < 1.5 && Math.abs(speed) < 40) { scrollListBy((int) Math.round(goal - x)); going = false; return; }
        if (d != 0) { if (!canScrollList(d)) { going = false; return; } scrollListBy(d); }
        postOnAnimation(step);
    }
    @Override protected void onDetachedFromWindow() { stop(); super.onDetachedFromWindow(); }
}
