package com.kcs.screed;

import android.view.MotionEvent;
import android.view.View;
import android.view.animation.Interpolator;

/** The springs used across the launcher. */
final class Motion {
    /** 0 none, 1 gentle, 2 bouncy. */
    static int level = 2;
    static final Interpolator SOFT = x -> 1 - (float) Math.pow(1 - x, 3.2);
    /** Passes its mark by about a tenth, then comes back. */
    static final Interpolator BOUNCE = spring(.6, 11);
    /** For large surfaces: barely passes it. */
    static final Interpolator SETTLE = spring(.8, 10);

    private static Interpolator spring(double damp, double w) {
        double d = w * Math.sqrt(1 - damp * damp);
        return x -> x >= 1 ? 1 : (float) (1 - Math.exp(-damp * w * x) * (Math.cos(d * x) + damp * w / d * Math.sin(d * x)));
    }
    /** The view gives a little under the finger and springs back. */
    static void press(View v) {
        v.setOnTouchListener((x, e) -> {
            int a = e.getActionMasked();
            if (level == 0) return false;
            if (a == MotionEvent.ACTION_DOWN) scale(x, .965f, 110, SOFT);
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) scale(x, 1, level > 1 ? 380 : 180, level > 1 ? BOUNCE : SOFT);
            return false;
        });
    }
    private static void scale(View v, float s, int ms, Interpolator i) {
        v.setPivotX(v.getWidth() * .3f);
        v.setPivotY(v.getHeight() / 2f);
        v.animate().scaleX(s).scaleY(s).setStartDelay(0).setDuration(ms).setInterpolator(i).start();
    }
    private Motion() {}
}
