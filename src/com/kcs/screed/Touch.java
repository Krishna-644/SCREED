package com.kcs.screed;

import android.content.Context;
import android.view.MotionEvent;
import android.widget.FrameLayout;

/** Watches the whole home area for swipes, and lets taps and list scrolling through untouched. */
final class Touch extends FrameLayout {
    /** Directions: R right, L left, U up, D down, Q sideways along the bottom. Return true when the swipe was used. */
    interface Listener { boolean swipe(char dir, float x, float y); }
    Listener cb;
    Runnable down;
    /** Height of the band at the very bottom, over and just above the navigation bar, where a sideways swipe means the last app. */
    int strip;
    private float x0, y0;
    private boolean used, live;
    private final float dp = getResources().getDisplayMetrics().density;

    Touch(Context c) { super(c); }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) { x0 = e.getX(); y0 = e.getY(); used = false; live = true; if (down != null) down.run(); }
        else if (a == MotionEvent.ACTION_POINTER_DOWN) live = false;
        else if (a == MotionEvent.ACTION_MOVE && live && !used) {
            float dx = e.getX() - x0, dy = e.getY() - y0;
            char d = y0 > getHeight() - strip && Math.abs(dx) > 34 * dp && Math.abs(dx) > 1.4f * Math.abs(dy) ? 'Q' : -dx > 46 * dp && -dx > 1.6f * Math.abs(dy) ? 'L' : dx > 46 * dp && dx > 1.6f * Math.abs(dy) ? 'R' : -dy > 54 * dp && -dy > 1.4f * Math.abs(dx) ? 'U' : dy > 54 * dp && dy > 1.4f * Math.abs(dx) ? 'D' : 0;
            if (d != 0 && cb.swipe(d, x0, y0)) {
                used = true;
                MotionEvent c = MotionEvent.obtain(e);
                c.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(c);
                c.recycle();
            }
        }
        if (used) return true;
        super.dispatchTouchEvent(e);
        return true;
    }
}
