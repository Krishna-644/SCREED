package com.kcs.screed;

import android.content.ComponentName;
import android.graphics.Bitmap;
import android.os.UserHandle;

final class App {
    final ComponentName cn;
    final UserHandle user;
    final String key;      // component + "#" + user serial
    final String original; // label from the system
    String label;          // label shown (may be renamed)
    String glyph;          // Screed glyph, or null to use the converted icon
    Bitmap mask;           // alpha mask, tinted when drawn
    Bitmap maskLight;      // only for picture icons, which need inverting on white

    App(ComponentName cn, UserHandle user, String key, String original) {
        this.cn = cn;
        this.user = user;
        this.key = key;
        this.original = original;
        this.label = original;
    }

    String pkg() { return cn.getPackageName(); }

    /** Rail letter: A to Z, accents removed, everything else under #. */
    String letter() {
        String s = java.text.Normalizer.normalize(label.trim(), java.text.Normalizer.Form.NFD).toUpperCase(java.util.Locale.ROOT);
        if (s.isEmpty()) return "#";
        char c = s.charAt(0);
        return c >= 'A' && c <= 'Z' ? String.valueOf(c) : "#";
    }
}
