package dev.propulsionteam.computed.graph;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public class ComputerGraph {
    public static final int MAX_NODES = 2000;
    public static final int MAX_SECTIONS = 200;

    private final List<NodeData> nodes = new ArrayList<>();
    private final List<Connection> connections = new ArrayList<>();
    private final List<Section> sections = new ArrayList<>();

    public List<NodeData> nodes() {
        return nodes;
    }

    public List<Connection> connections() {
        return connections;
    }

    public List<Section> sections() {
        return sections;
    }

    public NodeData node(int index) {
        return index >= 0 && index < nodes.size() ? nodes.get(index) : null;
    }

    public Section section(int index) {
        return index >= 0 && index < sections.size() ? sections.get(index) : null;
    }

    public int add(NodeType type, float x, float y) {
        nodes.add(new NodeData(type, x, y));
        return nodes.size() - 1;
    }

    public Connection inputConnection(int node, int port) {
        for (Connection connection : connections) {
            if (connection.toNode() == node && connection.toPort() == port) {
                return connection;
            }
        }
        return null;
    }

    public boolean canConnect(int fromNode, int fromPort, int toNode, int toPort) {
        NodeData from = node(fromNode);
        NodeData to = node(toNode);
        if (from == null || to == null || fromNode == toNode) {
            return false;
        }
        if (fromPort < 0 || fromPort >= from.type.outputs().size()
                || toPort < 0 || toPort >= to.type.inputs().size()) {
            return false;
        }
        if (from.type.outputs().get(fromPort).type() != to.type.inputs().get(toPort).type()) {
            return false;
        }
        return !reaches(toNode, fromNode);
    }

    public boolean connect(int fromNode, int fromPort, int toNode, int toPort) {
        if (!canConnect(fromNode, fromPort, toNode, toPort)) {
            return false;
        }
        connections.removeIf(c -> c.toNode() == toNode && c.toPort() == toPort);
        connections.add(new Connection(fromNode, fromPort, toNode, toPort));
        return true;
    }

    public boolean disconnect(int toNode, int toPort) {
        return connections.removeIf(c -> c.toNode() == toNode && c.toPort() == toPort);
    }

    public boolean removeNode(int index) {
        if (node(index) == null) {
            return false;
        }
        nodes.remove(index);
        List<Connection> kept = new ArrayList<>();
        for (Connection c : connections) {
            if (c.fromNode() == index || c.toNode() == index) {
                continue;
            }
            kept.add(new Connection(
                    c.fromNode() > index ? c.fromNode() - 1 : c.fromNode(), c.fromPort(),
                    c.toNode() > index ? c.toNode() - 1 : c.toNode(), c.toPort()));
        }
        connections.clear();
        connections.addAll(kept);
        return true;
    }

    private boolean reaches(int start, int target) {
        boolean[] seen = new boolean[nodes.size()];
        List<Integer> stack = new ArrayList<>();
        stack.add(start);
        while (!stack.isEmpty()) {
            int current = stack.remove(stack.size() - 1);
            if (current == target) {
                return true;
            }
            if (seen[current]) {
                continue;
            }
            seen[current] = true;
            for (Connection c : connections) {
                if (c.fromNode() == current) {
                    stack.add(c.toNode());
                }
            }
        }
        return false;
    }

    public void replaceWith(ComputerGraph other) {
        nodes.clear();
        nodes.addAll(other.nodes);
        connections.clear();
        connections.addAll(other.connections);
        sections.clear();
        sections.addAll(other.sections);
    }

    private int node(String name, float x, float y) {
        return add(NodeTypes.byName(name), x, y);
    }

    private void in(int node, int port, String value) {
        nodes.get(node).inputs[port] = value;
    }

    private void field(int node, String name, String value) {
        NodeData data = nodes.get(node);
        for (int i = 0; i < data.type.fields().size(); i++) {
            if (data.type.fields().get(i).name().equals(name)) {
                data.fields[i] = value;
            }
        }
    }

    public static ComputerGraph demo() {
        ComputerGraph g = new ComputerGraph();

        int tick = g.node("tick", 40, 60);
        int osc = g.node("oscillator", 40, 190);
        g.field(osc, "period", "80");
        int rnd = g.node("random", 40, 330);
        g.field(rnd, "maximum", "15");
        int pulse = g.node("pulse", 40, 440);
        g.field(pulse, "period", "40");

        int sin1 = g.node("sin", 270, 60);
        int half = g.node("multiply", 270, 150);
        g.in(half, 1, "0.5");
        int sin2 = g.node("sin", 270, 260);
        int level = g.node("map_range", 500, 60);
        g.in(level, 1, "-1");
        g.in(level, 3, "0");
        g.in(level, 4, "15");
        int green = g.node("map_range", 500, 250);
        g.in(green, 1, "-1");
        g.in(green, 4, "255");
        int red = g.node("map_range", 500, 440);
        g.in(red, 1, "-1");
        g.in(red, 4, "255");
        int blue = g.node("map_range", 500, 630);
        g.in(blue, 1, "-1");
        g.in(blue, 4, "255");
        int quant = g.node("quantize_redstone", 730, 60);

        int high = g.node("cmp_gt", 730, 150);
        g.in(high, 1, "8");
        int notHigh = g.node("logic_not", 960, 150);
        int rise = g.node("edge_rise", 960, 240);
        int boolLevel = g.node("bool_to_level", 960, 330);
        int counter = g.node("counter", 960, 440);
        int mux = g.node("mux", 730, 300);
        int toBool = g.node("level_to_bool", 730, 470);

        int d1 = g.node("display", 1190, 60);
        int d2 = g.node("display", 1190, 190);
        int d3 = g.node("display", 1190, 320);
        int preview = g.node("rgb_preview", 1190, 450);

        int title = g.node("text_source", 1450, 60);
        g.field(title, "text", "Computed demo");
        int text = g.node("text_widget", 1450, 150);
        int clock = g.node("clock_widget", 1450, 440);
        g.field(clock, "line", "2");
        int bar = g.node("progress_bar_widget", 1450, 620);
        g.in(bar, 1, "15");
        g.field(bar, "line", "3");
        int monitor = g.node("monitor", 1700, 150);

        g.connect(tick, 0, sin1, 0);
        g.connect(tick, 0, half, 0);
        g.connect(half, 0, sin2, 0);
        g.connect(sin1, 0, level, 0);
        g.connect(sin2, 0, green, 0);
        g.connect(sin1, 0, red, 0);
        g.connect(osc, 0, blue, 0);
        g.connect(level, 0, quant, 0);

        g.connect(quant, 0, high, 0);
        g.connect(high, 0, notHigh, 0);
        g.connect(high, 0, rise, 0);
        g.connect(rise, 0, boolLevel, 0);
        g.connect(boolLevel, 0, counter, 0);
        g.connect(pulse, 0, mux, 0);
        g.connect(quant, 0, mux, 1);
        g.connect(rnd, 0, mux, 2);
        g.connect(quant, 0, toBool, 0);

        g.connect(quant, 0, d1, 0);
        g.connect(mux, 0, d2, 0);
        g.connect(counter, 0, d3, 0);
        g.connect(red, 0, preview, 0);
        g.connect(green, 0, preview, 1);
        g.connect(blue, 0, preview, 2);

        g.connect(title, 0, text, 0);
        g.connect(text, 0, monitor, 0);
        g.connect(clock, 0, monitor, 1);
        g.connect(quant, 0, bar, 0);
        g.connect(bar, 0, monitor, 2);

        g.sections().add(new Section("Sources", 20, 20, 210, 530, 0));
        g.sections().add(new Section("Waves and color mapping", 250, 20, 700 - 220, 800, 1));
        g.sections().add(new Section("Logic and state", 710, 20, 480, 560, 2));
        g.sections().add(new Section("Outputs", 1170, 20, 250, 640, 3));
        g.sections().add(new Section("Monitor widgets", 1430, 20, 480, 760, 4));
        return g;
    }

    public byte[] toBytes() {
        return GraphCodec.encode(this);
    }

    public static ComputerGraph fromBytes(byte[] data) {
        return GraphCodec.decode(data);
    }

    public String toBase64() {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(toBytes());
    }

    public static ComputerGraph fromBase64(String text) {
        return fromBytes(Base64.getUrlDecoder().decode(text.trim()));
    }
}
