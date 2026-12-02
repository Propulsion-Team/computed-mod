package dev.propulsionteam.computed.client.editor;

import java.util.Map;

public final class Palette {
    private static final Map<String, Integer> CATEGORY = Map.of(
            "flow", 0xFF9A3F4B,
            "utility", 0xFF5A6B7A,
            "math", 0xFF2F6DA3,
            "logic", 0xFF7A4FA3,
            "state", 0xFF2F8A7A,
            "io", 0xFFB06A2C,
            "text", 0xFFA33F8F,
            "widgets", 0xFF3F8A4F,
            "world", 0xFF8A6A3A,
            "create", 0xFF6B6F78);

    public static final int BACKGROUND = 0x99101216;
    public static final int GRID = 0x14FFFFFF;
    public static final int BODY = 0xFF23272E;
    public static final int BOX = 0xFF14161A;
    public static final int TEXT = 0xFFB8C0CC;
    public static final int TEXT_BRIGHT = 0xFFFFFFFF;
    public static final int TEXT_DIM = 0xFF7F8794;
    public static final int ACCENT = 0xFF5CC8FF;
    public static final int SELECTION = 0xFFFFFFFF;
    public static final int MENU_BG = 0xF2181B20;
    public static final int MENU_BORDER = 0x44FFFFFF;
    public static final int MENU_HOVER = 0xFF3A6EA5;

    private Palette() {}

    public static int category(String name) {
        return CATEGORY.getOrDefault(name, 0xFF3A6EA5);
    }

    public static int alpha(int argb, int alpha) {
        return (alpha << 24) | (argb & 0x00FFFFFF);
    }
}
