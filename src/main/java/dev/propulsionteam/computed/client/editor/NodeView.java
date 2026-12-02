package dev.propulsionteam.computed.client.editor;

import java.util.ArrayList;
import java.util.List;

import dev.propulsionteam.computed.graph.ComputerGraph;
import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeData;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.FilterBlurMode;
import io.github.humbleui.skija.Font;
import io.github.humbleui.skija.MaskFilter;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import net.minecraft.client.resources.language.I18n;

public final class NodeView {
    public static final float RADIUS = 2f;
    public static final float WIDTH = 164f;
    public static final float HEADER = 16f;
    public static final float PAD = 8f;
    public static final float ROW = 14f;
    public static final float PORT_RADIUS = 3.5f;
    public static final float BOX_X = 56f;
    public static final float INPUT_BOX_WIDTH = 50f;

    public static final float LOD_DETAIL = 0.45f;
    public static final float LOD_PORTS = 0.28f;

    public enum Kind { INPUT, FIELD, SECTION }

    public static final class Editing {
        private final Kind kind;
        private final int owner;
        private final int index;
        private final StringBuilder text;
        public int caret;
        public int anchor;

        public Editing(Kind kind, int owner, int index, String initial) {
            this.kind = kind;
            this.owner = owner;
            this.index = index;
            this.text = new StringBuilder(initial);
            this.anchor = 0;
            this.caret = initial.length();
        }

        public Kind kind() {
            return kind;
        }

        public int owner() {
            return owner;
        }

        public int index() {
            return index;
        }

        public StringBuilder text() {
            return text;
        }

        public boolean hasSelection() {
            return caret != anchor;
        }

        public int selStart() {
            return Math.min(caret, anchor);
        }

        public int selEnd() {
            return Math.max(caret, anchor);
        }
    }

    private float width = WIDTH;
    private float boxX = BOX_X;
    private float inputBoxW = INPUT_BOX_WIDTH;
    private boolean measured;

    public float x;
    public float y;
    public double[] live;

    private final NodeData data;
    private final int index;
    private final ComputerGraph graph;
    private final String title;
    private final int headerColor;
    private final List<String> inputLabels = new ArrayList<>();
    private final List<String> outputLabels = new ArrayList<>();
    private final List<String> fieldLabels = new ArrayList<>();

    public NodeView(NodeData data, int index, ComputerGraph graph) {
        this.data = data;
        this.index = index;
        this.graph = graph;
        this.x = data.x;
        this.y = data.y;
        NodeType type = data.type;
        this.title = I18n.get(type.translationKey());
        this.headerColor = Palette.category(type.category());
        for (NodeType.Port port : type.inputs()) {
            inputLabels.add(I18n.get(type.labelKey(port.name())));
        }
        for (NodeType.OutPort port : type.outputs()) {
            outputLabels.add(I18n.get(type.labelKey(port.name())));
        }
        for (FieldDef field : type.fields()) {
            fieldLabels.add(I18n.get(type.labelKey(field.name())));
        }
    }

    public void measure(Font font) {
        float old = font.getSize();
        font.setSize(8);
        float labelW = 0;
        for (int i = 0; i < data.type.inputs().size(); i++) {
            if (data.type.inputs().get(i).type().editable()) {
                labelW = Math.max(labelW, font.measureTextWidth(inputLabels.get(i)));
            }
        }
        for (String label : fieldLabels) {
            labelW = Math.max(labelW, font.measureTextWidth(label));
        }
        float sharedOut = 0;
        for (int i = 0; i < data.type.outputs().size(); i++) {
            if (i < data.type.inputs().size() && data.type.inputs().get(i).type().editable()) {
                sharedOut = Math.max(sharedOut, font.measureTextWidth(outputLabels.get(i)) + 6f);
            }
        }
        boxX = Math.max(BOX_X, PAD - 1 + labelW + 6f);
        float needed = boxX + Math.max(inputBoxW + sharedOut, 56f) + PAD;
        needed = Math.max(needed, PAD * 2 + font.measureTextWidth(title));
        width = Math.max(WIDTH, needed);
        font.setSize(old);
        measured = true;
    }

    public NodeData data() {
        return data;
    }

    public int index() {
        return index;
    }

    public float width() {
        return width;
    }

    public void commitPosition() {
        data.x = x;
        data.y = y;
    }

    private int portRows() {
        return Math.max(data.type.inputs().size(), data.type.outputs().size());
    }

    private float rowsTop() {
        return y + HEADER + 4f;
    }

    private float portY(int row) {
        return rowsTop() + row * ROW;
    }

    private List<Integer> visibleFields() {
        List<Integer> visible = new ArrayList<>();
        for (int i = 0; i < data.fields.length; i++) {
            if (data.fieldVisible(i)) {
                visible.add(i);
            }
        }
        return visible;
    }

    private boolean hasLiveRow() {
        String name = data.type.name();
        return name.equals("display") || name.equals("rgb_preview");
    }

    private float fieldsTop() {
        return rowsTop() + portRows() * ROW + 2f;
    }

    public float height() {
        float h = fieldsTop() + visibleFields().size() * ROW + (hasLiveRow() ? ROW : 0f) + 6f - y;
        return Math.max(h, HEADER + 24f);
    }

    public boolean contains(double px, double py) {
        return px >= x && px <= x + width && py >= y && py <= y + height();
    }

    public boolean intersects(float left, float top, float right, float bottom) {
        return x < right && x + width > left && y < bottom && y + height() > top;
    }

    public boolean headerContains(double px, double py) {
        return px >= x && px <= x + width && py >= y && py <= y + HEADER;
    }

    public float inputX(int port) {
        return x;
    }

    public float inputY(int port) {
        return portY(port) + ROW / 2f;
    }

    public float outputX(int port) {
        return x + width;
    }

    public float outputY(int port) {
        return portY(port) + ROW / 2f;
    }

    public int inputAt(double px, double py, float radius) {
        for (int i = 0; i < data.type.inputs().size(); i++) {
            if (Math.hypot(px - inputX(i), py - inputY(i)) <= radius) {
                return i;
            }
        }
        return -1;
    }

    public int outputAt(double px, double py, float radius) {
        for (int i = 0; i < data.type.outputs().size(); i++) {
            if (Math.hypot(px - outputX(i), py - outputY(i)) <= radius) {
                return i;
            }
        }
        return -1;
    }

    public int inputBoxAt(double px, double py) {
        for (int i = 0; i < data.type.inputs().size(); i++) {
            if (data.type.inputs().get(i).type().editable() && graph.inputConnection(index, i) == null
                    && px >= x + boxX && px <= x + boxX + inputBoxW
                    && py >= portY(i) + 1 && py <= portY(i) + ROW - 1) {
                return i;
            }
        }
        return -1;
    }

    public int fieldAt(double px, double py) {
        List<Integer> visible = visibleFields();
        for (int row = 0; row < visible.size(); row++) {
            float top = fieldsTop() + row * ROW;
            if (px >= x + boxX && px <= x + width - PAD && py >= top + 1 && py <= top + ROW - 1) {
                return visible.get(row);
            }
        }
        return -1;
    }

    public boolean inEditBox(Editing ed, double px, double py) {
        if (ed.kind() == Kind.INPUT) {
            return inputBoxAt(px, py) == ed.index();
        }
        return ed.kind() == Kind.FIELD && fieldAt(px, py) == ed.index();
    }

    public int caretAt(Editing ed, Font font, double px) {
        float bw = ed.kind() == Kind.INPUT ? inputBoxW : width - boxX - PAD;
        float textLeft = x + boxX + 3f;
        float room = bw - 7f;
        String text = ed.text().toString();
        float caretPx = font.measureTextWidth(text.substring(0, Math.min(ed.caret, text.length())));
        float offset = Math.min(0f, room - caretPx - 2f);
        double local = px - (textLeft + offset);
        int best = 0;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i <= text.length(); i++) {
            double distance = Math.abs(font.measureTextWidth(text.substring(0, i)) - local);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    public void draw(Canvas canvas, Font font, Editing editing, boolean selected, float zoom) {
        if (!measured) {
            measure(font);
        }
        float h = height();
        RRect body = RRect.makeXYWH(x, y, width, h, RADIUS);
        try (Paint paint = new Paint().setAntiAlias(true)) {
            try (MaskFilter blur = MaskFilter.makeBlur(FilterBlurMode.NORMAL, 4)) {
                paint.setMaskFilter(blur).setColor(0x99000000);
                canvas.save();
                canvas.translate(0, 2);
                canvas.drawRRect(body, paint);
                canvas.restore();
                paint.setMaskFilter(null);
            }

            paint.setColor(Palette.BODY);
            canvas.drawRRect(body, paint);

            canvas.save();
            canvas.clipRRect(body, true);
            paint.setColor(headerColor);
            canvas.drawRect(Rect.makeXYWH(x, y, width, HEADER), paint);
            canvas.restore();

            if (zoom < LOD_DETAIL) {
                drawFar(canvas, paint, font, h, zoom);
            } else {
                paint.setColor(Palette.TEXT_BRIGHT);
                canvas.drawString(title, x + PAD, y + 11, font, paint);
                drawPorts(canvas, paint, font, editing);
                drawFields(canvas, paint, font, editing);
                drawLive(canvas, paint, font, h);
            }

            paint.setMode(PaintMode.STROKE).setStrokeWidth(selected ? 1.5f : 1f)
                    .setColor(selected ? Palette.SELECTION : 0x33FFFFFF);
            canvas.drawRRect(RRect.makeXYWH(x + 0.5f, y + 0.5f, width - 1f, h - 1f, RADIUS - 0.5f), paint);
            paint.setMode(PaintMode.FILL);
        }
    }

    private void drawFar(Canvas canvas, Paint paint, Font font, float h, float zoom) {
        float base = font.getSize();
        font.setSize(8);
        float natural = Math.max(1f, font.measureTextWidth(title));
        float size = Math.min(7f / zoom, (width - 16f) / natural * 8f);
        size = Math.max(4f, Math.min(size, h * 0.5f - 4f));
        float bar = Math.min(h, size + 10f);
        canvas.save();
        canvas.clipRect(Rect.makeXYWH(x, y, width, h));
        paint.setColor(headerColor);
        canvas.drawRect(Rect.makeXYWH(x, y, width, bar), paint);
        font.setSize(size);
        float w = font.measureTextWidth(title);
        paint.setColor(Palette.TEXT_BRIGHT);
        canvas.drawString(title, x + (width - w) / 2f, y + bar / 2f + size * 0.35f, font, paint);
        canvas.restore();
        font.setSize(base);
        if (zoom >= LOD_PORTS) {
            for (int i = 0; i < data.type.inputs().size(); i++) {
                drawPort(canvas, paint, inputX(i), inputY(i), data.type.inputs().get(i).type().color(),
                        graph.inputConnection(index, i) != null);
            }
            for (int i = 0; i < data.type.outputs().size(); i++) {
                drawPort(canvas, paint, outputX(i), outputY(i), data.type.outputs().get(i).type().color(),
                        isConnectedOutput(i));
            }
        }
    }

    private void drawLive(Canvas canvas, Paint paint, Font font, float h) {
        if (!hasLiveRow()) {
            return;
        }
        float top = y + h - ROW - 4f;
        paint.setColor(Palette.BOX);
        canvas.drawRRect(RRect.makeXYWH(x + PAD, top, width - PAD * 2, ROW - 2, 1f), paint);
        if (live == null || live.length == 0) {
            paint.setColor(Palette.TEXT_DIM);
            canvas.drawString("-", x + PAD + 4, top + ROW - 5, font, paint);
        } else if (live.length >= 3) {
            int r = (int) Math.max(0, Math.min(255, live[0]));
            int g = (int) Math.max(0, Math.min(255, live[1]));
            int b = (int) Math.max(0, Math.min(255, live[2]));
            paint.setColor(0xFF000000 | (r << 16) | (g << 8) | b);
            canvas.drawRect(Rect.makeXYWH(x + PAD + 1, top + 1, width - PAD * 2 - 2, ROW - 4), paint);
        } else {
            paint.setColor(0xFF7BE08A);
            canvas.drawString(PortType.format(live[0]), x + PAD + 4, top + ROW - 5, font, paint);
        }
    }

    private void drawPort(Canvas canvas, Paint paint, float px, float py, int color, boolean connected) {
        if (connected) {
            paint.setMode(PaintMode.FILL).setColor(color);
            canvas.drawCircle(px, py, PORT_RADIUS, paint);
        } else {
            paint.setMode(PaintMode.FILL).setColor(Palette.BODY);
            canvas.drawCircle(px, py, PORT_RADIUS, paint);
            paint.setMode(PaintMode.STROKE).setStrokeWidth(1.2f).setColor(color);
            canvas.drawCircle(px, py, PORT_RADIUS - 0.3f, paint);
            paint.setMode(PaintMode.FILL);
        }
    }

    private void drawPorts(Canvas canvas, Paint paint, Font font, Editing editing) {
        for (int i = 0; i < data.type.inputs().size(); i++) {
            NodeType.Port port = data.type.inputs().get(i);
            boolean connected = graph.inputConnection(index, i) != null;
            drawPort(canvas, paint, inputX(i), inputY(i), port.type().color(), connected);
            paint.setColor(Palette.TEXT);
            canvas.drawString(inputLabels.get(i), x + PAD - 1, portY(i) + 10, font, paint);
            if (port.type().editable() && !connected) {
                boolean active = editing != null && editing.kind() == Kind.INPUT && editing.owner() == index
                        && editing.index() == i;
                String text = active ? editing.text().toString() : data.inputs[i];
                int tint = port.type() == PortType.BOOLEAN
                        ? ("true".equals(data.inputs[i]) ? 0xFF7BE08A : 0xFFE5606E)
                        : Palette.TEXT_BRIGHT;
                drawBox(canvas, paint, font, x + boxX, portY(i) + 1, inputBoxW, ROW - 2, text, active ? editing : null, tint, -1);
            }
        }
        for (int i = 0; i < data.type.outputs().size(); i++) {
            NodeType.OutPort port = data.type.outputs().get(i);
            drawPort(canvas, paint, outputX(i), outputY(i), port.type().color(), isConnectedOutput(i));
            paint.setColor(Palette.TEXT);
            String label = outputLabels.get(i);
            canvas.drawString(label, x + width - PAD + 1 - font.measureTextWidth(label), portY(i) + 10, font, paint);
        }
    }

    private boolean isConnectedOutput(int port) {
        for (var connection : graph.connections()) {
            if (connection.fromNode() == index && connection.fromPort() == port) {
                return true;
            }
        }
        return false;
    }

    private void drawFields(Canvas canvas, Paint paint, Font font, Editing editing) {
        List<Integer> visible = visibleFields();
        for (int row = 0; row < visible.size(); row++) {
            int field = visible.get(row);
            FieldDef def = data.type.fields().get(field);
            float top = fieldsTop() + row * ROW;
            paint.setColor(Palette.TEXT);
            canvas.drawString(fieldLabels.get(field), x + PAD - 1, top + 10, font, paint);
            boolean active = editing != null && editing.kind() == Kind.FIELD && editing.owner() == index
                    && editing.index() == field;
            String text = active ? editing.text().toString() : data.fields[field];
            int swatch = -1;
            if (def.kind() == FieldDef.Kind.COLOR && !active) {
                try {
                    swatch = (int) Long.parseLong(data.fields[field]);
                } catch (NumberFormatException ignored) {
                }
            }
            int tint = def.kind() == FieldDef.Kind.BOOLEAN
                    ? ("true".equals(text) ? 0xFF7BE08A : 0xFFE5606E)
                    : Palette.TEXT_BRIGHT;
            drawBox(canvas, paint, font, x + boxX, top + 1, width - boxX - PAD, ROW - 2, text, active ? editing : null, tint, swatch);
        }
    }

    private void drawBox(Canvas canvas, Paint paint, Font font, float bx, float by, float bw, float bh,
            String text, Editing ed, int tint, int swatch) {
        boolean active = ed != null;
        paint.setColor(Palette.BOX);
        canvas.drawRRect(RRect.makeXYWH(bx, by, bw, bh, 1f), paint);
        paint.setMode(PaintMode.STROKE).setStrokeWidth(1f).setColor(active ? Palette.ACCENT : 0x33FFFFFF);
        canvas.drawRRect(RRect.makeXYWH(bx + 0.5f, by + 0.5f, bw - 1f, bh - 1f, 1f), paint);
        paint.setMode(PaintMode.FILL);

        float textLeft = bx + 3;
        if (swatch != -1) {
            paint.setColor(swatch | 0xFF000000);
            canvas.drawRect(Rect.makeXYWH(bx + 2, by + 2, bh - 4, bh - 4), paint);
            textLeft = bx + bh + 1;
        }

        canvas.save();
        canvas.clipRect(Rect.makeXYWH(bx + 1, by + 1, bw - 2, bh - 2));
        float room = bw - (textLeft - bx) - 4f;
        float caretPx = 0;
        float offset = 0;
        if (active) {
            caretPx = font.measureTextWidth(text.substring(0, Math.min(ed.caret, text.length())));
            offset = Math.min(0f, room - caretPx - 2f);
            if (ed.hasSelection()) {
                float from = font.measureTextWidth(text.substring(0, Math.min(ed.selStart(), text.length())));
                float to = font.measureTextWidth(text.substring(0, Math.min(ed.selEnd(), text.length())));
                paint.setColor(0xAA3A6EA5);
                canvas.drawRect(Rect.makeXYWH(textLeft + offset + from, by + 2, Math.max(1f, to - from), bh - 4), paint);
            }
        }
        paint.setColor(tint);
        canvas.drawString(text, textLeft + offset, by + bh - 3, font, paint);
        if (active) {
            paint.setColor(Palette.ACCENT);
            canvas.drawRect(Rect.makeXYWH(textLeft + offset + caretPx, by + 2, 1f, bh - 4), paint);
        }
        canvas.restore();
    }
}
