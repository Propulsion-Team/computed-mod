package dev.propulsionteam.computed.client.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Font;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;

public final class Menu {
    public record Item(String label, String detail, int color, boolean header, Runnable action) {
        public static Item header(String label, int color) {
            return new Item(label, "", color, true, null);
        }

        public static Item action(String label, String detail, int color, Runnable action) {
            return new Item(label, detail, color, false, action);
        }
    }

    private static final float WIDTH = 190f;
    private static final float ROW = 13f;
    private static final float SEARCH_HEIGHT = 16f;
    private static final int MAX_ROWS = 14;

    private final List<Item> items;
    private final boolean searchable;
    private final String hint;
    private String search = "";
    private float x;
    private float y;
    private int scroll;
    private int selected = -1;
    private List<Item> view;

    public Menu(List<Item> items, boolean searchable, String hint, float x, float y, float screenW, float screenH) {
        this.items = items;
        this.searchable = searchable;
        this.hint = hint;
        refilter();
        float height = height();
        this.x = Math.max(2, Math.min(x, screenW - WIDTH - 2));
        this.y = Math.max(2, Math.min(y, screenH - height - 2));
    }

    private void refilter() {
        String needle = search.toLowerCase(Locale.ROOT).trim();
        if (needle.isEmpty()) {
            view = new ArrayList<>(items);
        } else {
            view = new ArrayList<>();
            for (Item item : items) {
                if (!item.header() && (item.label().toLowerCase(Locale.ROOT).contains(needle)
                        || item.detail().toLowerCase(Locale.ROOT).contains(needle))) {
                    view.add(item);
                }
            }
        }
        scroll = 0;
        selected = -1;
        moveSelection(1);
    }

    private int visibleRows() {
        return Math.min(view.size(), MAX_ROWS);
    }

    private float height() {
        return (searchable ? SEARCH_HEIGHT : 0) + visibleRows() * ROW + 6;
    }

    private float listTop() {
        return y + (searchable ? SEARCH_HEIGHT : 0) + 3;
    }

    public boolean contains(double mx, double my) {
        return mx >= x && mx <= x + WIDTH && my >= y && my <= y + height();
    }

    private int rowAt(double mx, double my) {
        if (!contains(mx, my) || my < listTop()) {
            return -1;
        }
        int row = (int) ((my - listTop()) / ROW);
        int index = row + scroll;
        return row >= 0 && row < visibleRows() && index < view.size() ? index : -1;
    }

    public void hover(double mx, double my) {
        int index = rowAt(mx, my);
        if (index >= 0 && !view.get(index).header()) {
            selected = index;
        }
    }

    public boolean click(double mx, double my) {
        int index = rowAt(mx, my);
        if (index >= 0 && !view.get(index).header()) {
            view.get(index).action().run();
            return true;
        }
        return false;
    }

    public boolean activate() {
        if (selected >= 0 && selected < view.size() && !view.get(selected).header()) {
            view.get(selected).action().run();
            return true;
        }
        return false;
    }

    public void scroll(int delta) {
        int max = Math.max(0, view.size() - MAX_ROWS);
        scroll = Math.max(0, Math.min(max, scroll + delta));
    }

    public void moveSelection(int direction) {
        if (view.isEmpty()) {
            selected = -1;
            return;
        }
        int index = selected;
        for (int i = 0; i < view.size(); i++) {
            index = Math.floorMod(index + direction, view.size());
            if (!view.get(index).header()) {
                selected = index;
                if (selected < scroll) {
                    scroll = selected;
                } else if (selected >= scroll + MAX_ROWS) {
                    scroll = selected - MAX_ROWS + 1;
                }
                return;
            }
        }
    }

    public void type(char c) {
        if (searchable && c >= 32 && c != 127 && search.length() < 40) {
            search += c;
            refilter();
        }
    }

    public void backspace() {
        if (searchable && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            refilter();
        }
    }

    public void draw(Canvas canvas, Font font) {
        float height = height();
        try (Paint paint = new Paint().setAntiAlias(true)) {
            paint.setColor(Palette.MENU_BG);
            canvas.drawRRect(RRect.makeXYWH(x, y, WIDTH, height, 2f), paint);
            paint.setMode(PaintMode.STROKE).setStrokeWidth(1f).setColor(Palette.MENU_BORDER);
            canvas.drawRRect(RRect.makeXYWH(x + 0.5f, y + 0.5f, WIDTH - 1, height - 1, 1.5f), paint);
            paint.setMode(PaintMode.FILL);

            if (searchable) {
                paint.setColor(Palette.BOX);
                canvas.drawRect(Rect.makeXYWH(x + 3, y + 3, WIDTH - 6, SEARCH_HEIGHT - 4), paint);
                boolean empty = search.isEmpty();
                paint.setColor(empty ? Palette.TEXT_DIM : Palette.TEXT_BRIGHT);
                canvas.drawString(empty ? hint : search, x + 7, y + 13, font, paint);
                if (!empty) {
                    paint.setColor(Palette.ACCENT);
                    canvas.drawRect(Rect.makeXYWH(x + 8 + font.measureTextWidth(search), y + 5, 1f, 8f), paint);
                }
            }

            canvas.save();
            canvas.clipRect(Rect.makeXYWH(x, listTop() - 1, WIDTH, visibleRows() * ROW + 2));
            for (int i = 0; i < visibleRows(); i++) {
                Item item = view.get(i + scroll);
                float ry = listTop() + i * ROW;
                if (item.header()) {
                    paint.setColor(Palette.alpha(item.color(), 0x33));
                    canvas.drawRect(Rect.makeXYWH(x + 2, ry, WIDTH - 4, ROW), paint);
                    paint.setColor(Palette.TEXT_DIM);
                    canvas.drawString(item.label().toUpperCase(Locale.ROOT), x + 8, ry + 10, font, paint);
                    continue;
                }
                if (i + scroll == selected) {
                    paint.setColor(Palette.MENU_HOVER);
                    canvas.drawRect(Rect.makeXYWH(x + 2, ry, WIDTH - 4, ROW), paint);
                }
                paint.setColor(item.color());
                canvas.drawRect(Rect.makeXYWH(x + 6, ry + 3, 4, ROW - 6), paint);
                paint.setColor(Palette.TEXT_BRIGHT);
                canvas.drawString(item.label(), x + 14, ry + 10, font, paint);
                if (!item.detail().isEmpty()) {
                    paint.setColor(Palette.TEXT_DIM);
                    canvas.drawString(item.detail(), x + WIDTH - 6 - font.measureTextWidth(item.detail()), ry + 10, font,
                            paint);
                }
            }
            canvas.restore();

            if (view.size() > MAX_ROWS) {
                float trackHeight = visibleRows() * ROW;
                float thumb = Math.max(10, trackHeight * MAX_ROWS / view.size());
                float thumbY = listTop() + (trackHeight - thumb) * scroll / (view.size() - MAX_ROWS);
                paint.setColor(0x55FFFFFF);
                canvas.drawRect(Rect.makeXYWH(x + WIDTH - 3, thumbY, 2, thumb), paint);
            }
        }
    }
}
