package dev.propulsionteam.computed.graph;

public class Section {
    public static final int[] COLORS = {0xFF3A6EA5, 0xFF4E9A64, 0xFFB5651D, 0xFF8E5BB5, 0xFFB0455A, 0xFF5A6B7A};

    public String title;
    public float x;
    public float y;
    public float width;
    public float height;
    public int color;

    public Section(String title, float x, float y, float width, float height, int color) {
        this.title = title;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.color = Math.floorMod(color, COLORS.length);
    }

    public int argb() {
        return COLORS[color];
    }
}
