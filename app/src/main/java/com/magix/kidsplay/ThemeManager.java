package com.magix.kidsplay;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

public final class ThemeManager {
    public static final String SPACE = "space";
    public static final String MAGIC = "magic";
    public static final class Palette {
        public final int background, primary, secondary, accent, surface, text;
        Palette(int bg, int p, int s, int a, int surface, int text) {
            this.background=bg; this.primary=p; this.secondary=s; this.accent=a; this.surface=surface; this.text=text;
        }
    }
    private ThemeManager() { }
    public static String current(Context context) {
        return context.getSharedPreferences("kidsplay_parent", Context.MODE_PRIVATE).getString("theme", SPACE);
    }
    public static boolean isMagic(Context context) { return MAGIC.equals(current(context)); }
    public static Palette palette(Context context) {
        if (isMagic(context)) return new Palette(Color.rgb(48,20,48), Color.rgb(174,65,135),
            Color.rgb(119,76,165), Color.rgb(255,174,218), Color.rgb(79,35,76), Color.WHITE);
        return new Palette(Color.rgb(16,26,53), Color.rgb(27,105,154),
            Color.rgb(35,133,119), Color.rgb(99,190,224), Color.rgb(28,47,82), Color.WHITE);
    }
}
