package dev.propulsionteam.computed.client;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.lwjgl.glfw.GLFW;

import dev.propulsionteam.computed.Computed;
import dev.propulsionteam.computed.client.editor.Menu;
import dev.propulsionteam.computed.client.editor.NodeView;
import dev.propulsionteam.computed.client.editor.Palette;
import dev.propulsionteam.computed.client.skia.SkiaLayer;
import dev.propulsionteam.computed.graph.ComputerGraph;
import dev.propulsionteam.computed.graph.Connection;
import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeData;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.NodeTypes;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.Section;
import dev.propulsionteam.computed.graph.edit.GraphEdit;
import dev.propulsionteam.computed.network.CloseComputerPayload;
import dev.propulsionteam.computed.network.EditGraphPayload;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Data;
import io.github.humbleui.skija.Font;
import io.github.humbleui.skija.FontEdging;
import io.github.humbleui.skija.FontHinting;
import io.github.humbleui.skija.FontMgr;
import io.github.humbleui.skija.FontStyle;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.skija.PaintStrokeCap;
import io.github.humbleui.skija.Path;
import io.github.humbleui.skija.PathBuilder;
import io.github.humbleui.skija.PathEffect;
import io.github.humbleui.skija.Typeface;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

public class ComputerScreen extends Screen {
    private static final float GRAB_RADIUS = 7f;
    private static final float DROP_RADIUS = 11f;
    private static final float MIN_ZOOM = 0.2f;
    private static final float MAX_ZOOM = 3f;
    private static final float SECTION_TITLE = 18f;
    private static final float SECTION_HANDLE = 12f;
    private static final long FRAME_MS = 33;

    private enum Mode { NONE, PAN, DRAG_NODES, LINK, MARQUEE, DRAG_SECTION, RESIZE_SECTION, TEXT }

    private record Link(boolean fromOutput, int node, int port, PortType type) {
    }

    private final BlockPos pos;
    private final ComputerGraph graph;
    private final List<NodeView> views = new ArrayList<>();
    private final Set<Integer> selected = new LinkedHashSet<>();
    private final Set<Integer> selectedSections = new LinkedHashSet<>();

    private SkiaLayer layer;
    private Typeface typeface;
    private Font font;

    private float panX = 40;
    private float panY = 40;
    private float zoom = 1f;

    private Mode mode = Mode.NONE;
    private double mouseX;
    private double mouseY;
    private double pressX;
    private double pressY;
    private boolean rightDown;
    private boolean rightMoved;
    private boolean spaceDown;

    private List<NodeView> dragNodes = List.of();
    private float[] dragStartX = new float[0];
    private float[] dragStartY = new float[0];
    private float dragWorldX;
    private float dragWorldY;
    private Link link;
    private float marqueeX;
    private float marqueeY;
    private int sectionIndex = -1;
    private float sectionStartX;
    private float sectionStartY;
    private float sectionStartW;
    private float sectionStartH;
    private List<NodeView> sectionNodes = List.of();

    private NodeView.Editing editing;
    private Menu menu;
    private String toast = "";
    private long toastUntil;
    private long lastPaint;
    private long lastClick;
    private int lastClickSection = -1;

    public ComputerScreen(BlockPos pos, ComputerGraph graph) {
        super(Component.translatable("block.computed.computer"));
        this.pos = pos;
        this.graph = graph;
        rebuild();
    }

    private java.util.Map<Integer, double[]> live = java.util.Map.of();

    public void setLive(BlockPos from, java.util.Map<Integer, double[]> values) {
        if (from.equals(pos)) {
            live = values;
            if (layer != null) {
                layer.markDirty();
            }
        }
    }

    private void rebuild() {
        views.clear();
        for (int i = 0; i < graph.nodes().size(); i++) {
            views.add(new NodeView(graph.nodes().get(i), i, graph));
        }
        if (font != null) {
            for (NodeView view : views) {
                view.measure(font);
            }
        }
        selected.removeIf(i -> i >= views.size());
        selectedSections.removeIf(i -> i >= graph.sections().size());
        mode = Mode.NONE;
        link = null;
        editing = null;
        dragNodes = List.of();
    }

    @Override
    protected void init() {
        if (layer == null) {
            layer = new SkiaLayer();
            typeface = loadTypeface();
            font = new Font(typeface, 8);
            font.setSubpixel(true);
            font.setMetricsLinear(true);
            font.setBaselineSnapped(false);
            font.setHinting(FontHinting.NONE);
            font.setEdging(FontEdging.SUBPIXEL_ANTI_ALIAS);
            for (NodeView view : views) {
                view.measure(font);
            }
        }
        layer.markDirty();
    }

    private static Typeface loadTypeface() {
        ResourceLocation path = ResourceLocation.fromNamespaceAndPath(Computed.MODID, "fonts/medeomono.ttf");
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(path)) {
            return FontMgr.getDefault().makeFromData(Data.makeFromBytes(in.readAllBytes()));
        } catch (IOException e) {
            Computed.LOGGER.warn("Sawith Mono font unavailable, using default", e);
            return FontMgr.getDefault().matchFamilyStyle(null, FontStyle.NORMAL);
        }
    }

    // ------------------------------------------------------------------ editing plumbing

    private boolean apply(GraphEdit edit) {
        if (edit.apply(graph)) {
            PacketDistributor.sendToServer(new EditGraphPayload(pos, edit));
            return true;
        }
        return false;
    }

    private static final int HISTORY_LIMIT = 64;
    private final java.util.ArrayDeque<byte[]> undoStack = new java.util.ArrayDeque<>();
    private final java.util.ArrayDeque<byte[]> redoStack = new java.util.ArrayDeque<>();

    private boolean send(List<GraphEdit> edits) {
        byte[] before = graph.toBytes();
        boolean any = false;
        boolean structural = false;
        for (GraphEdit edit : edits) {
            if (apply(edit)) {
                any = true;
                if (edit.structural()) {
                    structural = true;
                }
            }
        }
        if (any && !java.util.Arrays.equals(before, graph.toBytes())) {
            undoStack.push(before);
            while (undoStack.size() > HISTORY_LIMIT) {
                undoStack.removeLast();
            }
            redoStack.clear();
        }
        if (structural) {
            rebuild();
        }
        layer.markDirty();
        return any;
    }

    private void travel(java.util.ArrayDeque<byte[]> from, java.util.ArrayDeque<byte[]> to) {
        commitEditing();
        if (from.isEmpty()) {
            return;
        }
        byte[] target = from.peek();
        byte[] current = graph.toBytes();
        if (target.length > GraphEdit.MAX_IMPORT_BYTES) {
            toast(I18n.get("computed.editor.too_large"));
            return;
        }
        if (apply(new GraphEdit.ReplaceGraph(target))) {
            from.pop();
            to.push(current);
            while (to.size() > HISTORY_LIMIT) {
                to.removeLast();
            }
            selected.clear();
            rebuild();
            layer.markDirty();
        }
    }

    private void undo() {
        travel(undoStack, redoStack);
    }

    private void redo() {
        travel(redoStack, undoStack);
    }

    private void send(GraphEdit edit) {
        send(List.of(edit));
    }

    private void toast(String text) {
        toast = text;
        toastUntil = System.currentTimeMillis() + 2600;
        layer.markDirty();
    }

    // ------------------------------------------------------------------ coordinates

    private float toWorldX(double sx) {
        return (float) ((sx - panX) / zoom);
    }

    private float toWorldY(double sy) {
        return (float) ((sy - panY) / zoom);
    }

    private NodeView nodeAt(double wx, double wy) {
        for (int i = views.size() - 1; i >= 0; i--) {
            if (views.get(i).contains(wx, wy)) {
                return views.get(i);
            }
        }
        return null;
    }

    private float titleSize(Section s) {
        if (zoom >= NodeView.LOD_DETAIL) {
            return 8f;
        }
        font.setSize(8);
        float natural = Math.max(1f, font.measureTextWidth(s.title));
        float size = Math.min(7f / zoom, (s.width - 20f) / natural * 8f);
        return Math.max(4f, Math.min(size, s.height * 0.4f));
    }

    private float titleBar(Section s) {
        if (zoom >= NodeView.LOD_DETAIL) {
            return SECTION_TITLE;
        }
        return Math.min(s.height, Math.max(SECTION_TITLE, titleSize(s) + 10f));
    }

    private int sectionTitleAt(double wx, double wy) {
        for (int i = graph.sections().size() - 1; i >= 0; i--) {
            Section s = graph.sections().get(i);
            if (wx >= s.x && wx <= s.x + s.width && wy >= s.y && wy <= s.y + titleBar(s)) {
                return i;
            }
        }
        return -1;
    }

    private int sectionHandleAt(double wx, double wy) {
        for (int i = graph.sections().size() - 1; i >= 0; i--) {
            Section s = graph.sections().get(i);
            if (wx >= s.x + s.width - SECTION_HANDLE && wx <= s.x + s.width
                    && wy >= s.y + s.height - SECTION_HANDLE && wy <= s.y + s.height) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ rendering

    private final java.util.Map<Integer, Long> cursors = new java.util.HashMap<>();
    private int cursorShape = GLFW.GLFW_ARROW_CURSOR;

    private void applyCursor(int shape) {
        if (shape == cursorShape || minecraft == null) {
            return;
        }
        cursorShape = shape;
        long handle = shape == GLFW.GLFW_ARROW_CURSOR
                ? 0L
                : cursors.computeIfAbsent(shape, GLFW::glfwCreateStandardCursor);
        GLFW.glfwSetCursor(minecraft.getWindow().getWindow(), handle);
    }

    private void releaseCursors() {
        if (minecraft != null) {
            GLFW.glfwSetCursor(minecraft.getWindow().getWindow(), 0L);
        }
        for (long handle : cursors.values()) {
            if (handle != 0L) {
                GLFW.glfwDestroyCursor(handle);
            }
        }
        cursors.clear();
        cursorShape = GLFW.GLFW_ARROW_CURSOR;
    }

    private int desiredCursor(double mx, double my) {
        if (menu != null) {
            return menu.contains(mx, my) ? GLFW.GLFW_POINTING_HAND_CURSOR : GLFW.GLFW_ARROW_CURSOR;
        }
        switch (mode) {
            case DRAG_NODES, DRAG_SECTION, PAN:
                return GLFW.GLFW_RESIZE_ALL_CURSOR;
            case RESIZE_SECTION:
                return GLFW.GLFW_RESIZE_NWSE_CURSOR;
            case LINK, MARQUEE:
                return GLFW.GLFW_CROSSHAIR_CURSOR;
            case TEXT:
                return GLFW.GLFW_IBEAM_CURSOR;
            default:
                break;
        }
        if (rightDown && rightMoved) {
            return GLFW.GLFW_RESIZE_ALL_CURSOR;
        }
        if (spaceDown) {
            return GLFW.GLFW_RESIZE_ALL_CURSOR;
        }
        float wx = toWorldX(mx);
        float wy = toWorldY(my);
        NodeView view = nodeAt(wx, wy);
        if (view != null) {
            float grab = GRAB_RADIUS / zoom;
            if (view.outputAt(wx, wy, grab) >= 0 || view.inputAt(wx, wy, grab) >= 0) {
                return GLFW.GLFW_CROSSHAIR_CURSOR;
            }
            int box = view.inputBoxAt(wx, wy);
            if (box >= 0) {
                return view.data().type.inputs().get(box).type() == PortType.BOOLEAN
                        ? GLFW.GLFW_POINTING_HAND_CURSOR
                        : GLFW.GLFW_IBEAM_CURSOR;
            }
            int field = view.fieldAt(wx, wy);
            if (field >= 0) {
                return view.data().type.fields().get(field).cycles()
                        ? GLFW.GLFW_POINTING_HAND_CURSOR
                        : GLFW.GLFW_IBEAM_CURSOR;
            }
            return GLFW.GLFW_ARROW_CURSOR;
        }
        if (sectionHandleAt(wx, wy) >= 0) {
            return GLFW.GLFW_RESIZE_NWSE_CURSOR;
        }
        if (sectionTitleAt(wx, wy) >= 0) {
            return GLFW.GLFW_POINTING_HAND_CURSOR;
        }
        return GLFW.GLFW_ARROW_CURSOR;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        applyCursor(desiredCursor(mouseX, mouseY));
        long now = System.currentTimeMillis();
        boolean animating = !graph.connections().isEmpty() || now < toastUntil;
        if (animating && now - lastPaint >= FRAME_MS) {
            layer.markDirty();
        }
        double scale = minecraft.getWindow().getGuiScale();
        layer.resize(minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight());
        if (layer.isDirty()) {
            lastPaint = now;
            layer.paint(canvas -> {
                canvas.scale((float) scale, (float) scale);
                draw(canvas, width, height, now);
            });
        }
        layer.blit(graphics, width, height);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    private void draw(Canvas canvas, float w, float h, long now) {
        try (Paint paint = new Paint().setAntiAlias(true)) {
            paint.setColor(Palette.BACKGROUND);
            canvas.drawRect(Rect.makeWH(w, h), paint);
        }

        canvas.save();
        canvas.translate(panX, panY);
        canvas.scale(zoom, zoom);
        drawGrid(canvas, w, h);
        for (int i = 0; i < graph.sections().size(); i++) {
            drawSection(canvas, i);
        }
        drawWires(canvas, now);
        for (NodeView view : views) {
            view.live = live.get(view.index());
            view.draw(canvas, font, editing, selected.contains(view.index()), zoom);
        }
        if (mode == Mode.MARQUEE) {
            drawMarquee(canvas);
        }
        canvas.restore();

        try (Paint paint = new Paint().setAntiAlias(true)) {
            paint.setColor(Palette.TEXT_DIM);
            String zoomText = Math.round(zoom * 100) + "%";
            canvas.drawString(zoomText, w - 8 - font.measureTextWidth(zoomText), h - 8, font, paint);
        }
        if (menu != null) {
            menu.draw(canvas, font);
        }
        if (now < toastUntil) {
            drawToast(canvas, w, h, now);
        }
    }

    private void drawGrid(Canvas canvas, float w, float h) {
        float spacing = zoom < 0.6f ? 64f : 16f;
        float left = -panX / zoom;
        float top = -panY / zoom;
        float right = (w - panX) / zoom;
        float bottom = (h - panY) / zoom;
        try (Paint paint = new Paint().setColor(Palette.GRID).setStrokeWidth(1f / zoom)) {
            for (float x = (float) Math.floor(left / spacing) * spacing; x <= right; x += spacing) {
                canvas.drawLine(x, top, x, bottom, paint);
            }
            for (float y = (float) Math.floor(top / spacing) * spacing; y <= bottom; y += spacing) {
                canvas.drawLine(left, y, right, y, paint);
            }
        }
    }

    private void drawSection(Canvas canvas, int index) {
        Section s = graph.sections().get(index);
        int color = s.argb();
        try (Paint paint = new Paint().setAntiAlias(true)) {
            RRect body = RRect.makeXYWH(s.x, s.y, s.width, s.height, 3f);
            paint.setColor(Palette.alpha(color, 0x22));
            canvas.drawRRect(body, paint);
            canvas.save();
            canvas.clipRRect(body, true);
            paint.setColor(Palette.alpha(color, 0x77));
            canvas.drawRect(Rect.makeXYWH(s.x, s.y, s.width, titleBar(s)), paint);
            canvas.restore();
            boolean chosen = renderFilter == null && selectedSections.contains(index);
            paint.setMode(PaintMode.STROKE).setStrokeWidth(chosen ? 2f : 1f)
                    .setColor(chosen ? Palette.SELECTION : Palette.alpha(color, 0xAA));
            canvas.drawRRect(RRect.makeXYWH(s.x + 0.5f, s.y + 0.5f, s.width - 1, s.height - 1, 3f), paint);
            paint.setMode(PaintMode.FILL);

            boolean active = editing != null && editing.kind() == NodeView.Kind.SECTION && editing.index() == index;
            String title = active ? editing.text().toString() : s.title;
            paint.setColor(Palette.TEXT_BRIGHT);
            if (zoom < NodeView.LOD_DETAIL) {
                float base = font.getSize();
                float size = titleSize(s);
                float bar = titleBar(s);
                font.setSize(size);
                canvas.save();
                canvas.clipRect(Rect.makeXYWH(s.x, s.y, s.width, bar));
                canvas.drawString(title, s.x + 10, s.y + bar / 2f + size * 0.35f, font, paint);
                canvas.restore();
                font.setSize(base);
            } else {
                canvas.drawString(title, s.x + 8, s.y + 12, font, paint);
            }
            if (active) {
                if (editing.hasSelection()) {
                    float from = font.measureTextWidth(title.substring(0, Math.min(editing.selStart(), title.length())));
                    float to = font.measureTextWidth(title.substring(0, Math.min(editing.selEnd(), title.length())));
                    paint.setColor(0xAA3A6EA5);
                    canvas.drawRect(Rect.makeXYWH(s.x + 8 + from, s.y + 3, Math.max(1f, to - from), 11f), paint);
                }
                paint.setColor(Palette.ACCENT);
                float caretX = font.measureTextWidth(title.substring(0, Math.min(editing.caret, title.length())));
                canvas.drawRect(Rect.makeXYWH(s.x + 8 + caretX, s.y + 3, 1f, 11f), paint);
            }

            paint.setColor(Palette.alpha(color, 0xCC));
            float hx = s.x + s.width;
            float hy = s.y + s.height;
            try (PathBuilder builder = new PathBuilder();
                    Path triangle = builder.moveTo(hx - 9, hy - 1).lineTo(hx - 1, hy - 9).lineTo(hx - 1, hy - 1)
                            .closePath().build()) {
                canvas.drawPath(triangle, paint);
            }
        }
    }

    private void drawWires(Canvas canvas, long now) {
        float phase = (now % 100000L) / 1000f * 36f;
        for (Connection c : graph.connections()) {
            if (renderFilter != null && (!renderFilter.contains(c.fromNode()) || !renderFilter.contains(c.toNode()))) {
                continue;
            }
            NodeView from = views.get(c.fromNode());
            NodeView to = views.get(c.toNode());
            int color = from.data().type.outputs().get(c.fromPort()).type().color();
            drawWire(canvas, from.outputX(c.fromPort()), from.outputY(c.fromPort()),
                    to.inputX(c.toPort()), to.inputY(c.toPort()), color, phase, true);
        }
        if (renderFilter == null && mode == Mode.LINK && link != null) {
            NodeView anchor = views.get(link.node());
            float wx = toWorldX(mouseX);
            float wy = toWorldY(mouseY);
            if (link.fromOutput()) {
                drawWire(canvas, anchor.outputX(link.port()), anchor.outputY(link.port()), wx, wy,
                        link.type().color(), phase, false);
            } else {
                drawWire(canvas, wx, wy, anchor.inputX(link.port()), anchor.inputY(link.port()),
                        link.type().color(), phase, false);
            }
        }
    }

    private void drawWire(Canvas canvas, float x1, float y1, float x2, float y2, int color, float phase,
            boolean animate) {
        float dx = Math.max(40, Math.abs(x2 - x1) * 0.5f);
        try (PathBuilder builder = new PathBuilder();
                Path wire = builder.moveTo(x1, y1).cubicTo(x1 + dx, y1, x2 - dx, y2, x2, y2).build();
                Paint paint = new Paint().setAntiAlias(true).setMode(PaintMode.STROKE).setStrokeCap(PaintStrokeCap.ROUND)) {
            paint.setStrokeWidth(2.4f).setColor(Palette.alpha(color, animate ? 0x66 : 0xAA));
            canvas.drawPath(wire, paint);
            if (animate) {
                try (PathEffect dash = PathEffect.makeDash(new float[] {5f, 15f}, -phase)) {
                    paint.setPathEffect(dash).setStrokeWidth(2.4f).setColor(Palette.alpha(color, 0xFF));
                    canvas.drawPath(wire, paint);
                }
            }
        }
    }

    private void drawMarquee(Canvas canvas) {
        float x0 = Math.min(marqueeX, toWorldX(mouseX));
        float y0 = Math.min(marqueeY, toWorldY(mouseY));
        float x1 = Math.max(marqueeX, toWorldX(mouseX));
        float y1 = Math.max(marqueeY, toWorldY(mouseY));
        try (Paint paint = new Paint().setAntiAlias(true)) {
            paint.setColor(0x223A8EDA);
            canvas.drawRect(Rect.makeLTRB(x0, y0, x1, y1), paint);
            paint.setMode(PaintMode.STROKE).setStrokeWidth(1f / zoom).setColor(0xAA5CC8FF);
            canvas.drawRect(Rect.makeLTRB(x0, y0, x1, y1), paint);
        }
    }

    private void drawToast(Canvas canvas, float w, float h, long now) {
        float fade = Math.min(1f, (toastUntil - now) / 400f);
        int alpha = (int) (fade * 0xE0);
        float textWidth = font.measureTextWidth(toast);
        float bw = textWidth + 20;
        float bx = (w - bw) / 2;
        float by = h - 34;
        try (Paint paint = new Paint().setAntiAlias(true)) {
            paint.setColor(Palette.alpha(0x181B20, alpha));
            canvas.drawRRect(RRect.makeXYWH(bx, by, bw, 16, 2f), paint);
            paint.setColor(Palette.alpha(0xFFFFFF, (int) (fade * 0xFF)));
            canvas.drawString(toast, bx + 10, by + 11, font, paint);
        }
    }

    // ------------------------------------------------------------------ image render

    private Set<Integer> renderFilter;

    private void renderImage() {
        commitEditing();
        boolean whole = selected.isEmpty() && selectedSections.isEmpty();
        Set<Integer> chosen = new LinkedHashSet<>();
        if (whole) {
            for (int i = 0; i < views.size(); i++) {
                chosen.add(i);
            }
        } else {
            chosen.addAll(selected);
            for (int index : selectedSections) {
                Section section = graph.section(index);
                if (section == null) {
                    continue;
                }
                for (NodeView view : views) {
                    if (view.x >= section.x && view.y >= section.y && view.x + view.width() <= section.x + section.width
                            && view.y + view.height() <= section.y + section.height) {
                        chosen.add(view.index());
                    }
                }
            }
        }
        if (chosen.isEmpty() && whole) {
            toast(I18n.get("computed.editor.render_empty"));
            return;
        }
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int index : chosen) {
            NodeView view = views.get(index);
            minX = Math.min(minX, view.x);
            minY = Math.min(minY, view.y);
            maxX = Math.max(maxX, view.x + view.width());
            maxY = Math.max(maxY, view.y + view.height());
        }
        List<Section> frame = new ArrayList<>();
        if (whole) {
            frame.addAll(graph.sections());
        } else {
            for (int index : selectedSections) {
                if (graph.section(index) != null) {
                    frame.add(graph.section(index));
                }
            }
        }
        for (Section section : frame) {
            minX = Math.min(minX, section.x);
            minY = Math.min(minY, section.y);
            maxX = Math.max(maxX, section.x + section.width);
            maxY = Math.max(maxY, section.y + section.height);
        }
        float margin = 28f;
        float contentW = maxX - minX + margin * 2;
        float contentH = maxY - minY + margin * 2;
        float mark = Math.max(14f, Math.max(contentW, contentH) * 0.035f);
        float footer = mark * 1.9f;
        float marginX = margin + Math.max(0f, (mark * 22f - contentW) / 2f);
        float worldW = maxX - minX + marginX * 2;
        float worldH = contentH + footer;
        float scale = Math.max(1f, Math.min(4f, 6144f / Math.max(worldW, worldH)));
        int pixelW = (int) Math.ceil(worldW * scale);
        int pixelH = (int) Math.ceil(worldH * scale);

        float savedZoom = zoom;
        Set<Integer> savedFilter = renderFilter;
        io.github.humbleui.skija.Image snapshot;
        try (io.github.humbleui.skija.Surface surface =
                io.github.humbleui.skija.Surface.makeRasterN32Premul(pixelW, pixelH)) {
            zoom = 1f;
            renderFilter = chosen;
            Canvas canvas = surface.getCanvas();
            try (Paint paint = new Paint().setAntiAlias(true)) {
                paint.setColor(0xFF15171C);
                canvas.drawRect(Rect.makeWH(pixelW, pixelH), paint);
            }
            canvas.scale(scale, scale);
            canvas.translate(marginX - minX, margin - minY);
            canvas.save();
            canvas.clipRect(Rect.makeLTRB(minX - marginX, minY - margin, maxX + marginX, maxY + margin));
            for (int i = 0; i < graph.sections().size(); i++) {
                drawSection(canvas, i);
            }
            drawWires(canvas, System.currentTimeMillis());
            for (int index : chosen) {
                NodeView view = views.get(index);
                view.live = live.get(index);
                view.draw(canvas, font, null, false, 1f);
            }
            canvas.restore();
            float baseSize = font.getSize();
            font.setSize(mark * 0.7f);
            try (Paint paint = new Paint().setAntiAlias(true)) {
                paint.setColor(Palette.TEXT_DIM);
                String caption = chosen.size() + " nodes";
                canvas.drawString(caption, minX - marginX + mark, maxY + margin + footer * 0.62f, font, paint);
            }
            drawWatermark(canvas, maxX + marginX - mark, maxY + margin + footer * 0.62f, mark);
            font.setSize(baseSize);
            snapshot = surface.makeImageSnapshot();
        } finally {
            zoom = savedZoom;
            renderFilter = savedFilter;
        }

        java.nio.file.Path directory = minecraft.gameDirectory.toPath().resolve("screenshots").resolve("computed");
        String name = "computed-" + java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".png";
        int w = pixelW;
        int h = pixelH;
        toast(I18n.get("computed.editor.render_working"));
        Thread worker = new Thread(() -> {
            String message;
            try {
                byte[] png;
                try (io.github.humbleui.skija.Image image = snapshot;
                        Data data = image.encodeToData(io.github.humbleui.skija.EncodedImageFormat.PNG)) {
                    png = data.getBytes();
                }
                var result = dev.propulsionteam.computed.client.editor.ImageExport.save(png, directory, name);
                message = result.copied()
                        ? I18n.get("computed.editor.render_done", w, h)
                        : I18n.get("computed.editor.render_saved", result.file().getFileName().toString());
            } catch (java.io.IOException e) {
                Computed.LOGGER.error("Cannot write render", e);
                message = I18n.get("computed.editor.render_failed");
            }
            String shown = message;
            minecraft.execute(() -> {
                if (layer != null) {
                    toast(shown);
                }
            });
        }, "computed-render");
        worker.setDaemon(true);
        worker.start();
    }

    private static io.github.humbleui.skija.Image logo;

    private static io.github.humbleui.skija.Image logo() {
        if (logo == null) {
            try (InputStream in = Computed.class.getResourceAsStream("/computed.png")) {
                if (in != null) {
                    logo = io.github.humbleui.skija.Image.makeFromEncoded(in.readAllBytes());
                }
            } catch (IOException | RuntimeException e) {
                Computed.LOGGER.warn("Logo unavailable for renders", e);
            }
        }
        return logo;
    }

    private void drawWatermark(Canvas canvas, float right, float baseline, float size) {
        String mark = "Made with Computed";
        float textX = right - font.measureTextWidth(mark);
        float logoX = textX - size * 0.4f - size;
        try (Paint paint = new Paint().setAntiAlias(true).setColor(0x80FFFFFF)) {
            canvas.drawString(mark, textX, baseline, font, paint);
            io.github.humbleui.skija.Image image = logo();
            if (image != null) {
                canvas.drawImageRect(image, Rect.makeWH(image.getWidth(), image.getHeight()),
                        Rect.makeXYWH(logoX, baseline - size * 0.8f, size, size),
                        io.github.humbleui.skija.SamplingMode.LINEAR, paint, true);
            }
        }
    }

    private int countLinks(Set<Integer> chosen) {
        int count = 0;
        for (Connection c : graph.connections()) {
            if (chosen.contains(c.fromNode()) && chosen.contains(c.toNode())) {
                count++;
            }
        }
        return count;
    }

    // ------------------------------------------------------------------ menus

    private void closeMenu() {
        menu = null;
        layer.markDirty();
    }

    private void openMenu(Menu newMenu) {
        menu = newMenu;
        layer.markDirty();
    }

    private List<Menu.Item> nodeItems(Predicate<NodeType> filter, Consumer<NodeType> pick) {
        List<Menu.Item> items = new ArrayList<>();
        List<NodeType> types = new ArrayList<>(NodeTypes.all());
        types.sort(Comparator.comparing(NodeType::category).thenComparing(t -> I18n.get(t.translationKey())));
        String category = null;
        for (NodeType type : types) {
            if (!filter.test(type)) {
                continue;
            }
            if (!type.category().equals(category)) {
                category = type.category();
                items.add(Menu.Item.header(I18n.get("node.computed.category." + category), Palette.category(category)));
            }
            items.add(Menu.Item.action(I18n.get(type.translationKey()),
                    I18n.get("node.computed.category." + category), Palette.category(category), () -> {
                        closeMenu();
                        pick.accept(type);
                    }));
        }
        return items;
    }

    private Menu.Item action(String key, Runnable action) {
        return Menu.Item.action(I18n.get(key), "", Palette.ACCENT, () -> {
            closeMenu();
            action.run();
        });
    }

    private void openCanvasMenu(double sx, double sy) {
        float wx = toWorldX(sx);
        float wy = toWorldY(sy);
        List<Menu.Item> items = new ArrayList<>();
        items.add(Menu.Item.header(I18n.get("computed.editor.actions"), Palette.ACCENT));
        items.add(action("computed.editor.paste", () -> paste(wx, wy)));
        items.add(action("computed.editor.select_all", this::selectAll));
        if (!selected.isEmpty()) {
            items.add(action("computed.editor.create_section", this::createSection));
        }
        items.add(action("computed.editor.render", this::renderImage));
        items.add(action("computed.editor.fit", this::fitView));
        items.add(action("computed.editor.export", this::export));
        items.add(action("computed.editor.import", this::importReplace));
        items.addAll(nodeItems(t -> true, type -> send(new GraphEdit.AddNode(type.id(), wx, wy))));
        openMenu(new Menu(items, true, I18n.get("computed.editor.search"), (float) sx, (float) sy, width, height));
    }

    private void openNodeMenu(double sx, double sy, NodeView view) {
        if (!selected.contains(view.index())) {
            selected.clear();
            selected.add(view.index());
        }
        List<Menu.Item> items = new ArrayList<>();
        items.add(action("computed.editor.copy", this::copySelection));
        items.add(action("computed.editor.duplicate", this::duplicateSelection));
        items.add(action("computed.editor.render", this::renderImage));
        items.add(action("computed.editor.create_section", this::createSection));
        items.add(action("computed.editor.delete", this::deleteSelection));
        openMenu(new Menu(items, false, "", (float) sx, (float) sy, width, height));
    }

    private void openSectionMenu(double sx, double sy, int index) {
        List<Menu.Item> items = new ArrayList<>();
        items.add(action("computed.editor.rename", () -> startSectionEdit(index)));
        items.add(action("computed.editor.recolor", () -> {
            Section s = graph.section(index);
            if (s != null) {
                send(List.of(new GraphEdit.RemoveSection(index),
                        new GraphEdit.AddSection(s.title, s.x, s.y, s.width, s.height, s.color + 1)));
            }
        }));
        items.add(action("computed.editor.delete", () -> send(new GraphEdit.RemoveSection(index))));
        openMenu(new Menu(items, false, "", (float) sx, (float) sy, width, height));
    }

    private void openLinkMenu(double sx, double sy, Link dropped, float wx, float wy) {
        Predicate<NodeType> filter = dropped.fromOutput()
                ? t -> t.firstInput(dropped.type()) >= 0
                : t -> t.firstOutput(dropped.type()) >= 0;
        List<Menu.Item> items = nodeItems(filter, type -> createLinked(type, dropped, wx, wy));
        if (items.isEmpty()) {
            return;
        }
        openMenu(new Menu(items, true, I18n.get("computed.editor.search"), (float) sx, (float) sy, width, height));
    }

    private void createLinked(NodeType type, Link from, float wx, float wy) {
        int created = graph.nodes().size();
        List<GraphEdit> edits = new ArrayList<>();
        if (from.fromOutput()) {
            edits.add(new GraphEdit.AddNode(type.id(), wx, wy - 24));
            edits.add(new GraphEdit.Connect(from.node(), from.port(), created, type.firstInput(from.type())));
        } else {
            edits.add(new GraphEdit.AddNode(type.id(), wx - NodeView.WIDTH, wy - 24));
            edits.add(new GraphEdit.Connect(created, type.firstOutput(from.type()), from.node(), from.port()));
        }
        send(edits);
        selected.clear();
        selected.add(created);
    }

    // ------------------------------------------------------------------ selection / clipboard

    private void selectAll() {
        selected.clear();
        for (int i = 0; i < views.size(); i++) {
            selected.add(i);
        }
        selectedSections.clear();
        for (int i = 0; i < graph.sections().size(); i++) {
            selectedSections.add(i);
        }
        layer.markDirty();
    }

    private void deleteSelection() {
        List<GraphEdit> edits = new ArrayList<>();
        List<Integer> sections = new ArrayList<>(selectedSections);
        sections.sort(Comparator.reverseOrder());
        for (int index : sections) {
            edits.add(new GraphEdit.RemoveSection(index));
        }
        List<Integer> indices = new ArrayList<>(selected);
        indices.sort(Comparator.reverseOrder());
        for (int index : indices) {
            edits.add(new GraphEdit.RemoveNode(index));
        }
        selected.clear();
        selectedSections.clear();
        send(edits);
    }

    private ComputerGraph subgraph(Set<Integer> indices) {
        ComputerGraph copy = new ComputerGraph();
        List<Integer> ordered = new ArrayList<>(indices);
        ordered.sort(Comparator.naturalOrder());
        for (int index : ordered) {
            NodeData src = graph.nodes().get(index);
            NodeData dst = new NodeData(src.type, src.x, src.y);
            System.arraycopy(src.inputs, 0, dst.inputs, 0, src.inputs.length);
            System.arraycopy(src.fields, 0, dst.fields, 0, src.fields.length);
            copy.nodes().add(dst);
        }
        for (Connection c : graph.connections()) {
            int from = ordered.indexOf(c.fromNode());
            int to = ordered.indexOf(c.toNode());
            if (from >= 0 && to >= 0) {
                copy.connections().add(new Connection(from, c.fromPort(), to, c.toPort()));
            }
        }
        return copy;
    }

    private void copySelection() {
        if (selected.isEmpty()) {
            return;
        }
        minecraft.keyboardHandler.setClipboard(subgraph(selected).toBase64());
        toast(I18n.get("computed.editor.copied", selected.size()));
    }

    private void duplicateSelection() {
        if (selected.isEmpty()) {
            return;
        }
        ComputerGraph copy = subgraph(selected);
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        for (NodeData node : copy.nodes()) {
            minX = Math.min(minX, node.x);
            minY = Math.min(minY, node.y);
        }
        pasteGraph(copy, minX + 24, minY + 24);
    }

    private void paste(float wx, float wy) {
        ComputerGraph clipboard;
        try {
            clipboard = ComputerGraph.fromBase64(minecraft.keyboardHandler.getClipboard());
        } catch (RuntimeException e) {
            toast(I18n.get("computed.editor.paste_failed"));
            return;
        }
        pasteGraph(clipboard, wx, wy);
    }

    private void pasteGraph(ComputerGraph source, float anchorX, float anchorY) {
        if (source.nodes().isEmpty()) {
            return;
        }
        int base = graph.nodes().size();
        if (base + source.nodes().size() > ComputerGraph.MAX_NODES) {
            toast(I18n.get("computed.editor.too_many"));
            return;
        }
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        for (NodeData node : source.nodes()) {
            minX = Math.min(minX, node.x);
            minY = Math.min(minY, node.y);
        }
        List<GraphEdit> edits = new ArrayList<>();
        for (int i = 0; i < source.nodes().size(); i++) {
            NodeData node = source.nodes().get(i);
            edits.add(new GraphEdit.AddNode(node.type.id(), anchorX + node.x - minX, anchorY + node.y - minY));
        }
        for (int i = 0; i < source.nodes().size(); i++) {
            NodeData node = source.nodes().get(i);
            for (int p = 0; p < node.inputs.length; p++) {
                if (!node.inputs[p].equals(node.type.inputs().get(p).defaultValue())) {
                    edits.add(new GraphEdit.SetInput(base + i, p, node.inputs[p]));
                }
            }
            for (int f = 0; f < node.fields.length; f++) {
                if (!node.fields[f].equals(node.type.fields().get(f).defaultValue())) {
                    edits.add(new GraphEdit.SetField(base + i, f, node.fields[f]));
                }
            }
        }
        for (Connection c : source.connections()) {
            edits.add(new GraphEdit.Connect(base + c.fromNode(), c.fromPort(), base + c.toNode(), c.toPort()));
        }
        send(edits);
        selected.clear();
        for (int i = 0; i < source.nodes().size(); i++) {
            selected.add(base + i);
        }
        layer.markDirty();
    }

    private void export() {
        String code = graph.toBase64();
        minecraft.keyboardHandler.setClipboard(code);
        toast(I18n.get("computed.editor.exported", code.length()));
    }

    private void importReplace() {
        try {
            ComputerGraph imported = ComputerGraph.fromBase64(minecraft.keyboardHandler.getClipboard());
            byte[] bytes = imported.toBytes();
            if (bytes.length > GraphEdit.MAX_IMPORT_BYTES) {
                toast(I18n.get("computed.editor.too_large"));
                return;
            }
            selected.clear();
            send(new GraphEdit.ReplaceGraph(bytes));
            toast(I18n.get("computed.editor.imported", imported.nodes().size()));
        } catch (RuntimeException e) {
            toast(I18n.get("computed.editor.paste_failed"));
        }
    }

    private void createSection() {
        if (selected.isEmpty()) {
            return;
        }
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int index : selected) {
            NodeView view = views.get(index);
            minX = Math.min(minX, view.x);
            minY = Math.min(minY, view.y);
            maxX = Math.max(maxX, view.x + view.width());
            maxY = Math.max(maxY, view.y + view.height());
        }
        int color = graph.sections().size();
        send(new GraphEdit.AddSection(I18n.get("computed.editor.section"), minX - 16, minY - SECTION_TITLE - 12,
                maxX - minX + 32, maxY - minY + SECTION_TITLE + 28, color));
        startSectionEdit(graph.sections().size() - 1);
    }

    private void startSectionEdit(int index) {
        Section section = graph.section(index);
        if (section != null) {
            editing = new NodeView.Editing(NodeView.Kind.SECTION, 0, index, section.title);
            layer.markDirty();
        }
    }

    private void fitView() {
        if (views.isEmpty()) {
            panX = 40;
            panY = 40;
            zoom = 1f;
            layer.markDirty();
            return;
        }
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (NodeView view : views) {
            minX = Math.min(minX, view.x);
            minY = Math.min(minY, view.y);
            maxX = Math.max(maxX, view.x + view.width());
            maxY = Math.max(maxY, view.y + view.height());
        }
        float w = Math.max(1, maxX - minX) + 80;
        float h = Math.max(1, maxY - minY) + 80;
        zoom = Math.max(MIN_ZOOM, Math.min(1.5f, Math.min(width / w, height / h)));
        panX = (width - (maxX - minX) * zoom) / 2 - minX * zoom;
        panY = (height - (maxY - minY) * zoom) / 2 - minY * zoom;
        layer.markDirty();
    }

    // ------------------------------------------------------------------ text editing

    private void startEditing(NodeView.Kind kind, int owner, int index, String text) {
        editing = new NodeView.Editing(kind, owner, index, text);
        layer.markDirty();
    }

    private void commitEditing() {
        if (editing == null) {
            return;
        }
        NodeView.Editing current = editing;
        editing = null;
        String text = current.text().toString();
        switch (current.kind()) {
            case INPUT -> send(new GraphEdit.SetInput(current.owner(), current.index(), text));
            case FIELD -> send(new GraphEdit.SetField(current.owner(), current.index(), text));
            case SECTION -> send(new GraphEdit.RenameSection(current.index(), text.isBlank() ? "Section" : text));
        }
        layer.markDirty();
    }

    private long lastEditClick;

    private void editDeleteSelection() {
        if (editing.hasSelection()) {
            editing.text().delete(editing.selStart(), editing.selEnd());
            editing.caret = editing.selStart();
            editing.anchor = editing.caret;
        }
    }

    private void editInsert(String value) {
        StringBuilder filtered = new StringBuilder();
        for (char c : value.toCharArray()) {
            if (accepts(c)) {
                filtered.append(c);
            }
        }
        if (filtered.length() == 0) {
            return;
        }
        editDeleteSelection();
        int room = GraphEdit.MAX_TEXT - editing.text().length();
        if (room <= 0) {
            return;
        }
        String insert = filtered.length() > room ? filtered.substring(0, room) : filtered.toString();
        editing.text().insert(editing.caret, insert);
        editing.caret += insert.length();
        editing.anchor = editing.caret;
    }

    private void editMove(int target, boolean extend) {
        editing.caret = Math.max(0, Math.min(editing.text().length(), target));
        if (!extend) {
            editing.anchor = editing.caret;
        }
    }

    private int wordBoundary(int from, int direction) {
        StringBuilder text = editing.text();
        int i = from;
        if (direction < 0) {
            while (i > 0 && !Character.isLetterOrDigit(text.charAt(i - 1))) {
                i--;
            }
            while (i > 0 && Character.isLetterOrDigit(text.charAt(i - 1))) {
                i--;
            }
        } else {
            while (i < text.length() && !Character.isLetterOrDigit(text.charAt(i))) {
                i++;
            }
            while (i < text.length() && Character.isLetterOrDigit(text.charAt(i))) {
                i++;
            }
        }
        return i;
    }

    private boolean accepts(char c) {
        if (c < 32 || c == 127) {
            return false;
        }
        if (editing.kind() == NodeView.Kind.INPUT) {
            PortType type = graph.node(editing.owner()).type.inputs().get(editing.index()).type();
            if (type == PortType.NUMBER) {
                return (c >= '0' && c <= '9') || c == '.' || c == '-' || c == '+' || c == 'e' || c == 'E';
            }
            return true;
        }
        if (editing.kind() == NodeView.Kind.FIELD) {
            FieldDef def = graph.node(editing.owner()).type.fields().get(editing.index());
            if (def.kind() == FieldDef.Kind.NUMBER) {
                return (c >= '0' && c <= '9') || c == '.' || c == '-' || c == '+' || c == 'e' || c == 'E';
            }
            if (def.kind() == FieldDef.Kind.COLOR) {
                return (c >= '0' && c <= '9') || c == '#' || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ mouse

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        mouseX = mx;
        mouseY = my;
        pressX = mx;
        pressY = my;
        if (button == 3 && menu == null) {
            undo();
            return true;
        }
        if (button == 4 && menu == null) {
            redo();
            return true;
        }
        if (menu != null) {
            if (menu.contains(mx, my)) {
                menu.click(mx, my);
                return true;
            }
            closeMenu();
            if (button == 1) {
                rightDown = true;
                rightMoved = false;
            }
            return true;
        }
        if (editing != null && editing.kind() != NodeView.Kind.SECTION && button == 0
                && editing.owner() < views.size()) {
            NodeView owner = views.get(editing.owner());
            float ex = toWorldX(mx);
            float ey = toWorldY(my);
            if (owner.inEditBox(editing, ex, ey)) {
                long now = System.currentTimeMillis();
                if (now - lastEditClick < 350) {
                    editing.anchor = 0;
                    editing.caret = editing.text().length();
                } else {
                    editing.caret = owner.caretAt(editing, font, ex);
                    editing.anchor = editing.caret;
                    mode = Mode.TEXT;
                }
                lastEditClick = now;
                layer.markDirty();
                return true;
            }
        }
        commitEditing();
        if (button == 1) {
            rightDown = true;
            rightMoved = false;
            return true;
        }
        if (button == 2 || (button == 0 && spaceDown)) {
            mode = Mode.PAN;
            return true;
        }
        if (button != 0) {
            return super.mouseClicked(mx, my, button);
        }

        float wx = toWorldX(mx);
        float wy = toWorldY(my);
        float grab = GRAB_RADIUS / zoom;
        NodeView view = nodeAt(wx, wy);
        if (view != null) {
            return pressNode(view, wx, wy, grab);
        }

        int handle = sectionHandleAt(wx, wy);
        if (handle >= 0) {
            Section s = graph.sections().get(handle);
            mode = Mode.RESIZE_SECTION;
            sectionIndex = handle;
            sectionStartW = s.width;
            sectionStartH = s.height;
            dragWorldX = wx;
            dragWorldY = wy;
            return true;
        }
        int title = sectionTitleAt(wx, wy);
        if (title >= 0) {
            long now = System.currentTimeMillis();
            if (title == lastClickSection && now - lastClick < 350) {
                startSectionEdit(title);
                lastClickSection = -1;
                return true;
            }
            lastClick = now;
            lastClickSection = title;
            if (hasShiftDown()) {
                if (!selectedSections.remove(title)) {
                    selectedSections.add(title);
                }
                layer.markDirty();
                return true;
            }
            if (!selectedSections.contains(title)) {
                selected.clear();
                selectedSections.clear();
                selectedSections.add(title);
            }
            Section s = graph.sections().get(title);
            mode = Mode.DRAG_SECTION;
            sectionIndex = title;
            sectionStartX = s.x;
            sectionStartY = s.y;
            dragWorldX = wx;
            dragWorldY = wy;
            sectionNodes = new ArrayList<>();
            for (NodeView v : views) {
                if (v.x >= s.x && v.y >= s.y && v.x + v.width() <= s.x + s.width && v.y + v.height() <= s.y + s.height) {
                    sectionNodes.add(v);
                }
            }
            dragStartX = new float[sectionNodes.size()];
            dragStartY = new float[sectionNodes.size()];
            for (int i = 0; i < sectionNodes.size(); i++) {
                dragStartX[i] = sectionNodes.get(i).x;
                dragStartY[i] = sectionNodes.get(i).y;
            }
            return true;
        }

        if (!hasShiftDown()) {
            selected.clear();
            selectedSections.clear();
        }
        mode = Mode.MARQUEE;
        marqueeX = wx;
        marqueeY = wy;
        layer.markDirty();
        return true;
    }

    private boolean pressNode(NodeView view, float wx, float wy, float grab) {
        int index = view.index();
        NodeData data = view.data();

        int port = view.outputAt(wx, wy, grab);
        if (port >= 0) {
            link = new Link(true, index, port, data.type.outputs().get(port).type());
            mode = Mode.LINK;
            layer.markDirty();
            return true;
        }
        port = view.inputAt(wx, wy, grab);
        if (port >= 0) {
            Connection existing = graph.inputConnection(index, port);
            if (existing != null) {
                NodeData source = graph.nodes().get(existing.fromNode());
                link = new Link(true, existing.fromNode(), existing.fromPort(),
                        source.type.outputs().get(existing.fromPort()).type());
                send(new GraphEdit.Disconnect(index, port));
            } else {
                link = new Link(false, index, port, data.type.inputs().get(port).type());
            }
            mode = Mode.LINK;
            layer.markDirty();
            return true;
        }
        port = view.inputBoxAt(wx, wy);
        if (port >= 0) {
            PortType type = data.type.inputs().get(port).type();
            if (type == PortType.BOOLEAN) {
                send(new GraphEdit.SetInput(index, port, "true".equals(data.inputs[port]) ? "false" : "true"));
            } else {
                startEditing(NodeView.Kind.INPUT, index, port, data.inputs[port]);
            }
            return true;
        }
        int field = view.fieldAt(wx, wy);
        if (field >= 0) {
            FieldDef def = data.type.fields().get(field);
            if (def.cycles()) {
                send(new GraphEdit.SetField(index, field, def.next(data.fields[field], 1)));
            } else {
                startEditing(NodeView.Kind.FIELD, index, field, data.fields[field]);
            }
            return true;
        }

        if (hasShiftDown()) {
            if (!selected.remove(index)) {
                selected.add(index);
            }
            layer.markDirty();
            return true;
        }
        if (!selected.contains(index)) {
            selected.clear();
            selectedSections.clear();
            selected.add(index);
        }
        mode = Mode.DRAG_NODES;
        dragNodes = new ArrayList<>();
        for (int i : selected) {
            dragNodes.add(views.get(i));
        }
        dragStartX = new float[dragNodes.size()];
        dragStartY = new float[dragNodes.size()];
        for (int i = 0; i < dragNodes.size(); i++) {
            dragStartX[i] = dragNodes.get(i).x;
            dragStartY[i] = dragNodes.get(i).y;
        }
        dragWorldX = wx;
        dragWorldY = wy;
        layer.markDirty();
        return true;
    }

    @Override
    public void mouseMoved(double mx, double my) {
        mouseX = mx;
        mouseY = my;
        if (menu != null) {
            menu.hover(mx, my);
            layer.markDirty();
        }
        super.mouseMoved(mx, my);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dragX, double dragY) {
        mouseX = mx;
        mouseY = my;
        if (button == 1 && rightDown) {
            if (!rightMoved && Math.hypot(mx - pressX, my - pressY) > 4) {
                rightMoved = true;
            }
            if (rightMoved) {
                panX += (float) dragX;
                panY += (float) dragY;
                layer.markDirty();
            }
            return true;
        }
        float wx = toWorldX(mx);
        float wy = toWorldY(my);
        switch (mode) {
            case PAN -> {
                panX += (float) dragX;
                panY += (float) dragY;
            }
            case DRAG_NODES -> {
                for (int i = 0; i < dragNodes.size(); i++) {
                    dragNodes.get(i).x = dragStartX[i] + (wx - dragWorldX);
                    dragNodes.get(i).y = dragStartY[i] + (wy - dragWorldY);
                }
            }
            case TEXT -> {
                if (editing != null && editing.owner() < views.size()) {
                    editing.caret = views.get(editing.owner()).caretAt(editing, font, wx);
                }
            }
            case DRAG_SECTION -> {
                Section s = graph.sections().get(sectionIndex);
                s.x = sectionStartX + (wx - dragWorldX);
                s.y = sectionStartY + (wy - dragWorldY);
                for (int i = 0; i < sectionNodes.size(); i++) {
                    sectionNodes.get(i).x = dragStartX[i] + (wx - dragWorldX);
                    sectionNodes.get(i).y = dragStartY[i] + (wy - dragWorldY);
                }
            }
            case RESIZE_SECTION -> {
                Section s = graph.sections().get(sectionIndex);
                s.width = Math.max(48, sectionStartW + (wx - dragWorldX));
                s.height = Math.max(48, sectionStartH + (wy - dragWorldY));
            }
            default -> {
                return super.mouseDragged(mx, my, button, dragX, dragY);
            }
        }
        layer.markDirty();
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        mouseX = mx;
        mouseY = my;
        if (button == 1 && rightDown) {
            rightDown = false;
            if (!rightMoved && menu == null) {
                openContextMenu(mx, my);
            }
            return true;
        }
        float wx = toWorldX(mx);
        float wy = toWorldY(my);
        Mode finished = mode;
        mode = Mode.NONE;
        switch (finished) {
            case DRAG_NODES -> {
                List<GraphEdit> edits = new ArrayList<>();
                for (NodeView view : dragNodes) {
                    edits.add(new GraphEdit.MoveNode(view.index(), view.x, view.y));
                }
                dragNodes = List.of();
                send(edits);
            }
            case DRAG_SECTION -> {
                List<GraphEdit> edits = new ArrayList<>();
                Section s = graph.sections().get(sectionIndex);
                edits.add(new GraphEdit.MoveSection(sectionIndex, s.x, s.y));
                for (NodeView view : sectionNodes) {
                    edits.add(new GraphEdit.MoveNode(view.index(), view.x, view.y));
                }
                sectionNodes = List.of();
                send(edits);
            }
            case RESIZE_SECTION -> {
                Section s = graph.sections().get(sectionIndex);
                send(new GraphEdit.ResizeSection(sectionIndex, s.width, s.height));
            }
            case TEXT -> {
            }
            case MARQUEE -> finishMarquee(wx, wy);
            case LINK -> finishLink(mx, my, wx, wy);
            default -> {
                return super.mouseReleased(mx, my, button);
            }
        }
        layer.markDirty();
        return true;
    }

    private void finishMarquee(float wx, float wy) {
        float x0 = Math.min(marqueeX, wx);
        float y0 = Math.min(marqueeY, wy);
        float x1 = Math.max(marqueeX, wx);
        float y1 = Math.max(marqueeY, wy);
        if (Math.abs(x1 - x0) < 2 && Math.abs(y1 - y0) < 2) {
            return;
        }
        for (NodeView view : views) {
            if (view.intersects(x0, y0, x1, y1)) {
                selected.add(view.index());
            }
        }
        for (int i = 0; i < graph.sections().size(); i++) {
            Section section = graph.sections().get(i);
            if (section.x >= x0 && section.y >= y0 && section.x + section.width <= x1
                    && section.y + section.height <= y1) {
                selectedSections.add(i);
            }
        }
    }

    private void finishLink(double mx, double my, float wx, float wy) {
        Link dropped = link;
        link = null;
        if (dropped == null) {
            return;
        }
        float radius = DROP_RADIUS / zoom;
        for (int i = views.size() - 1; i >= 0; i--) {
            NodeView view = views.get(i);
            if (view.index() == dropped.node()) {
                continue;
            }
            int port = dropped.fromOutput() ? view.inputAt(wx, wy, radius) : view.outputAt(wx, wy, radius);
            if (port >= 0) {
                GraphEdit connect = dropped.fromOutput()
                        ? new GraphEdit.Connect(dropped.node(), dropped.port(), view.index(), port)
                        : new GraphEdit.Connect(view.index(), port, dropped.node(), dropped.port());
                if (!send(List.of(connect))) {
                    toast(I18n.get("computed.editor.incompatible"));
                }
                return;
            }
        }
        if (nodeAt(wx, wy) == null) {
            openLinkMenu(mx, my, dropped, wx, wy);
        }
    }

    private void openContextMenu(double sx, double sy) {
        float wx = toWorldX(sx);
        float wy = toWorldY(sy);
        NodeView view = nodeAt(wx, wy);
        if (view != null) {
            openNodeMenu(sx, sy, view);
            return;
        }
        int section = sectionTitleAt(wx, wy);
        if (section >= 0) {
            openSectionMenu(sx, sy, section);
            return;
        }
        openCanvasMenu(sx, sy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (menu != null) {
            menu.scroll(-(int) Math.signum(scrollY));
            layer.markDirty();
            return true;
        }
        float before = toWorldX(mx);
        float beforeY = toWorldY(my);
        zoom = (float) Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom * Math.pow(1.12, scrollY)));
        panX = (float) (mx - before * zoom);
        panY = (float) (my - beforeY * zoom);
        layer.markDirty();
        return true;
    }

    // ------------------------------------------------------------------ keyboard

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (menu != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                closeMenu();
            } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                menu.activate();
            } else if (key == GLFW.GLFW_KEY_DOWN) {
                menu.moveSelection(1);
            } else if (key == GLFW.GLFW_KEY_UP) {
                menu.moveSelection(-1);
            } else if (key == GLFW.GLFW_KEY_BACKSPACE) {
                menu.backspace();
            }
            layer.markDirty();
            return true;
        }
        if (editing != null) {
            boolean ctrl = hasControlDown();
            boolean shift = hasShiftDown();
            int length = editing.text().length();
            switch (key) {
                case GLFW.GLFW_KEY_ESCAPE -> editing = null;
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> commitEditing();
                case GLFW.GLFW_KEY_LEFT -> {
                    if (!shift && editing.hasSelection() && !ctrl) {
                        editMove(editing.selStart(), false);
                    } else {
                        editMove(ctrl ? wordBoundary(editing.caret, -1) : editing.caret - 1, shift);
                    }
                }
                case GLFW.GLFW_KEY_RIGHT -> {
                    if (!shift && editing.hasSelection() && !ctrl) {
                        editMove(editing.selEnd(), false);
                    } else {
                        editMove(ctrl ? wordBoundary(editing.caret, 1) : editing.caret + 1, shift);
                    }
                }
                case GLFW.GLFW_KEY_HOME -> editMove(0, shift);
                case GLFW.GLFW_KEY_END -> editMove(length, shift);
                case GLFW.GLFW_KEY_BACKSPACE -> {
                    if (editing.hasSelection()) {
                        editDeleteSelection();
                    } else if (ctrl) {
                        int from = wordBoundary(editing.caret, -1);
                        editing.text().delete(from, editing.caret);
                        editMove(from, false);
                    } else if (editing.caret > 0) {
                        editing.text().deleteCharAt(editing.caret - 1);
                        editMove(editing.caret - 1, false);
                    }
                }
                case GLFW.GLFW_KEY_DELETE -> {
                    if (editing.hasSelection()) {
                        editDeleteSelection();
                    } else if (ctrl) {
                        int to = wordBoundary(editing.caret, 1);
                        editing.text().delete(editing.caret, to);
                    } else if (editing.caret < length) {
                        editing.text().deleteCharAt(editing.caret);
                    }
                }
                case GLFW.GLFW_KEY_A -> {
                    if (ctrl) {
                        editing.anchor = 0;
                        editing.caret = length;
                    }
                }
                case GLFW.GLFW_KEY_C -> {
                    if (ctrl && editing.hasSelection()) {
                        minecraft.keyboardHandler.setClipboard(
                                editing.text().substring(editing.selStart(), editing.selEnd()));
                    }
                }
                case GLFW.GLFW_KEY_X -> {
                    if (ctrl && editing.hasSelection()) {
                        minecraft.keyboardHandler.setClipboard(
                                editing.text().substring(editing.selStart(), editing.selEnd()));
                        editDeleteSelection();
                    }
                }
                case GLFW.GLFW_KEY_V -> {
                    if (ctrl) {
                        editInsert(minecraft.keyboardHandler.getClipboard());
                    }
                }
                default -> {
                }
            }
            layer.markDirty();
            return true;
        }

        if (key == GLFW.GLFW_KEY_SPACE) {
            spaceDown = true;
            return true;
        }
        if (hasControlDown()) {
            switch (key) {
                case GLFW.GLFW_KEY_C -> {
                    copySelection();
                    return true;
                }
                case GLFW.GLFW_KEY_X -> {
                    copySelection();
                    deleteSelection();
                    return true;
                }
                case GLFW.GLFW_KEY_V -> {
                    paste(toWorldX(mouseX), toWorldY(mouseY));
                    return true;
                }
                case GLFW.GLFW_KEY_R -> {
                    renderImage();
                    return true;
                }
                case GLFW.GLFW_KEY_Z -> {
                    if (hasShiftDown()) {
                        redo();
                    } else {
                        undo();
                    }
                    return true;
                }
                case GLFW.GLFW_KEY_Y -> {
                    redo();
                    return true;
                }
                case GLFW.GLFW_KEY_D -> {
                    duplicateSelection();
                    return true;
                }
                case GLFW.GLFW_KEY_A -> {
                    selectAll();
                    return true;
                }
                case GLFW.GLFW_KEY_E -> {
                    export();
                    return true;
                }
                default -> {
                }
            }
        }
        if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
            if (selected.isEmpty() && selectedSections.isEmpty()) {
                float wx = toWorldX(mouseX);
                float wy = toWorldY(mouseY);
                NodeView hover = nodeAt(wx, wy);
                if (hover != null) {
                    selected.add(hover.index());
                } else {
                    int section = sectionTitleAt(wx, wy);
                    if (section >= 0) {
                        send(new GraphEdit.RemoveSection(section));
                        return true;
                    }
                }
            }
            if (!selected.isEmpty() || !selectedSections.isEmpty()) {
                deleteSelection();
                return true;
            }
        }
        if (key == GLFW.GLFW_KEY_C && !selected.isEmpty()) {
            createSection();
            return true;
        }
        if (key == GLFW.GLFW_KEY_F) {
            fitView();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            spaceDown = false;
        }
        return super.keyReleased(key, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (menu != null) {
            menu.type(c);
            layer.markDirty();
            return true;
        }
        if (editing != null) {
            editInsert(String.valueOf(c));
            layer.markDirty();
            return true;
        }
        return super.charTyped(c, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        releaseCursors();
        if (minecraft != null && minecraft.getConnection() != null) {
            PacketDistributor.sendToServer(new CloseComputerPayload(pos));
        }
        if (layer != null) {
            layer.close();
            layer = null;
        }
        if (font != null) {
            font.close();
            font = null;
        }
        if (typeface != null) {
            typeface.close();
            typeface = null;
        }
    }
}
