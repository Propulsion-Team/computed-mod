package dev.propulsionteam.computed.graph.edit;

import dev.propulsionteam.computed.graph.ComputerGraph;
import dev.propulsionteam.computed.graph.GraphCodec;
import dev.propulsionteam.computed.graph.NodeData;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.NodeTypes;
import dev.propulsionteam.computed.graph.Section;
import net.minecraft.network.FriendlyByteBuf;

public sealed interface GraphEdit {
    int MAX_TEXT = 256;
    int MAX_IMPORT_BYTES = 30_000;
    float MAX_COORD = 100_000f;

    boolean apply(ComputerGraph graph);

    void write(FriendlyByteBuf buf);

    boolean structural();

    static GraphEdit read(FriendlyByteBuf buf) {
        int tag = buf.readUnsignedByte();
        return switch (tag) {
            case 0 -> new AddNode(buf.readVarInt(), buf.readFloat(), buf.readFloat());
            case 1 -> new RemoveNode(buf.readVarInt());
            case 2 -> new MoveNode(buf.readVarInt(), buf.readFloat(), buf.readFloat());
            case 3 -> new Connect(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
            case 4 -> new Disconnect(buf.readVarInt(), buf.readVarInt());
            case 5 -> new SetInput(buf.readVarInt(), buf.readVarInt(), buf.readUtf(MAX_TEXT));
            case 6 -> new SetField(buf.readVarInt(), buf.readVarInt(), buf.readUtf(MAX_TEXT));
            case 7 -> new AddSection(buf.readUtf(MAX_TEXT), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readVarInt());
            case 8 -> new MoveSection(buf.readVarInt(), buf.readFloat(), buf.readFloat());
            case 9 -> new ResizeSection(buf.readVarInt(), buf.readFloat(), buf.readFloat());
            case 10 -> new RenameSection(buf.readVarInt(), buf.readUtf(MAX_TEXT));
            case 11 -> new RemoveSection(buf.readVarInt());
            case 12 -> new ReplaceGraph(buf.readByteArray(MAX_IMPORT_BYTES));
            default -> throw new IllegalArgumentException("Unknown edit " + tag);
        };
    }

    private static boolean sane(float value) {
        return Float.isFinite(value) && Math.abs(value) <= MAX_COORD;
    }

    record AddNode(int type, float x, float y) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            NodeType nodeType = NodeTypes.get(type);
            if (nodeType == null || !sane(x) || !sane(y) || graph.nodes().size() >= ComputerGraph.MAX_NODES) {
                return false;
            }
            graph.add(nodeType, x, y);
            return true;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(0);
            buf.writeVarInt(type);
            buf.writeFloat(x);
            buf.writeFloat(y);
        }

        @Override
        public boolean structural() {
            return true;
        }
    }

    record RemoveNode(int node) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            return graph.removeNode(node);
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(1);
            buf.writeVarInt(node);
        }

        @Override
        public boolean structural() {
            return true;
        }
    }

    record MoveNode(int node, float x, float y) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            NodeData data = graph.node(node);
            if (data == null || !sane(x) || !sane(y)) {
                return false;
            }
            data.x = x;
            data.y = y;
            return true;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(2);
            buf.writeVarInt(node);
            buf.writeFloat(x);
            buf.writeFloat(y);
        }

        @Override
        public boolean structural() {
            return false;
        }
    }

    record Connect(int fromNode, int fromPort, int toNode, int toPort) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            return graph.connect(fromNode, fromPort, toNode, toPort);
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(3);
            buf.writeVarInt(fromNode);
            buf.writeVarInt(fromPort);
            buf.writeVarInt(toNode);
            buf.writeVarInt(toPort);
        }

        @Override
        public boolean structural() {
            return false;
        }
    }

    record Disconnect(int toNode, int toPort) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            return graph.disconnect(toNode, toPort);
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(4);
            buf.writeVarInt(toNode);
            buf.writeVarInt(toPort);
        }

        @Override
        public boolean structural() {
            return false;
        }
    }

    record SetInput(int node, int port, String value) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            NodeData data = graph.node(node);
            if (data == null || port < 0 || port >= data.inputs.length) {
                return false;
            }
            String clean = data.type.inputs().get(port).type().sanitize(value);
            if (clean == null) {
                return false;
            }
            data.inputs[port] = clean;
            return true;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(5);
            buf.writeVarInt(node);
            buf.writeVarInt(port);
            buf.writeUtf(value, MAX_TEXT);
        }

        @Override
        public boolean structural() {
            return false;
        }
    }

    record SetField(int node, int field, String value) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            NodeData data = graph.node(node);
            if (data == null || field < 0 || field >= data.fields.length) {
                return false;
            }
            String clean = data.type.fields().get(field).sanitize(value);
            if (clean == null) {
                return false;
            }
            data.fields[field] = clean;
            return true;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(6);
            buf.writeVarInt(node);
            buf.writeVarInt(field);
            buf.writeUtf(value, MAX_TEXT);
        }

        @Override
        public boolean structural() {
            return false;
        }
    }

    record AddSection(String title, float x, float y, float width, float height, int color) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            if (graph.sections().size() >= ComputerGraph.MAX_SECTIONS || title.length() > MAX_TEXT
                    || !sane(x) || !sane(y) || !sane(width) || !sane(height) || width < 16 || height < 16) {
                return false;
            }
            graph.sections().add(new Section(title, x, y, width, height, color));
            return true;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(7);
            buf.writeUtf(title, MAX_TEXT);
            buf.writeFloat(x);
            buf.writeFloat(y);
            buf.writeFloat(width);
            buf.writeFloat(height);
            buf.writeVarInt(color);
        }

        @Override
        public boolean structural() {
            return false;
        }
    }

    record MoveSection(int section, float x, float y) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            Section target = graph.section(section);
            if (target == null || !sane(x) || !sane(y)) {
                return false;
            }
            target.x = x;
            target.y = y;
            return true;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(8);
            buf.writeVarInt(section);
            buf.writeFloat(x);
            buf.writeFloat(y);
        }

        @Override
        public boolean structural() {
            return false;
        }
    }

    record ResizeSection(int section, float width, float height) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            Section target = graph.section(section);
            if (target == null || !sane(width) || !sane(height) || width < 16 || height < 16) {
                return false;
            }
            target.width = width;
            target.height = height;
            return true;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(9);
            buf.writeVarInt(section);
            buf.writeFloat(width);
            buf.writeFloat(height);
        }

        @Override
        public boolean structural() {
            return false;
        }
    }

    record RenameSection(int section, String title) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            Section target = graph.section(section);
            if (target == null || title.length() > MAX_TEXT) {
                return false;
            }
            target.title = title;
            return true;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(10);
            buf.writeVarInt(section);
            buf.writeUtf(title, MAX_TEXT);
        }

        @Override
        public boolean structural() {
            return false;
        }
    }

    record RemoveSection(int section) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            if (graph.section(section) == null) {
                return false;
            }
            graph.sections().remove(section);
            return true;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(11);
            buf.writeVarInt(section);
        }

        @Override
        public boolean structural() {
            return false;
        }
    }

    record ReplaceGraph(byte[] data) implements GraphEdit {
        @Override
        public boolean apply(ComputerGraph graph) {
            if (data.length > MAX_IMPORT_BYTES) {
                return false;
            }
            try {
                graph.replaceWith(GraphCodec.decode(data));
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(12);
            buf.writeByteArray(data);
        }

        @Override
        public boolean structural() {
            return true;
        }
    }
}
