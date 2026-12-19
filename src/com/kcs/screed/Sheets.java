package com.kcs.screed;

import android.app.WallpaperManager;
import android.content.Intent;
import android.content.pm.LauncherApps;
import android.content.pm.ShortcutInfo;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.view.ViewTreeObserver;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/** Everything that slides up: app options, search, and the settings pages. Rounded, tonal, grouped cards. */
final class Sheets {
    private static final int FILL = Main.FILL, WRAP = Main.WRAP;
    private final Main m;
    private FrameLayout veil;
    private ScrollView scroll;
    private LinearLayout panel;
    private Runnable page, parent; // what is open, and where Back goes
    private LinearLayout group;

    Sheets(Main m) { this.m = m; }

    /* ---------- frame ---------- */

    void attach(FrameLayout root) {
        if (scroll != null && page != null) keep = scroll.getScrollY();
        landing = null;
        veil = new FrameLayout(m);
        veil.setBackgroundColor(m.look.dark ? 0x73000000 : 0x3D000000);
        veil.setVisibility(View.GONE);
        veil.setOnClickListener(v -> close());
        scroll = new ScrollView(m);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClickable(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        GradientDrawable g = new GradientDrawable();
        float r = m.px(28);
        g.setColor(m.look.dark ? m.look.card : m.look.surface);
        g.setCornerRadii(new float[] {r, r, r, r, 0, 0, 0, 0});
        scroll.setBackground(g);
        scroll.setClipToOutline(true);
        panel = new LinearLayout(m);
        panel.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(panel, FILL, WRAP);
        veil.addView(scroll, new FrameLayout.LayoutParams(FILL, WRAP, Gravity.BOTTOM));
        root.addView(veil, FILL, FILL);
    }
    void pad() {
        if (panel == null) return;
        panel.setPadding(m.px(18), m.px(10), m.px(18), m.px(18) + m.insBottom);
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) scroll.getLayoutParams();
        p.topMargin = m.insTop + m.px(m.getResources().getDisplayMetrics().heightPixels / m.dp * .12f);
        p.bottomMargin = Math.max(0, m.insIme - m.insBottom);
        scroll.requestLayout();
    }
    private boolean isOpen() { return veil != null && veil.getVisibility() == View.VISIBLE; }
    boolean back() {
        if (!isOpen()) return false;
        if (parent != null) parent.run(); else close();
        return true;
    }
    void close() {
        if (!isOpen()) return;
        ((InputMethodManager) m.getSystemService(Main.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(m.root.getWindowToken(), 0);
        veil.setVisibility(View.GONE);
        panel.removeAllViews();
        page = parent = null;
        trail.clear();
        landing = null;
        Suggest.stop();
    }
    private int keep;
    /** After a rebuild: put the same page back without animating it in again. */
    void restore() {
        if (page == null) return;
        int y = keep;
        veil.setVisibility(View.VISIBLE);
        page.run();
        land(y);
    }
    private void apply() { m.rebuild(); }

    /** The pages gone through to get here, and how far down each was. Going back lands where you left. */
    private final List<String> trail = new ArrayList<>();
    private final Map<String, Integer> places = new HashMap<>();
    private Integer landing;
    /** Scrolls before the next frame is drawn, so the page never flashes at the top first. */
    private void land(int y) {
        boolean waiting = landing != null;
        landing = y;
        if (waiting) return;
        ScrollView v = scroll;
        v.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                v.getViewTreeObserver().removeOnPreDrawListener(this);
                Integer to = landing;
                landing = null;
                if (to != null && v == scroll && v.getScrollY() != to) v.scrollTo(0, to);
                return true;
            }
        });
    }

    /** Starts a page. up is null for a top-level sheet. */
    private void start(String title, Runnable self, Runnable up) {
        String name = title == null ? "" : title;
        if (isOpen() && !trail.isEmpty() && landing == null) places.put(trail.get(trail.size() - 1), scroll.getScrollY());
        int been = trail.indexOf(name), y = 0;
        if (been >= 0) {
            Integer p = places.get(name);
            y = p == null ? 0 : p;
            trail.subList(been + 1, trail.size()).clear();
        } else trail.add(name);
        page = self;
        parent = up;
        panel.removeAllViews();
        group = null;
        View h = new View(m);
        h.setBackground(round(m.look.line, m.px(2)));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(m.px(34), m.px(4));
        hl.gravity = Gravity.CENTER_HORIZONTAL;
        hl.bottomMargin = m.px(title == null ? 14 : 6);
        panel.addView(h, hl);
        if (title != null) {
            LinearLayout t = new LinearLayout(m);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setMinimumHeight(m.px(56));
            if (up != null) {
                View b = button("back", "Back", up);
                LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(m.px(44), m.px(44));
                bl.rightMargin = m.px(12);
                t.addView(b, bl);
            }
            TextView v = m.text(title, 24, m.regular);
            v.setPadding(m.px(up == null ? 8 : 0), 0, 0, 0);
            t.addView(v, new LinearLayout.LayoutParams(0, WRAP, 1));
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(FILL, WRAP);
            tl.bottomMargin = m.px(8);
            panel.addView(t, tl);
        }
        land(y);
        if (isOpen()) return;
        veil.setVisibility(View.VISIBLE);
        veil.setAlpha(0);
        veil.animate().alpha(1).setDuration(150).start();
        scroll.setTranslationY(m.px(110));
        scroll.animate().translationY(0).setDuration(Motion.level > 1 ? 480 : 260).setInterpolator(Motion.level > 1 ? Motion.SETTLE : Motion.SOFT).start();
    }

    /* ---------- parts ---------- */

    static GradientDrawable round(int c, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(r); return g; }
    private RippleDrawable press(GradientDrawable g) { return new RippleDrawable(ColorStateList.valueOf(Look.alpha(m.look.primary, .18)), g, null); }
    private int cardColour() { return m.look.dark ? m.look.cardHigh : m.look.card; }

    private View button(String glyph, String name, Runnable r) {
        FrameLayout f = new FrameLayout(m);
        f.setBackground(press(round(m.look.soft, m.px(22))));
        FrameLayout.LayoutParams l = new FrameLayout.LayoutParams(m.px(20), m.px(20), Gravity.CENTER);
        f.addView(new IconView(m, "line", m.look.onSoftTint, 0).glyph(glyph), l);
        f.setContentDescription(name);
        f.setOnClickListener(v -> { m.buzz.tap(); r.run(); });
        return f;
    }
    private void label(String t) {
        endGroup();
        TextView v = m.text(t, 14, m.medium);
        v.setTextColor(m.look.primary);
        v.setPadding(m.px(8), m.px(16), 0, m.px(9));
        panel.addView(v);
    }
    private void note(String t) {
        endGroup();
        TextView v = m.text(t, 14, m.regular);
        v.setTextColor(m.look.onSoft);
        v.setLineSpacing(0, 1.25f);
        v.setPadding(m.px(8), m.px(8), m.px(8), m.px(6));
        panel.addView(v);
    }
    /** Cards in a group share one outline: big corners outside, small ones where they meet. */
    private void card(View v) {
        if (group == null) { group = new LinearLayout(m); group.setOrientation(LinearLayout.VERTICAL); panel.addView(group, FILL, WRAP); }
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(FILL, WRAP);
        if (group.getChildCount() > 0) l.topMargin = m.px(2);
        group.addView(v, l);
        corners(group);
        Motion.press(v);
    }
    private void corners(LinearLayout g) {
        for (int i = 0; i < g.getChildCount(); i++) {
            float a = m.px(i == 0 ? 22 : 5), b = m.px(i == g.getChildCount() - 1 ? 22 : 5);
            GradientDrawable d = new GradientDrawable();
            d.setColor(cardColour());
            d.setCornerRadii(new float[] {a, a, a, a, b, b, b, b});
            g.getChildAt(i).setBackground(press(d));
        }
    }
    private void endGroup() { group = null; }
    private void gap() { endGroup(); panel.addView(new View(m), FILL, m.px(12)); }

    private LinearLayout line(View icon, int size, String title, String sub) {
        LinearLayout r = new LinearLayout(m);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(m.px(sub == null ? 56 : 68));
        r.setPadding(m.px(16), m.px(8), m.px(14), m.px(8));
        if (icon != null) { LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(m.px(size), m.px(size)); l.rightMargin = m.px(16); r.addView(icon, l); }
        LinearLayout c = new LinearLayout(m);
        c.setOrientation(LinearLayout.VERTICAL);
        TextView t = m.text(title, 16.5f, m.regular);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(t);
        if (sub != null) { TextView s = m.text(sub, 13.5f, m.regular); s.setTextColor(m.look.onSoft); s.setPadding(0, m.px(4), 0, 0); s.setMaxLines(2); s.setEllipsize(TextUtils.TruncateAt.END); c.addView(s); }
        r.addView(c, new LinearLayout.LayoutParams(0, WRAP, 1));
        return r;
    }
    private void item(String glyph, String title, String sub, Runnable r) {
        LinearLayout l = line(new IconView(m, "line", m.look.primary, 0).glyph(glyph), 24, title, sub);
        l.setOnClickListener(v -> { m.buzz.tap(); r.run(); });
        card(l);
    }
    private void open(String glyph, String title, String sub, Runnable r) {
        LinearLayout l = line(new IconView(m, "disc", m.look.onTint, m.look.tint).glyph(glyph), 42, title, sub);
        l.setOnClickListener(v -> { m.buzz.tap(); keep = 0; r.run(); });
        card(l);
    }
    /** Connected buttons. options are "value:Label". */
    private void choose(String name, String key, String def, boolean number, String... options) {
        if (name != null) label(name); else endGroup();
        LinearLayout r = new LinearLayout(m);
        String now = number ? String.valueOf(m.s.num(key, Integer.parseInt(def))) : m.s.get(key, def);
        for (int i = 0; i < options.length; i++) {
            String o = options[i], v = o.substring(0, o.indexOf(':')), t = o.substring(o.indexOf(':') + 1);
            boolean on = v.equals(now);
            TextView b = m.text(t, 14.5f, m.medium);
            b.setGravity(Gravity.CENTER);
            b.setSingleLine();
            b.setTextColor(on ? m.look.onPrimary : m.look.onSoftTint);
            float big = m.px(24), a = on || i == 0 ? big : m.px(7), z = on || i == options.length - 1 ? big : m.px(7);
            GradientDrawable g = new GradientDrawable();
            g.setColor(on ? m.look.primary : m.look.soft);
            g.setCornerRadii(new float[] {a, a, z, z, z, z, a, a});
            b.setBackground(press(g));
            b.setContentDescription((name == null ? "" : name + ", ") + t + (on ? ", selected" : ""));
            b.setOnClickListener(x -> { if (number) m.s.num(key, Integer.parseInt(v), true); else m.s.set(key, v); m.buzz.thud(); if (key.equals("art")) m.apps.load(null); apply(); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, m.px(48), 1);
            if (i > 0) p.leftMargin = m.px(3);
            r.addView(b, p);
        }
        panel.addView(r, FILL, WRAP);
    }
    /** A label with a reset button beside it, which is only there when there is something to undo. */
    private void label(String t, boolean changed, Runnable reset) {
        label(t);
        if (!changed) return;
        TextView v = (TextView) panel.getChildAt(panel.getChildCount() - 1);
        panel.removeView(v);
        LinearLayout r = new LinearLayout(m);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(v, new LinearLayout.LayoutParams(0, WRAP, 1));
        LinearLayout b = new LinearLayout(m);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setBackground(press(round(m.look.soft, m.px(18))));
        b.setPadding(m.px(12), 0, m.px(14), 0);
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(m.px(16), m.px(16));
        il.rightMargin = m.px(7);
        b.addView(new IconView(m, "line", m.look.onSoftTint, 0).glyph("undo"), il);
        TextView x = m.text("Reset", 13.5f, m.medium);
        x.setTextColor(m.look.onSoftTint);
        b.addView(x);
        b.setContentDescription("Reset " + t);
        b.setOnClickListener(q -> { m.buzz.thud(); reset.run(); });
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(WRAP, m.px(36));
        r.setBaselineAligned(false);
        r.addView(b, bl);
        v.setPadding(m.px(8), 0, 0, 0);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(FILL, m.px(36));
        rl.topMargin = m.px(8);
        rl.bottomMargin = m.px(5);
        panel.addView(r, rl);
    }
    private void slider(String name, String key, int def, int lo, int hi) {
        label(name, m.s.num(key, def) != def, () -> { m.s.remove(key); apply(); });
        panel.addView(new Slide(m, m.look, (m.s.num(key, def) - lo) / (float) (hi - lo), (v, done) -> {
            if (!done) return;
            m.s.num(key, Math.round(lo + v * (hi - lo)), true);
            m.buzz.tap();
            apply();
        }), FILL, m.px(48));
    }

    /* ---------- app options ---------- */

    void app(App a) {
        start(a.label, null, null);
        List<ShortcutInfo> sh = shortcuts(a);
        for (ShortcutInfo i : sh) item("bolt", String.valueOf(i.getShortLabel()), null, () -> {
            try { m.apps.la.startShortcut(i, null, null); close(); } catch (RuntimeException e) { m.say("That shortcut is not available"); }
        });
        if (!sh.isEmpty()) gap();
        List<String> f = m.s.list("favs");
        boolean on = f.contains(a.key);
        item(on ? "minus" : "plus", on ? "Remove from home" : "Add to home", null, () -> {
            if (on) f.remove(a.key); else if (f.size() >= 12) { m.say("Home holds 12 apps. Remove one first."); return; } else f.add(a.key);
            m.s.list("favs", f); close(); m.fill();
        });
        item("rows", "Edit home apps", null, () -> homeApps(null));
        gap();
        item("pen", "Rename", null, () -> rename(a));
        item("dots", "Change icon", null, () -> pickIcon(a));
        item("eye", "Hide app", null, () -> { List<String> h = m.s.list("hidden"); h.add(a.key); m.s.list("hidden", h); close(); m.fill(); m.say("Hidden. Bring it back in settings."); });
        gap();
        item("info", "App info", null, () -> { try { m.apps.la.startAppDetailsActivity(a.cn, a.user, null, null); close(); } catch (RuntimeException e) { m.say("App info is not available"); } });
        item("bin", "Uninstall", null, () -> { m.go(new Intent(Intent.ACTION_DELETE, Uri.fromParts("package", a.pkg(), null)).putExtra(Intent.EXTRA_USER, a.user), "This app can't be removed"); close(); });
    }
    private List<ShortcutInfo> shortcuts(App a) {
        try {
            if (!m.apps.la.hasShortcutHostPermission()) return Collections.emptyList();
            LauncherApps.ShortcutQuery q = new LauncherApps.ShortcutQuery().setPackage(a.pkg()).setActivity(a.cn)
                    .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC | LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST);
            List<ShortcutInfo> l = m.apps.la.getShortcuts(q, a.user), o = new ArrayList<>();
            if (l != null) for (ShortcutInfo i : l) if (i.isEnabled() && i.getShortLabel() != null && o.size() < 4) o.add(i);
            return o;
        } catch (RuntimeException e) { return Collections.emptyList(); }
    }
    private EditText field(String hint) {
        endGroup();
        EditText e = new EditText(m);
        e.setTextColor(m.look.on);
        e.setHintTextColor(m.look.onSoft);
        e.setHint(hint);
        e.setTextSize(18);
        e.setTypeface(m.regular);
        e.setSingleLine();
        e.setBackground(round(cardColour(), m.px(28)));
        e.setPadding(m.px(22), 0, m.px(22), 0);
        e.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        panel.addView(e, FILL, m.px(56));
        e.requestFocus();
        e.postDelayed(() -> ((InputMethodManager) m.getSystemService(Main.INPUT_METHOD_SERVICE)).showSoftInput(e, InputMethodManager.SHOW_IMPLICIT), 80);
        return e;
    }
    private void rename(App a) {
        start("Rename " + a.original, null, () -> app(a));
        EditText e = field("Name");
        e.setText(a.label);
        e.selectAll();
        Runnable ok = () -> { String v = e.getText().toString().replaceAll("[\\t\\n]", " ").trim(); if (!v.isEmpty()) m.s.set("name:" + a.key, v); close(); m.apps.load(null); };
        e.setOnEditorActionListener((v, i, k) -> { ok.run(); return true; });
        gap();
        item("check", "Save", null, ok);
        item("back", "Use the original name", null, () -> { m.s.remove("name:" + a.key); close(); m.apps.load(null); });
    }
    private void pickIcon(App a) {
        start("Icon for " + a.label, null, () -> app(a));
        item("bolt", "Automatic", null, () -> { m.s.remove("icon:" + a.key); close(); m.apps.load(null); });
        item("pen", "The app's own, as a line", null, () -> { m.s.set("icon:" + a.key, "own"); close(); m.apps.load(null); });
        gap();
        Object[] keys = Glyphs.ALL.keySet().toArray();
        tiles(6, keys.length, i -> {
            String k = (String) keys[i];
            FrameLayout f = new FrameLayout(m);
            f.addView(new IconView(m, "line", m.look.primary, 0).glyph(k), new FrameLayout.LayoutParams(m.px(26), m.px(26), Gravity.CENTER));
            f.setContentDescription(k);
            f.setOnClickListener(x -> { m.buzz.tap(); m.s.set("icon:" + a.key, k); close(); m.apps.load(null); });
            f.setMinimumHeight(m.px(52));
            return f;
        });
    }
    private interface Tile { View make(int i); }
    private void tiles(int cols, int n, Tile t) {
        endGroup();
        for (int i = 0; i < n; i += cols) {
            LinearLayout r = new LinearLayout(m);
            for (int j = i; j < i + cols; j++) {
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, WRAP, 1);
                l.setMargins(m.px(3), m.px(3), m.px(3), m.px(3));
                r.addView(j < n ? t.make(j) : new View(m), l);
            }
            panel.addView(r, FILL, WRAP);
        }
    }

    /* ---------- search ---------- */

    void search() {
        start(null, null, null);
        EditText e = field("Search apps");
        LinearLayout res = new LinearLayout(m);
        res.setOrientation(LinearLayout.VERTICAL);
        res.setPadding(m.px(10), m.px(8), m.px(10), 0);
        panel.addView(res, FILL, WRAP);
        List<App> hits = new ArrayList<>();
        Runnable run = () -> {
            String q = e.getText().toString().trim().toLowerCase(Locale.getDefault());
            hits.clear();
            res.removeAllViews();
            for (int pass = 0; pass < 2; pass++) for (App a : m.apps.visible()) {
                int i = a.label.toLowerCase(Locale.getDefault()).indexOf(q);
                if (hits.size() < 5 && (pass == 0 ? i == 0 : i > 0)) hits.add(a);
            }
            for (App a : hits) res.addView(m.row(a), FILL, m.px(54 * Math.max(1, m.ts)));
            if (!q.isEmpty()) {
                TextView w = m.text("Search the web for \u201C" + e.getText().toString().trim() + "\u201D", 16, m.regular);
                w.setGravity(Gravity.CENTER_VERTICAL);
                w.setTextColor(m.look.primary);
                w.setOnClickListener(x -> m.web(e.getText().toString()));
                res.addView(w, FILL, m.px(54));
            }
        };
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void afterTextChanged(Editable t) { run.run(); }
        });
        e.setOnEditorActionListener((v, i, k) -> { if (!hits.isEmpty()) m.open(hits.get(0), null); else if (e.length() > 0) m.web(e.getText().toString()); return true; });
        run.run();
    }

    /** Search Google without leaving home: recent searches, suggestions while typing, matching apps. */
    void google(String with) {
        start(null, null, null);
        EditText e = field("Search Google");
        LinearLayout res = new LinearLayout(m);
        res.setOrientation(LinearLayout.VERTICAL);
        res.setPadding(m.px(6), m.px(8), m.px(6), 0);
        res.setMinimumHeight(m.px(290)); // so the sheet keeps still while suggestions come and go
        panel.addView(res, FILL, WRAP);
        List<String> last = new ArrayList<>();
        Runnable show = () -> {
            String q = e.getText().toString().trim(), low = q.toLowerCase(Locale.getDefault());
            res.removeAllViews();
            if (q.isEmpty()) {
                List<String> old = m.s.list("recent");
                for (String k : old) res.addView(ask(e, "clock", k, ""));
                if (!old.isEmpty()) {
                    TextView c = m.text("Clear recent searches", 14.5f, m.medium);
                    c.setTextColor(m.look.primary);
                    c.setGravity(Gravity.CENTER_VERTICAL);
                    c.setPadding(m.px(8), 0, 0, 0);
                    c.setOnClickListener(v -> { m.buzz.tap(); m.s.remove("recent"); google(""); });
                    res.addView(c, FILL, m.px(48));
                }
                return;
            }
            int n = 0;
            for (App a : m.apps.visible()) if (n < 2 && low.length() > 1 && a.label.toLowerCase(Locale.getDefault()).startsWith(low)) {
                View r = m.row(a);
                r.setPadding(m.px(6), 0, 0, 0);
                res.addView(r, FILL, m.px(54 * Math.max(1, m.ts)));
                n++;
            }
            res.addView(ask(e, "lens", q, q));
            for (String k : last) if (!k.equalsIgnoreCase(q) && res.getChildCount() < 7) res.addView(ask(e, "lens", k, q));
        };
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void afterTextChanged(Editable t) {
                String q = t.toString().trim();
                // keep only what still fits until the new ones arrive
                last.removeIf(k -> !k.toLowerCase(Locale.getDefault()).startsWith(q.toLowerCase(Locale.getDefault())));
                if (q.isEmpty()) last.clear();
                show.run();
                if (m.s.get("suggest", "on").equals("on")) Suggest.ask(q, (k, l) -> { if (!e.isAttachedToWindow()) return; last.clear(); last.addAll(l); show.run(); });
            }
        });
        e.setOnEditorActionListener((v, i, k) -> { m.web(e.getText().toString()); return true; });
        e.setText(with);
        e.setSelection(with.length());
        show.run();
    }
    private View ask(EditText e, String glyph, String full, String typed) {
        LinearLayout r = new LinearLayout(m);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(press(round(0, m.px(18))));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(m.px(20), m.px(20));
        il.leftMargin = m.px(10);
        il.rightMargin = m.px(16);
        r.addView(new IconView(m, "line", m.look.onSoft, 0).glyph(glyph), il);
        android.text.SpannableString t = new android.text.SpannableString(full);
        if (!typed.isEmpty() && full.length() > typed.length() && full.toLowerCase(Locale.getDefault()).startsWith(typed.toLowerCase(Locale.getDefault())))
            t.setSpan(new android.text.style.ForegroundColorSpan(m.look.onSoft), 0, typed.length(), 0); // what is new stands out
        TextView v = m.text("", 16.5f, m.regular);
        v.setText(t);
        v.setSingleLine();
        v.setEllipsize(TextUtils.TruncateAt.END);
        r.addView(v, new LinearLayout.LayoutParams(0, WRAP, 1));
        FrameLayout up = new FrameLayout(m);
        up.addView(new IconView(m, "line", m.look.onSoft, 0).glyph("fill"), new FrameLayout.LayoutParams(m.px(18), m.px(18), Gravity.CENTER));
        up.setContentDescription("Edit " + full);
        up.setOnClickListener(x -> { m.buzz.tap(); e.setText(full + " "); e.setSelection(e.length()); });
        r.addView(up, m.px(46), m.px(48));
        r.setContentDescription("Search " + full);
        r.setOnClickListener(x -> m.web(full));
        r.setLayoutParams(new LinearLayout.LayoutParams(FILL, m.px(48)));
        return r;
    }

    /* ---------- settings ---------- */

    void settings() {
        start("Screed", this::settings, null);
        if (!m.isHome()) { open("check", "Set as home app", "Screed is not your home app yet", m::askHome); gap(); }
        int n = m.s.list("favs").size();
        open("rows", "Home apps", n == 1 ? "1 app" : n + " apps, add, remove and reorder", () -> homeApps(this::settings));
        gap();
        open("star", "Themes", "Ready-made looks", this::themes);
        open("drop", "Colours", colourName(), this::colours);
        open("hill", "Background", m.ground().equals("photo") ? "Your photo" : m.ground().equals("phone") ? "Phone wallpaper" : "Plain", this::background);
        open("wave", "Animation", sceneName(), this::animation);
        gap();
        open("cell", "Battery", cellName(), this::battery);
        open("hole", "Camera cutout", m.hole == null ? "No camera hole found" : lensName(), this::lens);
        gap();
        open("dots", "Icons and layout", "Shape, size, spacing, text", this::layout);
        open("undo", "Recent apps", m.s.get("left", "on").equals("on") ? "Swipe left on home" : "Off", this::recent);
        open("lens", "Search bar", new String[] {"Google", "Apps and web", "Off"}[Arrays.asList("google", "screed", "none").indexOf(m.s.get("bar", "google"))], this::searchBar);
        open("clock", "Clock and status bar", "Style, second clock, which apps open", this::clock);
        open("spring", "Feel", "Bounce and vibration", this::feel);
        gap();
        int h = m.s.list("hidden").size();
        if (h > 0) open("eye", "Hidden apps", h + " hidden", this::hidden);
        if ("oppo realme oneplus xiaomi redmi poco vivo iqoo honor huawei".contains(Build.MANUFACTURER.toLowerCase(Locale.ROOT)))
            open("bolt", "Keep Screed ready", "Allow auto launch and background activity, so home never opens blank", () -> m.go(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", m.getPackageName(), null)), "App info is not available"));
        open("sliders", "Phone settings", "Opens Android settings", () -> { close(); m.go(new Intent(Settings.ACTION_SETTINGS), "Settings not found"); });
    }
    private String colourName() { String c = m.s.get("colour", "wall:0"); return c.equals("ink") ? "Ink, no colour" : c.startsWith("wall") ? "From your wallpaper" : "Your own colour"; }
    private String sceneName() { String k = m.s.get("scene", "boat"); for (String[] x : Scenes.ALL) if (x[0].equals(k)) return x[1]; return "Off"; }

    /* home apps */

    void homeApps(Runnable up) {
        Runnable self = () -> homeApps(up);
        start("Home apps", self, up);
        List<String> f = m.s.list("favs");
        Runnable again = () -> { m.s.list("favs", f); m.fill(); self.run(); };
        LinearLayout g = new LinearLayout(m);
        g.setOrientation(LinearLayout.VERTICAL);
        for (String k : f) {
            App a = m.apps.find(k);
            if (a == null) continue;
            LinearLayout r = line(m.icon(a), 28, a.label, null);
            View grip = new IconView(m, "line", m.look.onSoft, 0).glyph("grip");
            grip.setPadding(0, 0, 0, 0);
            grip.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            grip.setContentDescription("Move " + a.label);
            FrameLayout gf = new FrameLayout(m);
            gf.addView(grip, new FrameLayout.LayoutParams(m.px(24), m.px(24), Gravity.CENTER));
            r.addView(gf, m.px(44), m.px(44));
            View b = button("minus", "Remove " + a.label, () -> { f.remove(k); again.run(); });
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(m.px(40), m.px(40));
            bl.leftMargin = m.px(6);
            r.addView(b, bl);
            r.setTag(k);
            drag(gf, r, g);
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(FILL, m.px(60));
            l.topMargin = g.getChildCount() > 0 ? m.px(2) : 0;
            g.addView(r, l);
        }
        corners(g);
        note(f.isEmpty() ? "Nothing on home yet. Add apps below." : "Drag the two lines to reorder. Home holds up to 12.");
        panel.addView(g, FILL, WRAP);
        label("Add apps");
        for (App a : m.apps.visible()) {
            if (f.contains(a.key)) continue;
            LinearLayout r = line(m.icon(a), 28, a.label, null);
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(m.px(22), m.px(22));
            pl.rightMargin = m.px(9);
            r.addView(new IconView(m, "line", m.look.primary, 0).glyph("plus"), pl);
            r.setContentDescription("Add " + a.label);
            r.setOnClickListener(v -> { if (f.size() >= 12) { m.say("Home holds 12 apps. Remove one first."); return; } m.buzz.tap(); f.add(a.key); again.run(); });
            card(r);
        }
    }
    private void drag(View handle, LinearLayout row, LinearLayout g) {
        float[] y0 = {0};
        boolean[] live = {false};
        handle.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    scroll.requestDisallowInterceptTouchEvent(true);
                    y0[0] = e.getRawY();
                    live[0] = true;
                    row.setElevation(m.px(6));
                    m.buzz.thud();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float d = e.getRawY() - y0[0];
                    int i = g.indexOfChild(row), step = row.getHeight() + m.px(2), to = d > step * .55f ? i + 1 : d < -step * .55f ? i - 1 : i;
                    if (to != i && to >= 0 && to < g.getChildCount()) {
                        View o = g.getChildAt(to);
                        // move the neighbour, not the row under the finger, so the touch is kept
                        g.removeViewAt(to);
                        g.addView(o, i);
                        for (int k = 0; k < g.getChildCount(); k++) ((LinearLayout.LayoutParams) g.getChildAt(k).getLayoutParams()).topMargin = k > 0 ? m.px(2) : 0;
                        y0[0] += (to - i) * step;
                        d = e.getRawY() - y0[0];
                        corners(g);
                        m.buzz.tick();
                    }
                    row.setTranslationY(d);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (!live[0]) return true; // clearing the page sends a cancel of its own
                    live[0] = false;
                    row.animate().translationY(0).setDuration(120).start();
                    row.setElevation(0);
                    List<String> n = new ArrayList<>(), all = m.s.list("favs");
                    for (int k = 0; k < g.getChildCount(); k++) n.add((String) g.getChildAt(k).getTag());
                    for (String k : all) if (!n.contains(k)) n.add(k);
                    m.s.list("favs", n);
                    m.fill();
                    return true;
                default: return true;
            }
        });
    }

    /* themes: name, mode, colour, icon shape, animation */
    private static final String[][] THEMES = {
        {"Ink", "dark", "ink", "line", "boat"}, {"Daylight", "light", "ink", "line", "kite"},
        {"Monsoon", "dark", "ff2f7f93", "disc", "rain"}, {"Sankranti", "light", "ffe07a1f", "square", "kite"},
        {"Auto stand", "black", "ffd9b400", "square", "auto"}, {"Wet brick", "dark", "ffb5472f", "line", "crane"},
        {"Jamun", "dark", "ff7a3fa0", "disc", "orbit"}, {"Harbour", "light", "ff2a5bd7", "disc", "boat"},
        {"Agarbatti", "black", "ffc9566b", "line", "smoke"}, {"Night wall", "black", "ff6f7fe0", "line", "cat"}};

    private void themes() {
        start("Themes", this::themes, this::settings);
        note("Each one sets the colours, icon shape and animation. Change any part afterwards.");
        tiles(2, THEMES.length, i -> {
            String[] t = THEMES[i];
            int seed = t[2].equals("ink") ? 0 : (int) Long.parseLong(t[2], 16);
            Look k = new Look(seed, !t[1].equals("light"), t[1].equals("black"));
            boolean on = t[1].equals(m.s.get("theme", "dark")) && t[2].equals(m.s.get("colour", "wall:0")) && t[3].equals(m.s.get("icons", "line")) && t[4].equals(m.s.get("scene", "boat"));
            LinearLayout c = new LinearLayout(m);
            c.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable g = round(k.surface, m.px(22));
            g.setStroke(m.px(on ? 3 : 1), on ? m.look.primary : m.look.line);
            c.setBackground(press(g));
            c.setPadding(m.px(14), m.px(12), m.px(14), m.px(14));
            c.addView(new SceneView(m, t[4], k.on, k.primary, 1).loop(), FILL, m.px(84));
            LinearLayout r = new LinearLayout(m);
            r.setPadding(0, m.px(10), 0, m.px(12));
            boolean bare = t[3].equals("line");
            for (String q : new String[] {"phone", "cam", "heart"}) {
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(m.px(bare ? 22 : 32), m.px(bare ? 22 : 32));
                l.rightMargin = m.px(bare ? 14 : 7);
                r.addView(new IconView(m, t[3], bare ? k.primary : k.onTint, k.tint).glyph(q), l);
            }
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setMinimumHeight(m.px(54));
            c.addView(r);
            TextView n = m.text(t[0], 16, m.medium);
            n.setTextColor(k.on);
            c.addView(n);
            c.setContentDescription(t[0] + (on ? ", selected" : ""));
            c.setOnClickListener(v -> {
                m.s.set("theme", t[1]); m.s.set("colour", t[2]); m.s.set("icons", t[3]); m.s.set("scene", t[4]); m.s.set("ground", "plain");
                m.buzz.thud();
                apply();
            });
            return c;
        });
    }

    /* colours */

    private void colours() {
        start("Colours", this::colours, this::settings);
        choose("Mode", "theme", "dark", false, "light:Light", "dark:Dark", "black:Black", "auto:Auto");
        List<Integer> w = m.wallColours();
        String now = m.s.get("colour", "wall:0");
        label("From your wallpaper");
        if (w.isEmpty()) note("This phone doesn't share its wallpaper colours. Pick a photo under Background, or choose a colour below.");
        else swatches(w.size(), i -> w.get(i), i -> "wall:" + i);
        int[] own = {0, 0xFFB3261E, 0xFFB5472F, 0xFFE07A1F, 0xFFD9B400, 0xFF5E8C31, 0xFF1F8A70, 0xFF2F7F93, 0xFF2A5BD7, 0xFF6F5BD0, 0xFF9A3FA0, 0xFFC9566B};
        label("Pick a colour");
        swatches(own.length, i -> own[i], i -> own[i] == 0 ? "ink" : Integer.toHexString(own[i]));
        label("Mix your own", now.length() == 8 && !now.startsWith("wall"), () -> { m.s.set("colour", "wall:0"); apply(); });
        int seed = m.seed();
        double[] k = seed == 0 ? new double[] {.6, .12, 220} : Tones.lch(seed);
        double[] mix = {k[2], Math.max(.03, Math.min(.2, k[1]))};
        Swatch big = new Swatch(m, Tones.of(mix[0], mix[1], 60), now.length() == 8 && !now.startsWith("wall"));
        Slide[] str = new Slide[1];
        Slide.Listener save = (v, done) -> {
            int c = Tones.of(mix[0], mix[1], 55);
            big.seed(c);
            str[0].track(new int[] {Tones.of(mix[0], .03, 60), Tones.of(mix[0], .2, 60)});
            if (done) { m.s.set("colour", Integer.toHexString(c)); m.buzz.tap(); apply(); }
        };
        int[] wheel = new int[13];
        for (int i = 0; i < 13; i++) wheel[i] = Tones.of(i * 30, .14, 62);
        Slide hue = new Slide(m, m.look, (float) (mix[0] / 360), (v, done) -> { mix[0] = v * 359.9; save.at(v, done); });
        hue.track(wheel);
        str[0] = new Slide(m, m.look, (float) ((mix[1] - .03) / .17), (v, done) -> { mix[1] = .03 + v * .17; save.at(v, done); });
        str[0].track(new int[] {Tones.of(mix[0], .03, 60), Tones.of(mix[0], .2, 60)});
        hue.setContentDescription("Hue");
        str[0].setContentDescription("Strength");
        LinearLayout r = new LinearLayout(m);
        r.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(m.px(72), m.px(72));
        bl.rightMargin = m.px(16);
        r.addView(big, bl);
        LinearLayout c = new LinearLayout(m);
        c.setOrientation(LinearLayout.VERTICAL);
        c.addView(hue, FILL, m.px(48));
        c.addView(str[0], FILL, m.px(48));
        r.addView(c, new LinearLayout.LayoutParams(0, WRAP, 1));
        panel.addView(r, FILL, WRAP);
        note("Top bar is the colour, bottom bar is how strong it is. Icons, buttons and the animation all follow.");
    }
    private interface Seed { int at(int i); }
    private interface Name { String at(int i); }
    private void swatches(int n, Seed c, Name v) {
        String now = m.s.get("colour", "wall:0");
        HorizontalScrollView h = new HorizontalScrollView(m);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout r = new LinearLayout(m);
        for (int i = 0; i < n; i++) {
            String val = v.at(i);
            boolean on = val.equals(now);
            Swatch s = new Swatch(m, c.at(i), on);
            s.setContentDescription((val.equals("ink") ? "Ink, no colour" : "Colour " + (i + 1)) + (on ? ", selected" : ""));
            s.setOnClickListener(x -> { m.s.set("colour", val); m.buzz.thud(); apply(); });
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(m.px(58), m.px(58));
            l.rightMargin = m.px(8);
            r.addView(s, l);
        }
        h.addView(r);
        panel.addView(h, FILL, WRAP);
    }

    /* background */

    private void background() {
        start("Background", this::background, this::settings);
        String g = m.ground();
        boolean have = Wall.file(m).exists();
        LinearLayout r = line(new IconView(m, "disc", m.look.onTint, m.look.tint).glyph("plus"), 42, have ? "Choose another photo" : "Choose a photo", "Icons and colours are matched to it");
        r.setOnClickListener(v -> { m.buzz.tap(); m.pickPhoto(); });
        card(r);
        label("Show");
        if (have) choose(null, "ground", "plain", false, "plain:Plain", "photo:My photo", "phone:Phone's own");
        else choose(null, "ground", "plain", false, "plain:Plain", "phone:Phone wallpaper");
        if (!g.equals("plain")) {
            slider("Fade, to keep names readable", "wash", 60, 20, 90);
        }
        if (g.equals("photo")) {
            gap();
            item("hill", "Use it as the phone wallpaper too", null, () -> {
                m.say("Setting the wallpaper");
                new Thread(() -> {
                    boolean ok;
                    try { WallpaperManager.getInstance(m).setBitmap(BitmapFactory.decodeFile(Wall.file(m).getPath())); ok = true; } catch (java.io.IOException | RuntimeException e) { ok = false; }
                    boolean fine = ok;
                    m.runOnUiThread(() -> m.say(fine ? "Wallpaper set" : "This phone did not allow it"));
                }).start();
            });
        }
        if (!m.s.get("colour", "wall:0").startsWith("wall")) { gap(); item("drop", "Take colours from the wallpaper", "You're using a colour of your own now", () -> { m.s.set("colour", "wall:0"); apply(); }); }
    }

    /* animation */

    void animation() {
        start("Animation", this::animation, this::settings);
        String now = m.s.get("scene", "boat");
        tiles(2, Scenes.ALL.length, i -> {
            String[] t = Scenes.ALL[i];
            boolean on = t[0].equals(now);
            LinearLayout c = new LinearLayout(m);
            c.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable g = round(on ? m.look.tint : cardColour(), m.px(22));
            c.setBackground(press(g));
            c.setPadding(m.px(12), m.px(10), m.px(12), m.px(14));
            c.addView(new SceneView(m, t[0], on ? m.look.onTint : m.look.on, m.look.primary, m.s.num("pace", 100) / 100d).loop(), FILL, m.px(104));
            TextView n = m.text(t[1], 15, m.medium);
            n.setGravity(Gravity.CENTER);
            n.setPadding(0, m.px(8), 0, 0);
            if (on) n.setTextColor(m.look.onTint);
            c.addView(n, FILL, WRAP);
            c.setContentDescription(t[1] + (on ? ", selected" : ""));
            c.setOnClickListener(v -> { m.s.set("scene", t[0]); m.buzz.thud(); apply(); });
            return c;
        });
        if (!now.equals("none")) {
            choose("Plays", "play", "10", true, "10:For 10 seconds", "0:All the time");
            note("It starts again whenever you come home or touch the screen. 10 seconds uses less battery. The battery and camera drawings follow this too.");
            choose("Speed", "pace", "100", true, "50:Calm", "100:Normal", "170:Lively");
            gap();
            item("minus", "Turn the animation off", null, () -> { m.s.set("scene", "none"); apply(); });
        }
        note("It plays only while home is showing, and holds still in battery saver.");
    }

    /* layout, clock, vibration */

    private void layout() {
        start("Icons and layout", this::layout, this::settings);
        choose("Drawings", "art", "screed", false, "screed:Screed's own", "own:App logos");
        note("App logos turns each app's real icon into a matching line drawing.");
        choose("Icon shape", "icons", "line", false, "line:Line", "disc:Circle", "square:Square", "none:Off");
        slider("Text and icon size", "size", 100, 85, 135);
        slider("Space between home apps", "gap", 58, 44, 84);
        choose("Text weight", "weight", "regular", false, "light:Light", "regular:Regular", "medium:Bold");
        choose("Home apps sit at the", "place", "bottom", false, "top:Top", "middle:Middle", "bottom:Bottom");
        choose("Letters on the", "side", "right", false, "left:Left", "right:Right");
    }
    private void clock() {
        start("Clock and status bar", this::clock, this::settings);
        choose("Style", "clock", "thin", false, "thin:Thin", "bold:Bold", "stacked:Stacked", "small:Small", "none:Off");
        choose("Phone's status bar, on home", "status", "hide", false, "hide:Hidden", "show:Shown");
        note("Hiding it removes the second clock. A swipe from the top edge still brings the bar back for a moment. Other apps are not affected.");
        label("When tapped");
        for (String[] t : new String[][] {{"open:clock", "Clock opens", "clock"}, {"open:date", "Date opens", "cal"}}) {
            App a = m.apps.find(m.s.get(t[0], ""));
            open(t[2], t[1], a == null ? "Your default app" : a.label, () -> choose(t[1], t[0]));
        }
    }
    /** Picks the app behind the clock or the date. */
    void choose(String title, String key) {
        start(title, () -> choose(title, key), this::clock);
        item("bolt", "Your default app", null, () -> { m.s.remove(key); clock(); });
        gap();
        for (App a : m.apps.visible()) {
            LinearLayout r = line(m.icon(a), 28, a.label, null);
            r.setOnClickListener(v -> { m.buzz.tap(); m.s.set(key, a.key); clock(); });
            card(r);
        }
    }
    private void recent() {
        start("Recent apps", this::recent, this::settings);
        choose("Swipe left on home for the last 10", "left", "on", false, "on:On", "off:Off");
        choose("Swipe along the bottom bar for the last app", "bottom", "on", false, "on:On", "off:Off");
        note("Swipe sideways on the navigation bar, or just above it. Some phones keep the bar itself for their own gestures. There, the space just above it still works.");
        boolean ok = m.used.allowed();
        item(ok ? "check" : "plus", ok ? "Counting apps opened anywhere" : "Include apps opened elsewhere", ok ? "Tap to change usage access" : "From notifications, links and other apps. Needs usage access", () -> {
            Intent i = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            if (Build.VERSION.SDK_INT >= 29) i.setData(Uri.fromParts("package", m.getPackageName(), null));
            try { m.startActivity(i); } catch (RuntimeException e) { m.go(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS), "Usage access is not available on this phone"); }
        });
        item("bin", "Clear recent apps", null, () -> { m.used.clear(); m.say("Cleared"); });
        note(ok ? "The list stays on your phone." : "Until then, only apps opened from Screed are listed. The list stays on your phone.");
    }
    void searchBar() {
        start("Search bar", this::searchBar, this::settings);
        choose("On home", "bar", "google", false, "google:Google", "screed:Apps and web", "none:Off");
        if (m.s.get("bar", "google").equals("google")) {
            choose("When you tap it", "results", "here", false, "here:Type here", "app:Open Google app");
            choose("Suggestions while typing", "suggest", "on", false, "on:On", "off:Off");
            note("With suggestions on, what you type in this bar goes to Google as you type, like in the Google app. Results slide up over home in your browser.");
        }
        note("Swiping up on home always searches your apps, with or without the bar.");
    }
    private void feel() {
        start("Feel", this::feel, this::settings);
        choose("Movement", "motion", "2", true, "0:None", "1:Gentle", "2:Bouncy");
        note("How the app list glides, and how rows and sheets settle.");
        choose("Vibration", "buzz", "2", true, "0:Off", "1:Soft", "2:Medium", "3:Strong");
        note("Felt on each letter, taps, holds and swipes. It also needs touch vibration to be on in your phone's settings.");
    }

    /* battery and camera */

    private static String pick(String[][] all, String k) { for (String[] x : all) if (x[0].equals(k)) return x[1]; return "Off"; }
    private String cellName() { String k = m.s.get("cell", "face"); return k.equals("number") ? "Text only" : pick(Cells.ALL, k); }
    private String lensName() { return pick(Lens.ALL, m.s.get("lens", "orbit")); }

    /** A picture card with a name under it. */
    private View tile(View art, int h, String name, boolean on, Runnable r) {
        LinearLayout c = new LinearLayout(m);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(press(round(on ? m.look.tint : cardColour(), m.px(22))));
        c.setPadding(m.px(4), m.px(12), m.px(4), m.px(14));
        c.addView(art, FILL, m.px(h));
        TextView n = m.text(name, 14.5f, m.medium);
        n.setSingleLine();
        n.setGravity(Gravity.CENTER);
        n.setPadding(0, m.px(8), 0, 0);
        if (on) n.setTextColor(m.look.onTint);
        c.addView(n, FILL, WRAP);
        c.setContentDescription(name + (on ? ", selected" : ""));
        c.setOnClickListener(v -> { m.buzz.thud(); r.run(); });
        Motion.press(c);
        return c;
    }
    void battery() {
        start("Battery", this::battery, this::settings);
        String now = m.s.get("cell", "face");
        tiles(2, Cells.ALL.length + 1, i -> {
            if (i == Cells.ALL.length) {
                TextView t = m.text("72%", 22, m.regular);
                t.setGravity(Gravity.CENTER);
                if (now.equals("number")) t.setTextColor(m.look.onTint);
                return tile(t, 52, "Text only", now.equals("number"), () -> { m.s.set("cell", "number"); apply(); });
            }
            String[] t = Cells.ALL[i];
            boolean on = t[0].equals(now);
            CellView v = new CellView(m, t[0], on ? m.look.onTint : m.look.on, m.look.primary);
            v.demo();
            return tile(v, 52, t[1], on, () -> { m.s.set("cell", t[0]); apply(); });
        });
        if (!now.equals("none")) {
            slider("Size", "cellSize", 100, 70, 170);
            choose("Position", "cellAt", "under", false, "under:Below date", "beside:By date", "above:Above", "corner:Corner");
        }
        note("The samples run from full to empty so you can see each mood. On home it follows your real charge, and changes when you plug in. Tap it to open battery settings.");
        if (!now.equals("none")) {
            if (!now.equals("number")) choose("Percentage beside it", "cellNumber", "1", true, "1:Shown", "0:Hidden");
            gap();
            item("minus", "Turn the battery off", null, () -> { m.s.set("cell", "none"); apply(); });
        }
    }
    private void lens() {
        start("Camera cutout", this::lens, this::settings);
        if (m.hole == null) { note("This phone doesn't report a camera hole in the screen, so there is nothing to draw around here. It will work on a phone that has one."); return; }
        String now = m.s.get("lens", "orbit");
        tiles(3, Lens.ALL.length, i -> {
            String[] t = Lens.ALL[i];
            boolean on = t[0].equals(now);
            LensView v = new LensView(m, t[0], on ? m.look.onTint : m.look.on, m.look.primary);
            v.demo();
            return tile(v, 62, t[1], on, () -> { m.s.set("lens", t[0]); apply(); });
        });
        if (now.equals("none")) return;
        note("It's drawn on the home screen only. Plugging in the charger sends out a ripple.");
        label("Line it up with your camera", m.s.num("lensR", 0) != 0 || m.s.num("lensX", 0) != 0 || m.s.num("lensY", 0) != 0,
                () -> { m.s.remove("lensR"); m.s.remove("lensX"); m.s.remove("lensY"); apply(); });
        nudge("Size", "lensR");
        nudge("Left and right", "lensX");
        nudge("Up and down", "lensY");
        gap();
        item("minus", "Turn it off", null, () -> { m.s.set("lens", "none"); apply(); });
    }
    /** Minus and plus, half a dp at a time. */
    private void nudge(String name, String key) {
        int v = m.s.num(key, 0);
        LinearLayout r = line(null, 0, name, (v > 0 ? "+" : "") + v / 2f);
        View a = button("minus", name + ", less", () -> { m.s.num(key, Math.max(-60, v - 1), true); apply(); }), b = button("plus", name + ", more", () -> { m.s.num(key, Math.min(60, v + 1), true); apply(); });
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(m.px(44), m.px(44));
        l.leftMargin = m.px(8);
        r.addView(a, l);
        r.addView(b, new LinearLayout.LayoutParams(l));
        card(r);
    }
    private void hidden() {
        start("Hidden apps", this::hidden, this::settings);
        for (String k : m.s.list("hidden")) {
            App a = m.apps.find(k);
            item("eye", a == null ? k : a.label, "Tap to show it again", () -> { List<String> h = m.s.list("hidden"); h.remove(k); m.s.list("hidden", h); m.fill(); if (h.isEmpty()) settings(); else hidden(); });
        }
    }
}
