package com.kcs.screed;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.os.Handler;
import android.os.Looper;
import android.os.UserHandle;
import android.os.UserManager;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The installed apps, for every profile (work, and the cloned apps of ColorOS and MIUI). */
final class Apps {
    final LauncherApps la;
    final UserManager um;
    private final Context c;
    private final Store s;
    private final File dir;
    private final ExecutorService bg = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable changed;
    private List<App> all = new ArrayList<>();
    private final LauncherApps.Callback watch = new LauncherApps.Callback() {
        @Override public void onPackageRemoved(String p, UserHandle u) { load(p); }
        @Override public void onPackageAdded(String p, UserHandle u) { load(p); }
        @Override public void onPackageChanged(String p, UserHandle u) { load(p); }
        @Override public void onPackagesAvailable(String[] p, UserHandle u, boolean r) { load(null); }
        @Override public void onPackagesUnavailable(String[] p, UserHandle u, boolean r) { load(null); }
    };

    Apps(Context c, Store s, Runnable changed) {
        this.c = c.getApplicationContext();
        this.s = s;
        this.changed = changed;
        la = (LauncherApps) c.getSystemService(Context.LAUNCHER_APPS_SERVICE);
        um = (UserManager) c.getSystemService(Context.USER_SERVICE);
        dir = new File(c.getFilesDir(), "icons2");
        dir.mkdirs();
        cached();
        la.registerCallback(watch, main);
        load(null);
    }
    void stop() { la.unregisterCallback(watch); bg.shutdownNow(); }

    /** Last known list, read synchronously so the first frame already has the apps in it. */
    private void cached() {
        List<String> fav = s.list("favs");
        for (String l : s.list("apps")) {
            String[] p = l.split("\t", -1);
            if (p.length < 3) continue;
            int h = p[0].lastIndexOf('#');
            ComponentName cn = h < 0 ? null : ComponentName.unflattenFromString(p[0].substring(0, h));
            UserHandle u = null;
            try { u = um.getUserForSerialNumber(Long.parseLong(p[0].substring(h + 1))); } catch (RuntimeException ignored) { }
            if (cn == null || u == null) continue;
            App a = new App(cn, u, p[0], p[1]);
            a.glyph = p[2].isEmpty() ? null : p[2];
            custom(a);
            if (a.glyph == null && fav.contains(a.key)) Icons.load(a, dir);
            all.add(a);
        }
    }
    private void custom(App a) {
        a.label = s.get("name:" + a.key, a.original);
        if (s.get("art", "screed").equals("own")) a.glyph = null;
        String g = s.get("icon:" + a.key, null);
        if (g != null) a.glyph = Glyphs.ALL.containsKey(g) ? g : null;
    }

    /** fresh: package whose icons must be redrawn, or null. */
    void load(String fresh) {
        if (bg.isShutdown()) return;
        bg.execute(() -> {
            List<App> out = new ArrayList<>();
            Map<String, LauncherActivityInfo> need = new HashMap<>();
            StringBuilder cache = new StringBuilder();
            try {
                for (UserHandle u : um.getUserProfiles()) {
                    long serial = um.getSerialNumberForUser(u);
                    for (LauncherActivityInfo i : la.getActivityList(null, u)) {
                        ComponentName cn = i.getComponentName();
                        if (cn.getPackageName().equals(c.getPackageName())) continue;
                        CharSequence l = i.getLabel();
                        String label = l == null || l.length() == 0 ? cn.getPackageName() : l.toString().replaceAll("[\\t\\n]", " ").trim();
                        App a = new App(cn, u, cn.flattenToString() + "#" + serial, label);
                        a.glyph = Icons.glyphFor(a.pkg(), cn.getShortClassName().substring(cn.getShortClassName().lastIndexOf('.') + 1), (i.getApplicationInfo().flags & ApplicationInfo.FLAG_SYSTEM) != 0);
                        cache.append(a.key).append('\t').append(label).append('\t').append(a.glyph == null ? "" : a.glyph).append('\n');
                        custom(a);
                        if (a.glyph == null && (a.pkg().equals(fresh) || !Icons.load(a, dir))) need.put(a.key, i);
                        out.add(a);
                    }
                }
            } catch (RuntimeException e) { return; } // profile locked or system still starting: the next callback retries
            java.text.Collator col = java.text.Collator.getInstance();
            out.sort((x, y) -> col.compare(x.label, y.label));
            if (out.isEmpty()) return;
            if (cache.length() > 0) cache.setLength(cache.length() - 1);
            s.set("apps", cache.toString());
            publish(out);
            int n = 0;
            for (App a : out) {
                LauncherActivityInfo i = need.get(a.key);
                if (i == null) continue;
                if (Thread.interrupted()) return;
                try { Icons.convert(a, i.getIcon(0)); Icons.save(a, dir); }
                catch (RuntimeException | OutOfMemoryError e) { a.glyph = "box"; }
                if (++n % 12 == 0) main.post(changed);
            }
            if (n > 0) main.post(changed);
        });
    }
    private void publish(List<App> l) {
        main.post(() -> {
            all = l;
            if (!s.p.contains("favs")) firstRun();
            changed.run();
        });
    }
    private void firstRun() {
        List<String> f = new ArrayList<>();
        for (String g : "ticks frames hill play shield globe mail rupee phone bubble cam person clock cal sliders".split(" "))
            for (App a : all) if (g.equals(a.glyph) && f.size() < 8) { f.add(a.key); break; }
        s.list("favs", f);
    }

    List<App> visible() {
        List<String> h = s.list("hidden");
        List<App> o = new ArrayList<>();
        for (App a : all) if (!h.contains(a.key)) o.add(a);
        return o;
    }
    List<App> all() { return all; }
    App find(String key) { for (App a : all) if (a.key.equals(key)) return a; return null; }
}
