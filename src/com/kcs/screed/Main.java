package com.kcs.screed;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.SearchManager;
import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.app.role.RoleManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.AlarmClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** The home screen. Everything that slides up over it lives in Sheets. */
public final class Main extends Activity {
    static final int FILL = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    static final int ASK_HOME = 1, PICK_PHOTO = 2, RESULTS = 3, SPEAK = 4;
    Store s;
    Apps apps;
    Buzz buzz;
    Look look;
    Sheets sheets;
    Typeface light, regular, medium;
    float dp, ts;
    int insTop, insBottom, insIme;
    Rect hole; // the front camera, or null
    FrameLayout root;

    private boolean rightSide;
    private Touch touch;
    private FrameLayout front;
    private LinearLayout home;
    private FavBox favs;
    private ListView list;
    private Rail rail;
    private SceneView scene;
    private CellView cell;
    private View corner; // the battery, when it sits at the top of the screen
    private LensView lens;
    private AppList glide;
    Recents used;
    private LinearLayout recent; // the page to the right of home
    private boolean plugged, knowPower;
    private TextView time, date, percent, setHome;
    private final List<Object> items = new ArrayList<>();
    private String active;
    private int battery = -1;
    private List<Integer> seen = Collections.emptyList();
    private Object colourWatch;
    private final BroadcastReceiver clock = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) {
                battery = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) * 100 / Math.max(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
                boolean on = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
                if (on && !plugged && knowPower && lens != null) lens.burst();
                plugged = on;
                knowPower = true;
            }
            tell();
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        s = new Store(this);
        buzz = new Buzz(this, s);
        light = font(R.font.albert_light);
        regular = font(R.font.albert_regular);
        medium = font(R.font.albert_medium);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        apps = new Apps(this, s, this::fill);
        sheets = new Sheets(this);
        used = new Recents(this);
        // always see-through capable: a window cannot change that later, and the phone wallpaper needs it
        getWindow().setFormat(android.graphics.PixelFormat.TRANSLUCENT);
        build();
        if (scene != null) { // the list comes first, the drawing joins a moment later
            SceneView v = scene;
            v.setVisibility(View.INVISIBLE);
            root.postDelayed(() -> { v.setVisibility(View.VISIBLE); v.setAlpha(0); v.animate().alpha(1).setDuration(350).start(); }, 260);
        }
        if (Build.VERSION.SDK_INT >= 27) {
            WallpaperManager.OnColorsChangedListener l = (k, which) -> { if (followsPhone()) rebuild(); };
            WallpaperManager.getInstance(this).addOnColorsChangedListener(l, new Handler(Looper.getMainLooper()));
            colourWatch = l;
        }
    }
    private Typeface font(int id) { try { return getResources().getFont(id); } catch (RuntimeException e) { return Typeface.SANS_SERIF; } }

    @Override protected void onStart() {
        super.onStart();
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(clock, f);
        tell();
        used.refresh(() -> { if (recent != null && recent.getVisibility() == View.VISIBLE) fillRecent(); });
        if (away) { away = false; arrive(); }
    }
    private boolean away;
    @Override protected void onStop() { unregisterReceiver(clock); away = true; super.onStop(); }
    @Override protected void onResume() {
        super.onResume();
        setHome.setVisibility(isHome() ? View.GONE : View.VISIBLE);
        if (followsPhone() && !Wall.phone(this).equals(seen)) rebuild(); // some phones never send the change
    }
    @Override protected void onDestroy() {
        apps.stop();
        used.stop();
        if (Build.VERSION.SDK_INT >= 27 && colourWatch != null) WallpaperManager.getInstance(this).removeOnColorsChangedListener((WallpaperManager.OnColorsChangedListener) colourWatch);
        super.onDestroy();
    }
    @Override public void onConfigurationChanged(Configuration c) { super.onConfigurationChanged(c); rebuild(); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); sheets.close(); showHome(); }
    @Override public void onBackPressed() { if (!sheets.back()) showHome(); }

    /* ---------- colours ---------- */

    String ground() {
        String g = s.get("ground", "plain");
        return g.equals("photo") && !Wall.file(this).exists() ? "plain" : g;
    }
    private boolean followsPhone() { return s.get("colour", "wall:0").startsWith("wall") && !ground().equals("photo"); }
    /** Colours on offer from whichever wallpaper is in use. */
    List<Integer> wallColours() {
        List<Integer> o = new ArrayList<>();
        if (ground().equals("photo")) for (String k : s.list("photoColours")) o.add((int) Long.parseLong(k, 16));
        if (o.isEmpty()) o.addAll(seen);
        return o;
    }
    /** colour is "ink", "wall:n" or a hex value. Returns 0 for ink. */
    int seed() {
        String c = s.get("colour", "wall:0");
        if (c.equals("ink")) return 0;
        if (c.startsWith("wall")) {
            List<Integer> w = wallColours();
            return w.isEmpty() ? 0 : w.get(Math.min(w.size() - 1, Integer.parseInt(c.substring(5)))) | 0xFF000000;
        }
        return (int) Long.parseLong(c, 16) | 0xFF000000;
    }
    boolean isDark(String mode) {
        return mode.equals("auto") ? (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES : !mode.equals("light");
    }
    private Drawable backdrop() {
        String g = ground(), mode = s.get("theme", "dark");
        boolean phone = g.equals("phone");
        if (phone) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
        int wash = Look.alpha(look.surface, s.num("wash", 60) / 100d);
        if (phone) return new ColorDrawable(wash);
        if (g.equals("photo")) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap b = BitmapFactory.decodeFile(Wall.file(this).getPath(), o);
            if (b != null) return new Wall.Photo(b, wash);
        }
        if (mode.equals("black")) return new ColorDrawable(look.surface);
        double[] k = Tones.lch(look.primary);
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] {look.dark ? Tones.of(k[2], Math.min(.03, k[1] * .3), 20) : look.surface, look.surface, look.surface});
    }

    /* ---------- building the screen ---------- */

    int px(float d) { return Math.round(d * dp); }
    TextView text(String t, float sp, Typeface f) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextColor(look.on);
        v.setTextSize(sp);
        v.setTypeface(f);
        v.setIncludeFontPadding(false);
        return v;
    }
    Typeface weight() { String w = s.get("weight", "regular"); return w.equals("light") ? light : w.equals("medium") ? medium : regular; }

    /** Redraws everything after a setting changed, and keeps the open settings page open. */
    void rebuild() { build(); sheets.restore(); }

    private void build() {
        dp = getResources().getDisplayMetrics().density;
        ts = s.num("size", 100) / 100f;
        rightSide = !"left".equals(s.get("side", "right"));
        String mode = s.get("theme", "dark"), sc = s.get("scene", "boat"), style = s.get("clock", "thin");
        percent = null;
        seen = Wall.phone(this);
        Motion.level = s.num("motion", 2);
        PenView.always = s.num("play", 10) == 0;
        look = new Look(seed(), isDark(mode), mode.equals("black"));
        getWindow().setBackgroundDrawable(backdrop());

        root = new FrameLayout(this);
        touch = new Touch(this);
        touch.cb = this::swipe;
        touch.down = () -> { for (PenView v : new PenView[] {scene, cell, lens}) if (v != null) v.wake(); };
        root.addView(touch, FILL, FILL);
        front = new FrameLayout(this);
        touch.addView(front, FILL, FILL);

        home = new LinearLayout(this);
        home.setOrientation(LinearLayout.VERTICAL);
        home.setHapticFeedbackEnabled(false); // Buzz does it, the system one would cut it short
        home.setOnLongClickListener(v -> { buzz.thud(); sheets.settings(); return true; });
        boolean stacked = style.equals("stacked");
        time = text("", stacked ? 62 : style.equals("small") ? 30 : 48, style.equals("bold") ? medium : light);
        time.setLetterSpacing(-.02f);
        if (style.equals("bold") || stacked) time.setTextColor(look.primary);
        if (stacked) time.setLineSpacing(0, .92f);
        date = text("", 16, regular);
        int quiet = ground().equals("plain") ? look.onSoft : look.on; // over a picture, full strength reads better
        date.setTextColor(quiet);
        time.setOnClickListener(v -> openClock());
        date.setOnClickListener(v -> openCalendar());
        time.setPadding(0, 0, px(10), px(3));
        date.setPadding(0, px(5), px(14), px(8));
        setHome = text("Set as home app", 15, medium);
        setHome.setTextColor(look.onPrimary);
        setHome.setBackground(Sheets.round(look.primary, px(22)));
        setHome.setPadding(px(18), px(13), px(18), px(13));
        setHome.setOnClickListener(v -> askHome());
        home.addView(time, WRAP, WRAP);
        cell = null;
        String bat = s.get("cell", "face"), spot = s.get("cellAt", "under");
        LinearLayout br = null;
        if (!bat.equals("none")) {
            br = new LinearLayout(this);
            br.setGravity(Gravity.CENTER_VERTICAL);
            float big = s.num("cellSize", 100) / 100f;
            if (!bat.equals("number")) {
                cell = new CellView(this, bat, look.on, look.primary);
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(WRAP, px(25 * big));
                cl.rightMargin = px(5);
                br.addView(cell, cl);
            }
            if (bat.equals("number") || s.num("cellNumber", 1) == 1) {
                percent = text("", bat.equals("number") ? 16 * big : Math.max(12, 14 * big), bat.equals("number") ? regular : medium);
                percent.setTextColor(quiet);
                br.addView(percent, WRAP, WRAP);
            }
            br.setOnClickListener(v -> { buzz.tap(); go(new Intent(Intent.ACTION_POWER_USAGE_SUMMARY), "Battery settings not found"); });
            br.setOnLongClickListener(v -> { buzz.thud(); sheets.battery(); return true; });
            br.setHapticFeedbackEnabled(false);
            br.setPadding(0, 0, px(10), px(8));
        }
        if (br != null && spot.equals("above")) home.addView(br, 0, new LinearLayout.LayoutParams(WRAP, WRAP));
        if (br != null && spot.equals("beside")) {
            LinearLayout both = new LinearLayout(this);
            both.setGravity(Gravity.CENTER_VERTICAL);
            both.addView(date, WRAP, WRAP);
            br.setPadding(0, px(5), 0, px(8));
            both.addView(br, WRAP, WRAP);
            home.addView(both, WRAP, WRAP);
        } else home.addView(date, WRAP, WRAP);
        if (br != null && spot.equals("under")) home.addView(br, WRAP, WRAP);
        corner = null;
        if (br != null && spot.equals("corner")) {
            corner = br;
            br.setPadding(px(10), px(6), 0, px(6));
            front.addView(br, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP | Gravity.RIGHT));
        }
        home.addView(setHome, WRAP, WRAP);
        String at = s.get("place", "bottom");
        favs = new FavBox(this, px(s.num("gap", 58) * Math.max(1, ts)), at.equals("top") ? 0 : at.equals("middle") ? .5f : 1);
        LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(FILL, 0, 1);
        fl.topMargin = px(12);
        home.addView(favs, fl);
        if (!s.get("bar", "google").equals("none")) {
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(FILL, px(52));
            bl.topMargin = px(14);
            home.addView(searchBar(), bl);
        }
        front.addView(home, FILL, FILL);

        scene = null;
        if (!sc.equals("none")) {
            scene = new SceneView(this, sc, look.on, look.primary, s.num("pace", 100) / 100d);
            scene.setContentDescription("Animation. Tap to change it.");
            scene.setOnClickListener(v -> { buzz.tap(); sheets.animation(); });
            scene.setHapticFeedbackEnabled(false);
            scene.setOnLongClickListener(v -> { buzz.thud(); sheets.settings(); return true; });
            front.addView(scene, new FrameLayout.LayoutParams(px(10), px(10)));
        }

        list = glide = new AppList(this);
        list.setDivider(null);
        list.setSelector(new ColorDrawable(0));
        list.setVerticalScrollBarEnabled(false);
        list.setClipToPadding(false);
        list.setVisibility(View.GONE);
        list.setAdapter(adapter);
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int st) { if (st == SCROLL_STATE_TOUCH_SCROLL) { glide.stop(); if (active != null) { active = null; shade(true); } } }
            @Override public void onScroll(AbsListView v, int a, int b, int c) { }
        });
        touch.addView(list, FILL, FILL);
        recent = new LinearLayout(this);
        recent.setOrientation(LinearLayout.VERTICAL);
        recent.setVisibility(View.GONE);
        recent.setOnClickListener(v -> showHome());
        touch.addView(recent, FILL, FILL);

        rail = new Rail(this, quiet, look.primary, medium, rightSide, 13.5f * getResources().getDisplayMetrics().scaledDensity * Math.min(ts, 1.15f), new Rail.Listener() {
            @Override public void pick(String k) { buzz.tick(); if (k.equals("*") || k.equals(".")) showHome(); else showList(k); }
            @Override public void done(String k) { if (k.equals(".")) sheets.settings(); }
        });
        root.addView(rail, new FrameLayout.LayoutParams(px(150), FILL, rightSide ? Gravity.RIGHT : Gravity.LEFT));
        sheets.attach(root);
        lens = null;
        String ln = s.get("lens", "orbit");
        if (!ln.equals("none")) {
            lens = new LensView(this, ln, look.on, look.primary);
            root.addView(lens, new FrameLayout.LayoutParams(1, 1));
        }

        root.setOnApplyWindowInsetsListener((v, in) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                // counts the status bar even while it is hidden, so nothing jumps when it peeks in
                android.graphics.Insets bars = in.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                insTop = bars.top; insBottom = bars.bottom;
                insIme = in.getInsets(WindowInsets.Type.ime()).bottom;
                holes(in.getDisplayCutout());
            } else {
                if (Build.VERSION.SDK_INT >= 28) holes(in.getDisplayCutout());
                insTop = Math.max(in.getSystemWindowInsetTop(), in.getStableInsetTop());
                insIme = in.getSystemWindowInsetBottom();
                if (insIme < px(120)) insBottom = insIme; // taller than that is the keyboard, not the bar
            }
            pad();
            return in;
        });
        setContentView(root);
        bars();
        pad();
        root.requestApplyInsets();
        setHome.setVisibility(isHome() ? View.GONE : View.VISIBLE);
        tell();
        fill();
    }

    private void pad() {
        int w = getResources().getDisplayMetrics().widthPixels, h = getResources().getDisplayMetrics().heightPixels, side = px(28), railW = px(64);
        int sh = Math.min(Math.round(h * .22f), px(158)), sw = Math.min(Math.round(w * .52f), Math.round(sh * 1.34f));
        home.setPadding(rightSide ? side : railW + px(8), insTop + Math.round(h * .055f), rightSide ? railW : side, insBottom + px(24));
        list.setPadding(rightSide ? side : railW + px(8), insTop + Math.round(h * .26f), rightSide ? railW : side, Math.round(h * .55f));
        recent.setPadding(home.getPaddingLeft(), insTop + Math.round(h * .07f), home.getPaddingRight(), insBottom + px(28));
        touch.strip = insBottom + px(22);
        int railTop = insTop + px(24);
        if (scene != null) {
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(sw, sh, Gravity.TOP | Gravity.RIGHT);
            p.topMargin = insTop + px(16);
            p.rightMargin = px(14);
            scene.setLayoutParams(p);
            if (rightSide) railTop = p.topMargin + sh;
        }
        if (corner != null) { // level with the camera when there is one, on the side it leaves free
            boolean left = hole != null && hole.centerX() > w * .7f;
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP | (left ? Gravity.LEFT : Gravity.RIGHT));
            int tall = px(Math.max(18, 25 * s.num("cellSize", 100) / 100f) + 12);
            p.topMargin = Math.max(px(6), (hole != null ? hole.centerY() : insTop / 2) - tall / 2);
            p.leftMargin = p.rightMargin = px(20);
            corner.setLayoutParams(p);
            corner.bringToFront();
        }
        ((FrameLayout.LayoutParams) rail.getLayoutParams()).setMargins(0, railTop, 0, insBottom + px(16));
        rail.requestLayout();
        sheets.pad();
        if (lens != null) lens.place(hole, s.num("lensX", 0), s.num("lensY", 0), s.num("lensR", 0));
    }
    /** Finds the camera hole. A wide notch is left alone. */
    private void holes(android.view.DisplayCutout c) {
        hole = null;
        if (c == null || Build.VERSION.SDK_INT < 28) return;
        if (Build.VERSION.SDK_INT >= 31 && c.getCutoutPath() != null) {
            android.graphics.RectF f = new android.graphics.RectF();
            c.getCutoutPath().computeBounds(f, true);
            if (f.width() > 0 && f.top > 1 && f.width() < px(64) && f.height() < px(64)) { hole = new Rect(Math.round(f.left), Math.round(f.top), Math.round(f.right), Math.round(f.bottom)); return; }
        }
        for (Rect b : c.getBoundingRects()) if (b.top < px(60) && b.width() > 0 && b.width() < px(70)) {
            // phones that report a box make it as tall as the status bar, with the camera in the middle
            int d = Math.min(Math.min(b.width(), b.height()), px(34)), y = b.centerY() - d / 2;
            hole = new Rect(b.centerX() - d / 2, y, b.centerX() + d - d / 2, y + d);
            if (!s.p.contains("lensFix")) { // 0.15 guessed lower; carry over what was lined up by hand
                int old = b.bottom - d - Math.max(0, (b.height() - d) / 6), v = s.num("lensY", 0);
                if (v != 0) { v += Math.round((old - y) * 2 / dp); s.num("lensY", Math.abs(v) <= 1 ? 0 : v, true); }
                s.num("lensFix", 1, true);
            }
            return;
        }
    }

    /** Hidden only over Screed itself. Every other app keeps its status bar. */
    boolean noStatus() { return s.get("status", "hide").equals("hide"); }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f && look != null) bars(); }

    @SuppressWarnings("deprecation")
    private void bars() {
        View d = getWindow().getDecorView();
        boolean hide = noStatus();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = d.getWindowInsetsController();
            int m = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if (c != null) {
                c.setSystemBarsAppearance(look.dark ? 0 : m, m);
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                if (hide) c.hide(WindowInsets.Type.statusBars()); else c.show(WindowInsets.Type.statusBars());
            }
        } else d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | (hide ? View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY : 0)
                | (look.dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
    }

    private void tell() {
        if (time == null) return;
        Date d = new Date();
        String t = DateFormat.format(DateFormat.is24HourFormat(this) ? "HH:mm" : "h:mm", d).toString();
        time.setText(s.get("clock", "thin").equals("stacked") ? t.replace(':', '\n') : t);
        t = DateFormat.format(DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEE d MMM"), d).toString();
        date.setText(t);
        int see = s.get("clock", "thin").equals("none") ? View.GONE : View.VISIBLE;
        time.setVisibility(see);
        if (percent != null) percent.setText(battery < 0 ? "" : battery + "%" + (plugged && cell == null ? ", charging" : ""));
        if (cell != null) cell.set(battery / 100d, plugged);
        if (lens != null) lens.set(battery / 100d, plugged);
    }

    /** An outlined search bar. The glass opens Google search, the microphone opens voice search. */
    private View searchBar() {
        LinearLayout b = new LinearLayout(this);
        b.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(px(26));
        g.setStroke(px(1.6f), look.primary);
        b.setBackground(g);
        b.setPadding(px(17), 0, px(4), 0);
        boolean google = s.get("bar", "google").equals("google");
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(px(23), px(23));
        il.rightMargin = px(13);
        b.addView(new IconView(this, "line", look.primary, 0).glyph("lens"), il);
        TextView t = text(google ? "Search Google" : "Search apps and web", 16, regular);
        t.setTextColor(ground().equals("plain") ? look.onSoft : look.on);
        t.setSingleLine();
        b.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1));
        FrameLayout mic = new FrameLayout(this);
        mic.addView(new IconView(this, "line", look.primary, 0).glyph("mic"), new FrameLayout.LayoutParams(px(22), px(22), Gravity.CENTER));
        mic.setContentDescription("Voice search");
        mic.setOnClickListener(v -> { buzz.tap(); speak(); });
        b.addView(mic, px(46), FILL);
        b.setContentDescription(t.getText());
        b.setOnClickListener(v -> { buzz.tap(); if (google) google(); else sheets.search(); });
        b.setHapticFeedbackEnabled(false);
        b.setOnLongClickListener(v -> { buzz.thud(); sheets.searchBar(); return true; });
        return b;
    }
    /** Typed here by default. Handing over to the Google app is still there as a setting. */
    private void google() {
        if (s.get("results", "here").equals("app")) {
            String g = "com.google.android.googlequicksearchbox";
            for (Intent i : new Intent[] {new Intent("android.search.action.GLOBAL_SEARCH").setPackage(g), new Intent(Intent.ACTION_WEB_SEARCH).setPackage(g).putExtra(SearchManager.QUERY, "")}) {
                try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; } catch (RuntimeException ignored) { }
            }
        }
        sheets.google("");
    }
    private void speak() {
        Intent i = new Intent("android.speech.action.RECOGNIZE_SPEECH").putExtra("android.speech.extra.LANGUAGE_MODEL", "web_search").putExtra("android.speech.extra.PROMPT", "Search Google");
        try { startActivityForResult(i, SPEAK); } catch (RuntimeException e) { go(new Intent("android.speech.action.WEB_SEARCH"), "No voice search on this phone"); }
    }

    IconView icon(App a) {
        String k = s.get("icons", "line");
        boolean bare = k.equals("line") || k.equals("none");
        return new IconView(this, bare ? "line" : k, bare ? look.primary : look.onTint, look.tint).app(a);
    }
    /** One app row. */
    View row(App a) { return row(a, null); }
    private View row(App a, View old) {
        String k = s.get("icons", "line");
        LinearLayout r = old != null ? (LinearLayout) old : new LinearLayout(this);
        if (old == null) {
            r.setGravity(Gravity.CENTER_VERTICAL);
            if (!k.equals("none")) {
                boolean bare = k.equals("line");
                int sz = px((bare ? 26 : 44) * ts);
                LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(sz, sz);
                il.rightMargin = px(bare ? 22 : 16);
                r.addView(icon(a), il);
            }
            TextView t = text("", 17 * ts, weight());
            t.setSingleLine();
            t.setEllipsize(TextUtils.TruncateAt.END);
            r.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1));
            r.setHapticFeedbackEnabled(false);
            Motion.press(r);
        }
        if (r.getChildCount() > 1) ((IconView) r.getChildAt(0)).app(a);
        ((TextView) r.getChildAt(r.getChildCount() - 1)).setText(a.label);
        r.setTag(a);
        r.setOnClickListener(v -> open(a, v));
        r.setOnLongClickListener(v -> { buzz.thud(); sheets.app(a); return true; });
        return r;
    }

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int i) { return items.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public int getItemViewType(int i) { return items.get(i) instanceof App ? 1 : 0; }
        @Override public View getView(int i, View old, ViewGroup p) {
            Object o = items.get(i);
            View v;
            String k;
            if (o instanceof App) {
                v = row((App) o, old);
                if (old == null) v.setLayoutParams(new AbsListView.LayoutParams(FILL, rowH()));
                k = ((App) o).letter();
            } else {
                TextView t = (TextView) old;
                if (t == null) {
                    t = text("", 32, light);
                    t.setGravity(Gravity.CENTER_VERTICAL);
                    t.setTextColor(look.primary);
                    t.setOnClickListener(x -> showHome());
                    t.setLayoutParams(new AbsListView.LayoutParams(FILL, headH()));
                }
                t.setText(k = (String) o);
                v = t;
            }
            v.animate().cancel();
            v.setTranslationX(0);
            v.setTranslationY(0);
            v.setAlpha(active == null || active.equals(k) ? 1 : DIM);
            return v;
        }
    };

    private static final float DIM = .18f;
    private int rowH() { return px(58 * Math.max(1, ts)); }
    private int headH() { return px(60); }

    void fill() {
        if (favs == null) return;
        favs.removeAllViews();
        List<String> hid = s.list("hidden");
        for (String k : s.list("favs")) { App a = apps.find(k); if (a != null && !hid.contains(k)) favs.addView(row(a)); }
        items.clear();
        List<String> keys = new ArrayList<>();
        List<App> v = apps.visible();
        Collections.sort(v, (x, y) -> { int c = x.letter().compareTo(y.letter()); return c != 0 ? c : x.label.compareToIgnoreCase(y.label); });
        for (App a : v) { String l = a.letter(); if (!keys.contains(l)) { keys.add(l); items.add(l); } items.add(a); }
        adapter.notifyDataSetChanged();
        int[] tops = new int[items.size()];
        for (int i = 1; i < tops.length; i++) tops[i] = tops[i - 1] + (items.get(i - 1) instanceof App ? rowH() : headH());
        glide.tops = tops;
        keys.add(0, "*");
        keys.add(".");
        rail.keys(keys);
    }

    /* ---------- moving around ---------- */

    private void showList(String letter) {
        int i = items.indexOf(letter);
        boolean fresh = list.getVisibility() != View.VISIBLE;
        if (fresh) {
            front.setVisibility(View.INVISIBLE);
            recent.setVisibility(View.GONE);
            list.setVisibility(View.VISIBLE);
            list.setAlpha(0);
            list.setTranslationX(Motion.level > 0 ? px(rightSide ? -26 : 26) : 0);
            list.animate().alpha(1).translationX(0).setDuration(Motion.level > 0 ? 320 : 110).setInterpolator(Motion.SOFT).start();
        }
        active = letter;
        if (i < 0) return;
        if (fresh || Motion.level == 0) { glide.stop(); adapter.notifyDataSetChanged(); list.setSelectionFromTop(i, 0); }
        else glide.to(i);
        shade(Motion.level > 0);
    }
    /** Brings the chosen letter's apps forward and lets the rest fall back. */
    private void shade(boolean move) {
        int n = 0;
        for (int c = 0; c < list.getChildCount(); c++) {
            int at = list.getFirstVisiblePosition() + c;
            if (at >= items.size()) break;
            Object o = items.get(at);
            View v = list.getChildAt(c);
            boolean on = active == null || active.equals(o instanceof App ? ((App) o).letter() : o);
            v.animate().cancel();
            if (!move) { v.setAlpha(on ? 1 : DIM); v.setTranslationX(0); continue; }
            if (on && active != null) {
                v.setTranslationX(px(rightSide ? -10 : 10));
                v.animate().alpha(1).translationX(0).setStartDelay(Math.min(n++, 8) * 16L).setDuration(Motion.level > 1 ? 420 : 240).setInterpolator(Motion.level > 1 ? Motion.BOUNCE : Motion.SOFT).start();
            } else v.animate().alpha(on ? 1 : DIM).translationX(0).setStartDelay(0).setDuration(180).setInterpolator(Motion.SOFT).start();
        }
    }
    void showHome() {
        active = null;
        if (front.getVisibility() == View.VISIBLE && recent.getVisibility() != View.VISIBLE) return;
        glide.stop();
        list.setVisibility(View.GONE);
        boolean side = recent.getVisibility() == View.VISIBLE;
        front.setVisibility(View.VISIBLE);
        if (side && Motion.level > 0) { // slides back the way it came
            slide(recent, 0, touch.getWidth(), true);
            slide(front, -touch.getWidth() / 3, 0, false);
            return;
        }
        recent.setVisibility(View.GONE);
        front.setTranslationX(0);
        front.setAlpha(0);
        front.animate().alpha(1).translationX(0).setDuration(130).start();
        arrive();
    }
    private void slide(View v, int from, int to, boolean leave) {
        v.animate().cancel();
        v.setTranslationX(from);
        v.setAlpha(leave ? 1 : .2f);
        v.animate().translationX(to).alpha(leave ? 0 : 1).setStartDelay(0).setDuration(leave ? 220 : Motion.level > 1 ? 420 : 260)
                .setInterpolator(!leave && Motion.level > 1 ? Motion.SETTLE : Motion.SOFT)
                .withEndAction(leave ? () -> { v.setVisibility(v == recent ? View.GONE : View.INVISIBLE); v.setTranslationX(0); v.setAlpha(1); } : null).start();
    }
    /** The last ten apps, one swipe to the left of home. */
    private void showRecent() {
        used.refresh(this::fillRecent);
        fillRecent();
        recent.setVisibility(View.VISIBLE);
        if (Motion.level == 0) { front.setVisibility(View.INVISIBLE); recent.setAlpha(1); recent.setTranslationX(0); return; }
        slide(front, 0, -touch.getWidth() / 3, true);
        slide(recent, touch.getWidth(), 0, false);
    }
    private void fillRecent() {
        recent.removeAllViews();
        TextView t = text("Recent", 32, light);
        t.setTextColor(look.primary);
        recent.addView(t, WRAP, WRAP);
        List<Recents.Hit> l = used.list();
        FavBox box = new FavBox(this, px(58 * Math.max(1, ts)), 0);
        for (Recents.Hit h : l) {
            LinearLayout r = (LinearLayout) row(h.app);
            TextView a = text(Recents.ago(h.at), 13.5f, regular);
            a.setTextColor(ground().equals("plain") ? look.onSoft : look.on);
            a.setPadding(px(10), 0, px(4), 0);
            r.addView(a, WRAP, WRAP);
            box.addView(r);
        }
        if (l.isEmpty()) {
            TextView n = text("Apps you open will show up here.", 16, regular);
            n.setTextColor(look.onSoft);
            n.setPadding(0, px(18), 0, 0);
            recent.addView(n, WRAP, WRAP);
            return;
        }
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(FILL, 0, 1);
        bl.topMargin = px(18);
        recent.addView(box, bl);
    }
    /** Jumps straight to the app used last, like swiping along the bar in Android's own launcher. */
    private boolean lastApp() {
        List<Recents.Hit> l = used.list();
        if (l.isEmpty()) { say("No recent app yet"); return true; }
        App a = l.get(0).app;
        buzz.thud();
        try { apps.la.startMainActivity(a.cn, a.user, null, ActivityOptions.makeCustomAnimation(this, R.anim.from_left, R.anim.to_right).toBundle()); }
        catch (RuntimeException e) { say(a.label + " can't be opened"); return true; }
        used.note(a);
        root.postDelayed(() -> { sheets.close(); showHome(); }, 400);
        return true;
    }
    /** Home apps settle into place, one after another. */
    private void arrive() {
        if (favs == null || Motion.level == 0 || front.getVisibility() != View.VISIBLE) return;
        for (int i = 0; i < favs.getChildCount(); i++) {
            View v = favs.getChildAt(i);
            v.animate().cancel();
            v.setTranslationY(px(Motion.level > 1 ? 20 : 10));
            v.setAlpha(.35f);
            v.animate().translationY(0).alpha(1).setStartDelay(i * 22L).setDuration(Motion.level > 1 ? 460 : 260).setInterpolator(Motion.level > 1 ? Motion.BOUNCE : Motion.SOFT).start();
        }
    }
    private boolean swipe(char d, float x, float y) {
        boolean atRecent = recent.getVisibility() == View.VISIBLE, atHome = !atRecent && front.getVisibility() == View.VISIBLE;
        if (d == 'Q') return (atHome || atRecent) && s.get("bottom", "on").equals("on") && lastApp();
        if (d == 'L') {
            if (!atHome || !s.get("left", "on").equals("on")) return false;
            buzz.thud();
            showRecent();
            return true;
        }
        if (d == 'R' && atRecent) { buzz.tap(); showHome(); return true; }
        if (d == 'R') {
            App a = rowAt(x, y, atHome ? favs : list);
            if (a == null) return false;
            buzz.thud();
            sheets.app(a);
            return true;
        }
        if (!atHome) return false;
        buzz.tap();
        if (d == 'U') sheets.search(); else shade();
        return true;
    }
    private App rowAt(float x, float y, ViewGroup g) {
        Rect r = new Rect();
        int[] o = new int[2], t = new int[2];
        touch.getLocationOnScreen(t);
        for (int i = 0; i < g.getChildCount(); i++) {
            View v = g.getChildAt(i);
            v.getLocationOnScreen(o);
            r.set(o[0] - t[0] - px(32), o[1] - t[1], o[0] - t[0] + v.getWidth(), o[1] - t[1] + v.getHeight());
            if (v.getTag() instanceof App && r.contains((int) x, (int) y)) return (App) v.getTag();
        }
        return null;
    }
    boolean open(App a, View from) {
        buzz.tap();
        try {
            Rect r = new Rect();
            Bundle o = null;
            if (from != null) { from.getGlobalVisibleRect(r); o = ActivityOptions.makeClipRevealAnimation(from, 0, 0, from.getWidth(), from.getHeight()).toBundle(); }
            apps.la.startMainActivity(a.cn, a.user, r, o);
        } catch (RuntimeException e) { say(a.label + " can't be opened"); apps.load(null); return false; }
        used.note(a);
        root.postDelayed(() -> { sheets.close(); showHome(); }, 350);
        return true;
    }

    /** The app the user chose for this spot, else the phone's default, else one that looks right by name. */
    private App preferred(String key, Intent ask, String word) {
        App a = apps.find(s.get(key, ""));
        if (a != null) return a;
        ResolveInfo i = null;
        try { i = getPackageManager().resolveActivity(ask, 0); } catch (RuntimeException ignored) { }
        List<App> all = apps.all();
        if (i != null && i.activityInfo != null) for (App x : all) if (x.pkg().equals(i.activityInfo.packageName)) return x;
        for (App x : all) if (x.pkg().toLowerCase(Locale.ROOT).contains(word)) return x;
        return null;
    }
    private void openClock() {
        App a = preferred("open:clock", new Intent(AlarmClock.ACTION_SHOW_ALARMS), "clock");
        if (a != null) open(a, time); else { say("Pick the app this should open"); sheets.choose("Clock opens", "open:clock"); }
    }
    private void openCalendar() {
        App a = preferred("open:date", new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR), "calendar");
        if (a != null) open(a, date); else { say("Pick the app this should open"); sheets.choose("Date opens", "open:date"); }
    }
    private void shade() {
        try { Object b = getSystemService("statusbar"); Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(b); }
        catch (ReflectiveOperationException | RuntimeException e) { say("This phone keeps the panel to itself. Swipe from the top edge."); }
    }
    void say(String t) { Toast.makeText(this, t, Toast.LENGTH_SHORT).show(); }
    void go(Intent i, String fail) { try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { say(fail); } }
    /** The browser that can show a page inside another app: the default one if it can, else any. */
    private String tabs(Uri u) {
        Intent svc = new Intent("android.support.customtabs.action.CustomTabsService");
        ResolveInfo d = getPackageManager().resolveActivity(new Intent(Intent.ACTION_VIEW, u).addCategory(Intent.CATEGORY_BROWSABLE), 0);
        String first = null;
        for (ResolveInfo i : getPackageManager().queryIntentServices(svc, 0)) {
            String p = i.serviceInfo.packageName;
            if (d != null && d.activityInfo != null && p.equals(d.activityInfo.packageName)) return p;
            if (first == null || p.equals("com.android.chrome")) first = p;
        }
        return d != null && d.activityInfo != null && !d.activityInfo.packageName.equals("android") ? null : first;
    }
    /** Shows results in a sheet that slides up over home. Browsers that can't do that open them normally. */
    void web(String q) {
        q = q.trim();
        if (q.isEmpty()) return;
        boolean link = q.matches("(?i)(https?://\\S+|[a-z0-9-]+(\\.[a-z0-9-]+)*\\.[a-z]{2,}(/\\S*)?)");
        Uri u = Uri.parse(link ? (q.matches("(?i)https?://.*") ? q : "https://" + q) : "https://www.google.com/search?q=" + Uri.encode(q));
        if (!link) { List<String> l = s.list("recent"); String k = q.replace('\n', ' '); l.remove(k); l.add(0, k); while (l.size() > 8) l.remove(8); s.list("recent", l); }
        Intent i = new Intent(Intent.ACTION_VIEW, u);
        Bundle b = new Bundle();
        b.putBinder("android.support.customtabs.extra.SESSION", null);
        i.putExtras(b);
        i.putExtra("android.support.customtabs.extra.TOOLBAR_COLOR", look.dark ? look.card : look.surface);
        i.putExtra("androidx.browser.customtabs.extra.COLOR_SCHEME", look.dark ? 2 : 1);
        i.putExtra("androidx.browser.customtabs.extra.INITIAL_ACTIVITY_HEIGHT_PX", Math.round(getResources().getDisplayMetrics().heightPixels * .86f));
        i.putExtra("androidx.browser.customtabs.extra.ACTIVITY_HEIGHT_RESIZE_BEHAVIOR", 1);
        i.putExtra("androidx.browser.customtabs.extra.TOOLBAR_CORNER_RADIUS_DP", 16);
        i.putExtra("androidx.browser.customtabs.extra.CLOSE_BUTTON_POSITION", 2);
        i.setPackage(tabs(u));
        buzz.tap();
        ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(), 0);
        // asking for a result is what lets the browser open as a part-height sheet
        try { startActivityForResult(i, RESULTS); }
        catch (RuntimeException e) { go(new Intent(Intent.ACTION_VIEW, u), "No browser found"); }
        root.postDelayed(sheets::close, 350);
    }

    /* ---------- being the home app ---------- */

    boolean isHome() {
        if (Build.VERSION.SDK_INT >= 29) { RoleManager r = getSystemService(RoleManager.class); if (r != null && r.isRoleAvailable(RoleManager.ROLE_HOME)) return r.isRoleHeld(RoleManager.ROLE_HOME); }
        ResolveInfo i = getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0);
        return i != null && i.activityInfo != null && getPackageName().equals(i.activityInfo.packageName);
    }
    void askHome() {
        buzz.tap();
        if (Build.VERSION.SDK_INT >= 29) {
            try { startActivityForResult(getSystemService(RoleManager.class).createRequestRoleIntent(RoleManager.ROLE_HOME), ASK_HOME); return; } catch (RuntimeException ignored) { }
        }
        homeSettings();
    }
    private void homeSettings() { go(new Intent(Settings.ACTION_HOME_SETTINGS), "Look for Default apps, then Home app, in Settings"); }

    void pickPhoto() {
        Intent i = Build.VERSION.SDK_INT >= 33 ? new Intent("android.provider.action.PICK_IMAGES").setType("image/*")
                : new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
        try { startActivityForResult(i, PICK_PHOTO); }
        catch (RuntimeException e) {
            try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), PICK_PHOTO); }
            catch (RuntimeException e2) { say("No photo picker found on this phone"); }
        }
    }
    @Override protected void onActivityResult(int q, int r, Intent d) {
        // ColorOS and some others close the home request at once without asking, so fall back to the settings page
        if (q == ASK_HOME) { if (!isHome()) homeSettings(); return; }
        if (q == SPEAK) {
            List<String> said = r == RESULT_OK && d != null ? d.getStringArrayListExtra("android.speech.extra.RESULTS") : null;
            if (said != null && !said.isEmpty()) web(said.get(0));
            return;
        }
        if (q != PICK_PHOTO || r != RESULT_OK || d == null || d.getData() == null) return;
        Uri u = d.getData();
        say("Reading the photo's colours");
        new Thread(() -> {
            boolean ok = Wall.take(this, u);
            List<String> found = new ArrayList<>();
            if (ok) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 8;
                Bitmap b = BitmapFactory.decodeFile(Wall.file(this).getPath(), o);
                if (b == null) ok = false; else for (int k : Wall.colours(b)) found.add(Integer.toHexString(k));
            }
            boolean fine = ok;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                if (!fine) { say("That photo could not be read. Try another one."); return; }
                s.list("photoColours", found);
                s.set("ground", "photo");
                s.set("colour", "wall:0");
                rebuild();
            });
        }).start();
    }
}
