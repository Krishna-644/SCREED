package com.kcs.screed;

import android.graphics.Path;

/** A pen that only collects an outline. */
final class AndroidPen extends Pen {
    private final Path path;
    AndroidPen(Path p) { path = p; }
    @Override protected void M(double x, double y) { path.moveTo((float) x, (float) y); }
    @Override protected void L(double x, double y) { path.lineTo((float) x, (float) y); }
    @Override protected void C(double a, double b, double c, double d, double x, double y) { path.cubicTo((float) a, (float) b, (float) c, (float) d, (float) x, (float) y); }
    @Override protected void Z() { path.close(); }
    @Override void ink(double alpha, double width, boolean accent) { }
    @Override void fill(double alpha, boolean accent) { }
    @Override Pen wipe() { return this; }
}
