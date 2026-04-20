package com.redlab.lyrex;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import androidx.core.content.ContextCompat;

public class BackgroundStyleManager {
    private static final String PREFS_NAME = "PerformanceSettings";
    private static final String KEY_BG_STYLE = "bg_style";
    private static final String KEY_BG_COLOR = "bg_color";
    private static final String KEY_CARD_COLOR = "card_color";
    private static final String KEY_CUSTOM_COLOR = "custom_color";
    private static final String KEY_FONT_BOLDNESS = "font_boldness";
    private static final String KEY_FONT_SIZE = "font_size";
    private static final String KEY_SCROLL_SPEED = "scroll_speed";
    private static final String KEY_AUTO_SCROLL = "auto_scroll";

    public enum BackgroundStyle {
        SOLID, GRADIENT, WAVE, CURVE,
        CIRCULAR_WAVES, DIAGONAL_STRIPES, RADIAL_GRADIENT,
        OVERLAPPING_CIRCLES, CORNER_BLEND, HORIZONTAL_GRADIENT,
        MULTI_GRADIENT, SUNSET
    }

    public enum BackgroundColor {
        BLACK, MAROON, BROWN, GREEN, PURPLE, VIOLET, SKYBLUE
    }

    public enum CardColorScheme {
        MUTED, VIBRANT, TRANSPARENT, CUSTOM
    }

    public enum FontBoldness {
        LIGHT, NORMAL, BOLD
    }

    private SharedPreferences prefs;
    private Context context;

    public BackgroundStyleManager(Context context) {
        this.context = context;
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    // Background Style
    public void setBackgroundStyle(BackgroundStyle style) {
        prefs.edit().putString(KEY_BG_STYLE, style.name()).apply();
    }

    public BackgroundStyle getBackgroundStyle() {
        String style = prefs.getString(KEY_BG_STYLE, BackgroundStyle.SOLID.name());
        return BackgroundStyle.valueOf(style);
    }

    // Background Color
    public void setBackgroundColor(BackgroundColor color) {
        prefs.edit().putString(KEY_BG_COLOR, color.name()).apply();
    }

    public BackgroundColor getBackgroundColor() {
        String color = prefs.getString(KEY_BG_COLOR, BackgroundColor.BLACK.name());
        return BackgroundColor.valueOf(color);
    }

    // Card Color Scheme
    public void setCardColorScheme(CardColorScheme scheme) {
        prefs.edit().putString(KEY_CARD_COLOR, scheme.name()).apply();
    }

    public CardColorScheme getCardColorScheme() {
        String scheme = prefs.getString(KEY_CARD_COLOR, CardColorScheme.MUTED.name());
        return CardColorScheme.valueOf(scheme);
    }

    // Custom Color
    public void setCustomColor(int color) {
        prefs.edit().putInt(KEY_CUSTOM_COLOR, color).apply();
    }

    public int getCustomColor() {
        return prefs.getInt(KEY_CUSTOM_COLOR, Color.WHITE);
    }

    // Font Boldness
    public void setFontBoldness(FontBoldness boldness) {
        prefs.edit().putString(KEY_FONT_BOLDNESS, boldness.name()).apply();
    }

    public FontBoldness getFontBoldness() {
        String boldness = prefs.getString(KEY_FONT_BOLDNESS, FontBoldness.NORMAL.name());
        return FontBoldness.valueOf(boldness);
    }

    // Font Size - NEW
    public void saveFontSize(float fontSize) {
        prefs.edit().putFloat(KEY_FONT_SIZE, fontSize).apply();
    }

    public float getSavedFontSize() {
        return prefs.getFloat(KEY_FONT_SIZE, 16f);
    }

    // Scroll Speed - NEW
    public void saveScrollSpeed(int speed) {
        prefs.edit().putInt(KEY_SCROLL_SPEED, speed).apply();
    }

    public int getSavedScrollSpeed() {
        return prefs.getInt(KEY_SCROLL_SPEED, 3);
    }

    // Auto Scroll - NEW
    public void saveAutoScrollEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_SCROLL, enabled).apply();
    }

    public boolean isAutoScrollEnabled() {
        return prefs.getBoolean(KEY_AUTO_SCROLL, true);
    }

    public int getBackgroundResource() {
        switch (getBackgroundStyle()) {
            case GRADIENT:
                return R.drawable.bg_gradient;
            case WAVE:
                return R.drawable.bg_wave;
            case CURVE:
                return R.drawable.bg_curve;
            case CIRCULAR_WAVES:
                return R.drawable.bg_circular_waves;
            case DIAGONAL_STRIPES:
                return R.drawable.bg_diagonal_stripes;
            case RADIAL_GRADIENT:
                return R.drawable.bg_radial_gradient;
            case OVERLAPPING_CIRCLES:
                return R.drawable.bg_overlapping_circles;
            case CORNER_BLEND:
                return R.drawable.bg_corner_blend;
            case HORIZONTAL_GRADIENT:
                return R.drawable.bg_horizontal_gradient;
            case MULTI_GRADIENT:
                return R.drawable.bg_multi_gradient;
            case SUNSET:
                return R.drawable.bg_sunset;
            case SOLID:
            default:
                return 0;
        }
    }

    public int getBackgroundColorInt() {
        BackgroundColor bgColor = getBackgroundColor();
        switch (bgColor) {
            case MAROON:
                return ContextCompat.getColor(context, R.color.bg_maroon);
            case BROWN:
                return ContextCompat.getColor(context, R.color.bg_brown);
            case GREEN:
                return ContextCompat.getColor(context, R.color.bg_green);
            case PURPLE:
                return ContextCompat.getColor(context, R.color.bg_purple);
            case VIOLET:
                return ContextCompat.getColor(context, R.color.bg_violet);
            case SKYBLUE:
                return ContextCompat.getColor(context, R.color.bg_skyblue);
            case BLACK:
            default:
                return Color.BLACK;
        }
    }

    public int getTextColor() {
        // Return white for black background, black for all others
        return getBackgroundColor() == BackgroundColor.BLACK ? Color.WHITE : Color.BLACK;
    }

    public int getCardColor() {
        CardColorScheme scheme = getCardColorScheme();
        switch (scheme) {
            case MUTED:
                return Color.parseColor("#F5F5F5");
            case VIBRANT:
                return Color.parseColor("#FFFFFF");
            case TRANSPARENT:
                return Color.TRANSPARENT;
            case CUSTOM:
                return getCustomColor();
            default:
                return Color.WHITE;
        }
    }

    public int getCardTextColor() {
        // Determine text color based on card background
        CardColorScheme scheme = getCardColorScheme();
        if (scheme == CardColorScheme.TRANSPARENT) {
            return getTextColor(); // Use background text color
        }
        return Color.BLACK; // Default for solid cards
    }
}