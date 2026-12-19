package com.kcs.screed;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Everything the user can change, in one preferences file. */
final class Store {
    final SharedPreferences p;

    Store(Context c) { p = c.getSharedPreferences("screed", Context.MODE_PRIVATE); }

    String get(String k, String d) { return p.getString(k, d); }
    void set(String k, String v) { p.edit().putString(k, v).apply(); }
    int num(String k, int d) { return p.getInt(k, d); }
    void num(String k, int v, boolean write) { p.edit().putInt(k, v).apply(); }
    void remove(String k) { p.edit().remove(k).apply(); }

    List<String> list(String k) {
        String s = p.getString(k, "");
        return s.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(s.split("\n")));
    }
    void list(String k, List<String> v) { set(k, String.join("\n", v)); }
}
