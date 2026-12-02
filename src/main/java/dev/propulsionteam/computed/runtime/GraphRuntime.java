package dev.propulsionteam.computed.runtime;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import dev.propulsionteam.computed.content.monitors.MonitorBlockEntity;
import dev.propulsionteam.computed.content.monitors.widgets.ButtonWidget;
import dev.propulsionteam.computed.content.monitors.widgets.ClockWidget;
import dev.propulsionteam.computed.content.monitors.widgets.LayoutManagedWidget;
import dev.propulsionteam.computed.content.monitors.widgets.MonitorWidgetLayout;
import dev.propulsionteam.computed.content.monitors.widgets.ProgressBarWidget;
import dev.propulsionteam.computed.content.monitors.widgets.SliderWidget;
import dev.propulsionteam.computed.content.monitors.widgets.TextAlignment;
import dev.propulsionteam.computed.content.monitors.widgets.TextWidget;
import dev.propulsionteam.computed.content.monitors.widgets.Widget;
import dev.propulsionteam.computed.content.monitors.widgets.WidgetDrawList;
import dev.propulsionteam.computed.graph.ComputerGraph;
import dev.propulsionteam.computed.graph.Connection;
import dev.propulsionteam.computed.graph.NodeData;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Evaluates a computer's graph once per server tick. Every node runs each tick in dependency order, so stateful
 * nodes keep updating even when nothing downstream reads them. Values are Double (numbers and booleans as 0/1),
 * String or Widget.
 */
public final class GraphRuntime {
    private static final int PULSE_TICKS = 2;

    private static final class State {
        final double[] values = new double[4];
        double[] ring;
        int pulseUntil;
    }

    private final Map<Integer, State> states = new HashMap<>();
    private final Map<UUID, Integer> widgetNodes = new HashMap<>();
    private final long programId;
    private final dev.propulsionteam.computed.content.blocks.ComputerBlockEntity computer;
    private final BlockPos computerPos;
    private Direction facing = Direction.NORTH;
    private final int[] driven = new int[6];
    private final Map<Integer, double[]> live = new HashMap<>();
    private static final boolean CREATE = net.neoforged.fml.ModList.get().isLoaded("create");
    private final java.util.Random random = new java.util.Random();

    private ComputerGraph graph;
    private Object[][] out;
    private int[][][] source;
    private long now;
    private Level level;
    private boolean firstTick = true;

    public GraphRuntime(long programId, dev.propulsionteam.computed.content.blocks.ComputerBlockEntity computer) {
        this.programId = programId;
        this.computer = computer;
        this.computerPos = computer.getBlockPos();
    }

    public Map<Integer, double[]> live() {
        return live;
    }

    public UUID widgetId(int node) {
        return UUID.nameUUIDFromBytes(("computed:" + programId + ":" + node).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public boolean input(UUID id, double value) {
        Integer node = widgetNodes.get(id);
        if (node == null || graph == null || graph.node(node) == null) {
            return false;
        }
        NodeData data = graph.node(node);
        State state = states.computeIfAbsent(node, k -> new State());
        switch (data.type.name()) {
            case "button_widget" -> state.pulseUntil = (int) now + PULSE_TICKS;
            case "slider_widget" -> {
                double min = number(inputValue(node, 0));
                double max = number(inputValue(node, 1));
                double step = parse(data.field("step"));
                double v = min + Math.max(0, Math.min(1, value)) * (max - min);
                if (step > 0) {
                    v = min + Math.round((v - min) / step) * step;
                }
                state.values[0] = Math.max(Math.min(min, max), Math.min(Math.max(min, max), v));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    public void tick(Level level, ComputerGraph graph) {
        this.level = level;
        this.graph = graph;
        this.now = level.getGameTime();
        this.facing = computer.getBlockState().getValue(dev.propulsionteam.computed.content.blocks.ComputerBlock.FACING);
        java.util.Arrays.fill(driven, 0);
        live.clear();
        if (CREATE) {
            dev.propulsionteam.computed.integration.create.CreateRedstoneLinks.begin(computer);
        }

        int count = graph.nodes().size();
        out = new Object[count][];
        source = new int[count][][];
        int[] indegree = new int[count];
        for (int i = 0; i < count; i++) {
            source[i] = new int[graph.nodes().get(i).type.inputs().size()][];
        }
        for (Connection c : graph.connections()) {
            source[c.toNode()][c.toPort()] = new int[] {c.fromNode(), c.fromPort()};
            indegree[c.toNode()]++;
        }
        ArrayDeque<Integer> ready = new ArrayDeque<>();
        for (int i = 0; i < count; i++) {
            if (indegree[i] == 0) {
                ready.add(i);
            }
        }
        List<List<Integer>> successors = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            successors.add(new ArrayList<>());
        }
        for (Connection c : graph.connections()) {
            successors.get(c.fromNode()).add(c.toNode());
        }
        widgetNodes.clear();
        while (!ready.isEmpty()) {
            int node = ready.poll();
            evaluate(node);
            for (int next : successors.get(node)) {
                if (--indegree[next] == 0) {
                    ready.add(next);
                }
            }
        }
        firstTick = false;
        if (CREATE) {
            dev.propulsionteam.computed.integration.create.CreateRedstoneLinks.end(computer);
        }
        computer.applyOutputs(driven);
    }

    // ------------------------------------------------------------------ helpers

    private static double parse(String text) {
        try {
            return text == null ? 0 : Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static double number(Object value) {
        if (value instanceof Double d) {
            return d;
        }
        if (value instanceof String s) {
            return parse(s);
        }
        return 0;
    }

    private static String text(Object value) {
        if (value instanceof String s) {
            return s;
        }
        if (value instanceof Double d) {
            return PortType.format(d);
        }
        return "";
    }

    private Object inputValue(int node, int port) {
        int[] from = source[node][port];
        if (from != null && out[from[0]] != null) {
            return out[from[0]][from[1]];
        }
        NodeData data = graph.nodes().get(node);
        String raw = data.inputs[port];
        return switch (data.type.inputs().get(port).type()) {
            case NUMBER -> parse(raw);
            case BOOLEAN -> "true".equals(raw) ? 1.0 : 0.0;
            case STRING -> raw;
            default -> null;
        };
    }

    private double num(int node, int port) {
        return number(inputValue(node, port));
    }

    private boolean flag(int node, int port) {
        return num(node, port) != 0;
    }

    private State state(int node) {
        return states.computeIfAbsent(node, k -> new State());
    }

    private static double bit(boolean value) {
        return value ? 1.0 : 0.0;
    }

    private Direction direction(String name) {
        return switch (name == null ? "front" : name) {
            case "back" -> facing.getOpposite();
            case "left" -> facing.getCounterClockWise();
            case "right" -> facing.getClockWise();
            case "up" -> Direction.UP;
            case "down" -> Direction.DOWN;
            default -> facing;
        };
    }

    private static TextAlignment alignment(String name) {
        return switch (name == null ? "center" : name) {
            case "left" -> TextAlignment.LEFT;
            case "right" -> TextAlignment.RIGHT;
            default -> TextAlignment.CENTER;
        };
    }

    // ------------------------------------------------------------------ evaluation

    private void evaluate(int node) {
        NodeData data = graph.nodes().get(node);
        NodeType type = data.type;
        Object[] result = new Object[type.outputs().size()];
        out[node] = result;
        State state = state(node);
        String name = type.name();

        switch (name) {
            case "tick" -> {
                result[0] = (double) now;
                result[1] = 1.0;
            }
            case "pulse" -> {
                double period = Math.max(1, parse(data.field("period")));
                result[0] = bit(now % (long) period == 0);
            }
            case "constant" -> result[0] = parse(data.field("value"));
            case "color_source" -> result[0] = parse(data.field("color"));
            case "oscillator" -> {
                double period = Math.max(1, parse(data.field("period")));
                result[0] = Math.sin(now * 2 * Math.PI / period) * parse(data.field("amplitude"));
            }
            case "random" -> {
                double min = parse(data.field("minimum"));
                double max = parse(data.field("maximum"));
                result[0] = min + random.nextDouble() * (max - min);
            }
            case "text_source" -> result[0] = data.field("text");
            case "concatenate" -> result[0] = text(inputValue(node, 0)) + text(inputValue(node, 1));
            case "world_time" -> result[0] = (double) level.getDayTime();
            case "block_location" -> {
                result[0] = (double) computerPos.getX();
                result[1] = (double) computerPos.getY();
                result[2] = (double) computerPos.getZ();
            }
            case "block_rotation" -> {
                result[0] = (double) facing.toYRot();
                result[1] = 0.0;
                result[2] = 0.0;
            }
            case "block_presence" -> result[0] = bit(!level.getBlockState(
                    computerPos.relative(direction(data.field("face")))).isAir());
            case "redstone_input" -> {
                Direction dir = direction(data.field("face"));
                result[0] = (double) level.getSignal(computerPos.relative(dir), dir);
            }
            case "comparator_read" -> {
                BlockPos target = computerPos.relative(direction(data.field("face")));
                var targetState = level.getBlockState(target);
                result[0] = targetState.hasAnalogOutputSignal()
                        ? (double) targetState.getAnalogOutputSignal(level, target)
                        : 0.0;
            }
            case "event_sender" -> {
                boolean trigger = flag(node, 0);
                if (trigger && state.values[0] == 0) {
                    EventBus.fire(data.field("event_name"), now);
                }
                state.values[0] = bit(trigger);
            }
            case "event_receiver" -> {
                long last = EventBus.last(data.field("event_name"));
                boolean fired = last > 0 && last > state.values[0] && last >= now - 1;
                if (last > 0) {
                    state.values[0] = last;
                }
                result[0] = bit(fired);
            }
            case "redstone_output" -> {
                boolean active = flag(node, 0) || flag(node, 1);
                int power = active ? (int) Math.max(0, Math.min(15, Math.round(num(node, 2)))) : 0;
                int face = direction(data.field("face")).get3DDataValue();
                driven[face] = Math.max(driven[face], power);
            }
            case "command" -> {
                boolean active = flag(node, 0) || flag(node, 1);
                if (active && state.values[0] == 0) {
                    computer.runCommand(data.field("command"));
                }
                state.values[0] = bit(active);
            }
            case "display" -> live.put(node, new double[] {num(node, 0)});
            case "rgb_preview" -> live.put(node, new double[] {num(node, 0), num(node, 1), num(node, 2)});
            case "create_kinetic" -> {
                if (CREATE) {
                    BlockPos target = computerPos.relative(direction(data.field("face")));
                    result[0] = dev.propulsionteam.computed.integration.create.CreateKineticAccess.speed(level, target);
                    result[1] = dev.propulsionteam.computed.integration.create.CreateKineticAccess.stress(level, target);
                    result[2] = dev.propulsionteam.computed.integration.create.CreateKineticAccess.capacity(level, target);
                }
            }
            case "create_link_receiver" -> {
                if (CREATE) {
                    result[0] = (double) dev.propulsionteam.computed.integration.create.CreateRedstoneLinks.receive(
                            computer, node, data.field("first"), data.field("second"));
                }
            }
            case "create_link_sender" -> {
                if (CREATE) {
                    boolean active = flag(node, 0) || flag(node, 1);
                    dev.propulsionteam.computed.integration.create.CreateRedstoneLinks.transmit(
                            computer, node, data.field("first"), data.field("second"),
                            active ? (int) Math.round(num(node, 2)) : 0);
                }
            }
            case "cmp_approx" -> result[0] = bit(Math.abs(num(node, 0) - num(node, 1)) <= parse(data.field("epsilon")));
            case "level_to_bool" -> result[0] = bit(num(node, 0) >= parse(data.field("threshold")));
            case "schmitt" -> {
                double v = num(node, 0);
                if (v >= parse(data.field("high"))) {
                    state.values[0] = 1;
                } else if (v <= parse(data.field("low"))) {
                    state.values[0] = 0;
                }
                result[0] = state.values[0];
            }
            case "edge_rise", "edge_fall" -> {
                double value = num(node, 0);
                boolean rise = name.equals("edge_rise");
                boolean fired = !firstTick && (rise ? value != 0 && state.values[0] == 0 : value == 0 && state.values[0] != 0);
                state.values[0] = value != 0 ? 1 : 0;
                result[0] = bit(fired);
            }
            case "counter" -> {
                state.values[0] += num(node, 0) * parse(data.field("step"));
                result[0] = state.values[0];
            }
            case "average" -> {
                state.values[1] += 1;
                state.values[0] += (num(node, 0) - state.values[0]) / state.values[1];
                result[0] = state.values[0];
            }
            case "delay" -> {
                int length = (int) Math.max(0, Math.min(200, parse(data.field("delay")))) + 1;
                if (state.ring == null || state.ring.length != length) {
                    state.ring = new double[length];
                    state.values[1] = 0;
                }
                int head = (int) state.values[1];
                result[0] = state.ring[head];
                state.ring[head] = num(node, 0);
                state.values[1] = (head + 1) % length;
            }
            case "pass_every_n" -> {
                boolean trigger = flag(node, 0);
                boolean fired = false;
                if (trigger && state.values[1] == 0) {
                    state.values[0] += 1;
                    if (state.values[0] >= Math.max(1, parse(data.field("count")))) {
                        state.values[0] = 0;
                        fired = true;
                    }
                }
                state.values[1] = trigger ? 1 : 0;
                result[0] = bit(fired);
            }
            case "sample_hold" -> {
                boolean clock = flag(node, 1);
                if (clock && state.values[1] == 0) {
                    state.values[0] = num(node, 0);
                }
                state.values[1] = bit(clock);
                result[0] = state.values[0];
            }
            case "sr_latch" -> {
                if (flag(node, 1)) {
                    state.values[0] = 0;
                } else if (flag(node, 0)) {
                    state.values[0] = 1;
                }
                result[0] = state.values[0];
            }
            case "d_flipflop" -> {
                boolean clock = flag(node, 1);
                if (clock && state.values[1] == 0) {
                    state.values[0] = bit(flag(node, 0));
                }
                state.values[1] = bit(clock);
                result[0] = state.values[0];
            }
            case "text_widget", "clock_widget", "button_widget", "slider_widget", "progress_bar_widget" ->
                    evaluateWidget(node, data, state, result);
            case "monitor" -> evaluateMonitor(node, data);
            default -> {
                if (type.computable()) {
                    double[] in = new double[type.inputs().size()];
                    for (int i = 0; i < in.length; i++) {
                        in[i] = num(node, i);
                    }
                    double[] values = new double[result.length];
                    type.compute(in, values);
                    for (int i = 0; i < result.length; i++) {
                        result[i] = values[i];
                    }
                }
            }
        }
        for (int i = 0; i < result.length; i++) {
            if (result[i] == null && type.outputs().get(i).type() == PortType.NUMBER) {
                result[i] = 0.0;
            } else if (result[i] == null && type.outputs().get(i).type() == PortType.BOOLEAN) {
                result[i] = 0.0;
            }
        }
    }

    private void evaluateWidget(int node, NodeData data, State state, Object[] result) {
        UUID id = widgetId(node);
        widgetNodes.put(id, node);
        int x = (int) parse(data.field("x"));
        int y = (int) parse(data.field("y"));
        int w = (int) Math.max(1, parse(data.field("width")));
        int h = (int) Math.max(1, parse(data.field("height")));
        Widget raw;
        switch (data.type.name()) {
            case "text_widget" -> raw = new TextWidget(id, x, y, w, h, text(inputValue(node, 0)),
                    (int) (long) num(node, 1), alignment(data.field("alignment")));
            case "clock_widget" -> raw = new ClockWidget(id, x, y, w, h, (int) (long) num(node, 0),
                    "true".equals(data.field("show_seconds")), alignment(data.field("alignment")));
            case "button_widget" -> {
                raw = new ButtonWidget(id, x, y, w, h, text(inputValue(node, 0)), (int) (long) num(node, 1));
                result[1] = bit(now < state.pulseUntil);
            }
            case "slider_widget" -> {
                double min = num(node, 0);
                double max = num(node, 1);
                raw = new SliderWidget(id, x, y, w, h, state.values[0], min, max, (int) (long) num(node, 2),
                        parse(data.field("step")));
                result[1] = state.values[0];
            }
            default -> raw = new ProgressBarWidget(id, x, y, w, h, num(node, 0), num(node, 1),
                    (int) (long) num(node, 2), (int) parse(data.field("segments")));
        }
        LayoutManagedWidget.LayoutMode mode = "line".equals(data.field("layout_mode"))
                ? LayoutManagedWidget.LayoutMode.LINE
                : LayoutManagedWidget.LayoutMode.MANUAL;
        LayoutManagedWidget.Fit fit = "fill".equals(data.field("fit"))
                ? LayoutManagedWidget.Fit.FILL
                : LayoutManagedWidget.Fit.AUTO;
        result[0] = new LayoutManagedWidget(raw, mode, (int) parse(data.field("line")), parse(data.field("span")), fit);
    }

    private void evaluateMonitor(int node, NodeData data) {
        List<Widget> widgets = new ArrayList<>();
        for (int port = 0; port < data.type.inputs().size(); port++) {
            if (inputValue(node, port) instanceof Widget widget) {
                widgets.add(widget);
            }
        }
        BlockPos target = computerPos.relative(direction(data.field("face")));
        BlockEntity entity = level.isLoaded(target) ? level.getBlockEntity(target) : null;
        if (entity instanceof dev.propulsionteam.computed.content.projector.ProjectorBlockEntity projector) {
            projector.bindOwner(computerPos);
            projector.setWidth(parse(data.field("width")));
            projector.setDistance((int) Math.round(parse(data.field("distance"))));
            projector.setDrawList(new WidgetDrawList(
                    MonitorWidgetLayout.resolve(widgets, projector.logicalWidth(), projector.logicalHeight())));
            return;
        }
        if (!(entity instanceof MonitorBlockEntity cell)) {
            return;
        }
        MonitorBlockEntity origin = cell.findOrigin();
        if (origin == null) {
            return;
        }
        int screenW = origin.getWidth() * dev.propulsionteam.computed.network.ComputedNetworking.SCREEN_PX_PER_BLOCK;
        int screenH = origin.getHeight() * dev.propulsionteam.computed.network.ComputedNetworking.SCREEN_PX_PER_BLOCK;
        origin.bindOwner(computerPos);
        origin.setDrawList(new WidgetDrawList(MonitorWidgetLayout.resolve(widgets, screenW, screenH)));
    }
}
