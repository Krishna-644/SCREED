package com.kcs.screed;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Which apps were used last. Screed notes the ones it opens itself. If the user allows usage access, apps opened
 * from notifications and elsewhere count too. All of it stays on the phone.
 */
final class Recents {
    static final int MAX = 10;
    static final class Hit { final App app; final long at; Hit(App app, long at) { this.app = app; this.at = at; } }
    private static final long REACH = 3 * 24 * 3600_000L;
    private final Main m;
    private final ExecutorService bg = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private Map<String, Long> seen = new HashMap<>(); // package to time, from Android

    Recents(Main m) { this.m = m; }
    void stop() { bg.shutdownNow(); }

    @SuppressWarnings("deprecation")
    boolean allowed() {
        AppOpsManager o = (AppOpsManager) m.getSystemService(Context.APP_OPS_SERVICE);
        try { return o.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), m.getPackageName()) == AppOpsManager.MODE_ALLOWED; }
        catch (RuntimeException e) { return false; }
    }
    void note(App a) {
        List<String> l = m.s.list("used"), o = new ArrayList<>();
        o.add(a.key + "\t" + System.currentTimeMillis());
        for (String x : l) if (!x.startsWith(a.key + "\t") && o.size() < 25) o.add(x);
        m.s.list("used", o);
    }
    void clear() {
        m.s.remove("used");
        m.s.set("usedFrom", String.valueOf(System.currentTimeMillis()));
        seen = new HashMap<>();
    }
    private long from() { try { return Long.parseLong(m.s.get("usedFrom", "0")); } catch (NumberFormatException e) { return 0; } }

    /** Asks Android what was on screen lately. Off the main thread, because some phones are slow to answer. */
    void refresh(Runnable done) {
        if (!allowed()) { seen = new HashMap<>(); return; }
        if (bg.isShutdown()) return;
        long now = System.currentTimeMillis(), start = Math.max(from(), now - REACH);
        bg.execute(() -> {
            Map<String, Long> o = new HashMap<>();
            try {
                UsageEvents q = ((UsageStatsManager) m.getSystemService(Context.USAGE_STATS_SERVICE)).queryEvents(start, now);
                UsageEvents.Event e = new UsageEvents.Event();
                while (q != null && q.getNextEvent(e)) if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) o.put(e.getPackageName(), e.getTimeStamp());
            } catch (RuntimeException e) { return; }
            main.post(() -> { seen = o; if (done != null) done.run(); });
        });
    }

    /** Newest first, without hidden apps. */
    List<Hit> list() {
        Map<App, Long> t = new HashMap<>();
        List<App> all = m.apps.visible();
        Map<String, App> byKey = new HashMap<>(), byPkg = new HashMap<>();
        for (App a : all) { byKey.put(a.key, a); if (a.user.equals(Process.myUserHandle()) && !byPkg.containsKey(a.pkg())) byPkg.put(a.pkg(), a); }
        java.util.Set<String> own = new java.util.HashSet<>();
        for (String l : m.s.list("used")) {
            int i = l.lastIndexOf('\t');
            App a = i < 0 ? null : byKey.get(l.substring(0, i));
            if (a == null) continue;
            t.put(a, Long.parseLong(l.substring(i + 1)));
            // a package with two launcher entries (Phone and Contacts): the one opened here is the one that was meant
            if (a.user.equals(Process.myUserHandle()) && own.add(a.pkg())) byPkg.put(a.pkg(), a);
        }
        for (Map.Entry<String, Long> x : seen.entrySet()) {
            App a = byPkg.get(x.getKey());
            if (a == null) continue;
            Long k = t.get(a);
            if (k == null || k < x.getValue()) t.put(a, x.getValue());
        }
        List<Hit> o = new ArrayList<>();
        for (Map.Entry<App, Long> x : t.entrySet()) o.add(new Hit(x.getKey(), x.getValue()));
        Collections.sort(o, (a, b) -> Long.compare(b.at, a.at));
        return o.size() > MAX ? new ArrayList<>(o.subList(0, MAX)) : o;
    }
    /** "now", "5m", "2h", "3d". */
    static String ago(long at) {
        long n = Math.max(0, System.currentTimeMillis() - at) / 60_000;
        return n < 1 ? "now" : n < 60 ? n + "m" : n < 1440 ? n / 60 + "h" : n / 1440 + "d";
    }
}
