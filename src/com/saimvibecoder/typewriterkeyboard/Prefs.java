package com.saimvibecoder.typewriterkeyboard;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final float[] SCALE = {.92f, 1f, 1.1f};
    static final String[] SIZE_NAMES = {"Compact", "Medium", "Tall"};
    static final String[] MACHINES = {"Olivetti", "Hermes", "Smith Corona"};
    final SharedPreferences sp;
    boolean sound, vibrate, numberRow, autocorrect, ghost, suggest, learn, autocaps;
    int volume, theme, size, machine;

    Prefs(Context c) { sp = c.getSharedPreferences("settings", Context.MODE_PRIVATE); read(); }

    void read() {
        sound = sp.getBoolean("sound", true); vibrate = sp.getBoolean("vibrate", true); numberRow = sp.getBoolean("numberRow", false);
        autocorrect = sp.getBoolean("autocorrect", false); ghost = sp.getBoolean("ghost", false); suggest = sp.getBoolean("suggest", true);
        learn = sp.getBoolean("learn", true); autocaps = sp.getBoolean("autocaps", true);
        volume = sp.getInt("volume", 70);
        machine = Math.max(0, Math.min(2, sp.getInt("machine", 0)));
        theme = Math.max(0, Math.min(Look.THEMES.length - 1, sp.getInt("theme", 0)));
        size = Math.max(0, Math.min(2, sp.getInt("size", 1)));
    }
    void put(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); read(); }
    void put(String k, int v) { sp.edit().putInt(k, v).apply(); read(); }
}
