package com.kcs.screed;

import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;

/**
 * Google's search suggestions. This is the only thing in Screed that goes online. It sends what is typed in the
 * Google search bar, without cookies or an account, and stays silent when switched off or offline.
 */
final class Suggest {
    interface Listener { void got(String q, List<String> l); }
    private static final ExecutorService NET = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile String latest = "";
    private static Runnable wait;

    static void ask(String q, Listener cb) {
        latest = q;
        if (wait != null) MAIN.removeCallbacks(wait);
        if (q.isEmpty()) return;
        wait = () -> NET.execute(() -> {
            if (!q.equals(latest)) return;
            List<String> l = fetch(q);
            if (l != null) MAIN.post(() -> { if (q.equals(latest)) cb.got(q, l); });
        });
        MAIN.postDelayed(wait, 110);
    }
    static void stop() { latest = ""; if (wait != null) MAIN.removeCallbacks(wait); }

    private static List<String> fetch(String q) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL("https://suggestqueries.google.com/complete/search?client=firefox&ie=utf-8&oe=utf-8&hl="
                    + Locale.getDefault().toLanguageTag() + "&q=" + URLEncoder.encode(q, "UTF-8")).openConnection();
            c.setConnectTimeout(2500);
            c.setReadTimeout(2500);
            if (c.getResponseCode() != 200) return null;
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] b = new byte[4096];
                for (int n; (n = in.read(b)) > 0 && o.size() < 65536; ) o.write(b, 0, n);
            }
            JSONArray a = new JSONArray(o.toString("UTF-8")).getJSONArray(1);
            List<String> l = new ArrayList<>();
            for (int i = 0; i < a.length() && l.size() < 7; i++) { String s = a.optString(i).trim(); if (!s.isEmpty()) l.add(s); }
            return l;
        } catch (java.io.IOException | org.json.JSONException | RuntimeException e) { return null; }
        finally { if (c != null) c.disconnect(); }
    }
    private Suggest() {}
}
