package com.example.vibehub;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Pengelola tema ganda VibeHub:
 * - Daylight Roastery (Light Mode - Cream & Espresso)
 * - Evening Espresso Lounge (Dark Mode - Dark Roast & Crema Brass)
 */
public final class ThemeHelper {

    public static final String KEY_DARK_MODE = "pref_cafe_dark_mode";

    private ThemeHelper() {}

    public static void applySavedTheme(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PengunjungActivity.PREFS_NAME, Context.MODE_PRIVATE);
        // Default: Light Cafe Mode (false) kecuali user pernah memilih Dark Mode, atau ikuti preferensi tersimpan
        if (prefs.contains(KEY_DARK_MODE)) {
            boolean isDark = prefs.getBoolean(KEY_DARK_MODE, false);
            int targetMode = isDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
            if (AppCompatDelegate.getDefaultNightMode() != targetMode) {
                AppCompatDelegate.setDefaultNightMode(targetMode);
            }
        }
    }

    public static boolean isDarkActive(Context context) {
        int uiMode = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static void toggleTheme(Context context) {
        boolean nextDark = !isDarkActive(context);
        context.getSharedPreferences(PengunjungActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_DARK_MODE, nextDark)
                .apply();
        AppCompatDelegate.setDefaultNightMode(
                nextDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
        );
    }
}
