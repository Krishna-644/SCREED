package com.kcs.screed;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * Touch feedback. Talks to the motor directly, because ColorOS and some custom ROMs mute or
 * ignore View.performHapticFeedback.
 */
final class Buzz {
    private static final int[] MS = {0, 9, 16, 28}, AMP = {0, 70, 150, 255};
    private final Vibrator v;
    private final Store s;
    private long last;

    Buzz(Context c, Store s) {
        v = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        this.s = s;
    }

    /** 0 off, 1 soft, 2 medium, 3 strong. */
    int level() { return s.num("buzz", 2); }

    /** One letter passing under the thumb. */
    void tick() {
        long now = android.os.SystemClock.uptimeMillis();
        if (now - last < 22) return;
        last = now;
        play(level());
    }
    /** Opening an app, picking something. */
    void tap() { play(level()); }
    /** Long press, swipe that has taken hold. */
    void thud() { play(level() == 0 ? 0 : Math.min(3, level() + 1)); }

    private void play(int n) {
        if (n == 0 || v == null || !v.hasVibrator()) return;
        try {
            VibrationEffect e;
            if (v.hasAmplitudeControl()) e = VibrationEffect.createOneShot(MS[n], AMP[n]);
            else if (Build.VERSION.SDK_INT >= 29) e = VibrationEffect.createPredefined(
                    n == 1 ? VibrationEffect.EFFECT_TICK : n == 2 ? VibrationEffect.EFFECT_CLICK : VibrationEffect.EFFECT_HEAVY_CLICK);
            else e = VibrationEffect.createOneShot(MS[n], VibrationEffect.DEFAULT_AMPLITUDE);
            v.vibrate(e);
        } catch (RuntimeException ignored) { /* some ROMs throw when haptics are locked down */ }
    }
}
