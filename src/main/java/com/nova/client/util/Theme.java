package com.nova.client.util;

import com.nova.client.module.ModuleManager;
import com.nova.client.module.impl.ClickGuiModule;

public final class Theme {
    public static final String[] NAMES = {"Purple", "Blue", "Red", "Green", "Pink", "Orange", "Rainbow"};
    private static final int[] COLORS = {0xFF7C5CFF, 0xFF3B9CFF, 0xFFFF4D5E, 0xFF3DDC84, 0xFFFF5CAA, 0xFFFF9A3D};

    private Theme() {}

    public static int accent() { return accent(0); }

    /** index shifts the hue in Rainbow mode (for lists) */
    public static int accent(int index) {
        ClickGuiModule g = ModuleManager.get(ClickGuiModule.class);
        String t = g == null ? "Purple" : g.theme.get();
        if (t.equals("Rainbow")) {
            float hue = ((System.currentTimeMillis() % 5000L) / 5000f + index * 0.04f) % 1f;
            return hsb(hue, 0.55f, 1f);
        }
        for (int i = 0; i < COLORS.length; i++) if (NAMES[i].equals(t)) return COLORS[i];
        return COLORS[0];
    }

    public static float opacity() {
        ClickGuiModule g = ModuleManager.get(ClickGuiModule.class);
        return g == null ? 0.94f : g.opacity.getF();
    }

    /** rgb + panel opacity from settings */
    public static int bg(int rgb) {
        return ((int) (opacity() * 255) << 24) | (rgb & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        int r  = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g  = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static int hsb(float h, float s, float v) {
        float r, g, b;
        int i = (int) (h * 6);
        float f = h * 6 - i, p = v * (1 - s), q = v * (1 - f * s), t = v * (1 - (1 - f) * s);
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }
}
