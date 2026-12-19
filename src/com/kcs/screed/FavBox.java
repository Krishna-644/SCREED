package com.kcs.screed;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Stacks the home apps and shrinks the rows when space is short. */
final class FavBox extends ViewGroup {
    private final int max;
    private final float where;
    private int rh;
    /** where: 0 rows start at the top, .5 middle, 1 bottom. */
    FavBox(Context c, int max, float where) { super(c); this.max = max; this.where = where; }
    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws), h = MeasureSpec.getSize(hs), n = Math.max(1, getChildCount());
        rh = Math.min(max, h / n);
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(rh, MeasureSpec.EXACTLY));
        setMeasuredDimension(w, h);
    }
    @Override protected void onLayout(boolean c, int l, int t, int r, int b) {
        int y = Math.round((b - t - rh * getChildCount()) * where);
        for (int i = 0; i < getChildCount(); i++, y += rh) { View v = getChildAt(i); v.layout(0, y, r - l, y + rh); }
    }
}
