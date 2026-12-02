package dev.propulsionteam.computed.graph;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

public final class GraphCodec {
    public static final int VERSION = 3;
    private static final int MAX_COUNT = 1_000_000;
    private static final float FIXED_SCALE = 16f;

    private GraphCodec() {}

    public static byte[] encode(ComputerGraph graph) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buf.writeByte(VERSION);

            buf.writeVarInt(graph.nodes().size());
            for (NodeData node : graph.nodes()) {
                buf.writeVarInt(node.type.id());
                writeFixed(buf, node.x);
                writeFixed(buf, node.y);

                int overrides = 0;
                for (int i = 0; i < node.inputs.length; i++) {
                    if (!node.inputs[i].equals(node.type.inputs().get(i).defaultValue())) {
                        overrides++;
                    }
                }
                buf.writeVarInt(overrides);
                for (int i = 0; i < node.inputs.length; i++) {
                    if (!node.inputs[i].equals(node.type.inputs().get(i).defaultValue())) {
                        buf.writeVarInt(i);
                        buf.writeUtf(node.inputs[i]);
                    }
                }

                overrides = 0;
                for (int i = 0; i < node.fields.length; i++) {
                    if (!node.fields[i].equals(node.type.fields().get(i).defaultValue())) {
                        overrides++;
                    }
                }
                buf.writeVarInt(overrides);
                for (int i = 0; i < node.fields.length; i++) {
                    if (!node.fields[i].equals(node.type.fields().get(i).defaultValue())) {
                        buf.writeVarInt(i);
                        buf.writeUtf(node.fields[i]);
                    }
                }
            }

            buf.writeVarInt(graph.connections().size());
            for (Connection connection : graph.connections()) {
                buf.writeVarInt(connection.fromNode());
                buf.writeVarInt(connection.fromPort());
                buf.writeVarInt(connection.toNode());
                buf.writeVarInt(connection.toPort());
            }

            buf.writeVarInt(graph.sections().size());
            for (Section section : graph.sections()) {
                buf.writeUtf(section.title);
                writeFixed(buf, section.x);
                writeFixed(buf, section.y);
                writeFixed(buf, section.width);
                writeFixed(buf, section.height);
                buf.writeVarInt(section.color);
            }

            byte[] out = new byte[buf.readableBytes()];
            buf.readBytes(out);
            return out;
        } finally {
            buf.release();
        }
    }

    public static ComputerGraph decode(byte[] data) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        try {
            int version = buf.readUnsignedByte();
            if (version != VERSION) {
                throw new IllegalArgumentException("Unsupported graph version " + version);
            }
            ComputerGraph graph = new ComputerGraph();

            int nodeCount = readCount(buf);
            for (int i = 0; i < nodeCount; i++) {
                int typeId = buf.readVarInt();
                NodeType type = NodeTypes.get(typeId);
                if (type == null) {
                    throw new IllegalArgumentException("Unknown node type 0x" + Integer.toHexString(typeId));
                }
                NodeData node = new NodeData(type, readFixed(buf), readFixed(buf));
                int overrides = buf.readVarInt();
                if (overrides < 0 || overrides > node.inputs.length) {
                    throw new IllegalArgumentException("Bad input override count " + overrides);
                }
                for (int o = 0; o < overrides; o++) {
                    int port = buf.readVarInt();
                    if (port < 0 || port >= node.inputs.length) {
                        throw new IllegalArgumentException("Bad input port " + port);
                    }
                    String value = type.inputs().get(port).type().sanitize(buf.readUtf());
                    if (value == null) {
                        throw new IllegalArgumentException("Bad input value");
                    }
                    node.inputs[port] = value;
                }
                overrides = buf.readVarInt();
                if (overrides < 0 || overrides > node.fields.length) {
                    throw new IllegalArgumentException("Bad field override count " + overrides);
                }
                for (int o = 0; o < overrides; o++) {
                    int field = buf.readVarInt();
                    if (field < 0 || field >= node.fields.length) {
                        throw new IllegalArgumentException("Bad field " + field);
                    }
                    String value = type.fields().get(field).sanitize(buf.readUtf());
                    if (value == null) {
                        throw new IllegalArgumentException("Bad field value");
                    }
                    node.fields[field] = value;
                }
                graph.nodes().add(node);
            }

            int connectionCount = readCount(buf);
            for (int i = 0; i < connectionCount; i++) {
                int fromNode = buf.readVarInt();
                int fromPort = buf.readVarInt();
                int toNode = buf.readVarInt();
                int toPort = buf.readVarInt();
                NodeData from = graph.node(fromNode);
                NodeData to = graph.node(toNode);
                if (from == null || to == null
                        || fromPort < 0 || fromPort >= from.type.outputs().size()
                        || toPort < 0 || toPort >= to.type.inputs().size()
                        || from.type.outputs().get(fromPort).type() != to.type.inputs().get(toPort).type()) {
                    throw new IllegalArgumentException("Bad connection");
                }
                graph.connections().add(new Connection(fromNode, fromPort, toNode, toPort));
            }

            int sectionCount = readCount(buf);
            for (int i = 0; i < sectionCount; i++) {
                graph.sections().add(new Section(buf.readUtf(256), readFixed(buf), readFixed(buf),
                        readFixed(buf), readFixed(buf), buf.readVarInt()));
            }
            return graph;
        } finally {
            buf.release();
        }
    }

    private static int readCount(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_COUNT) {
            throw new IllegalArgumentException("Bad count " + count);
        }
        return count;
    }

    private static void writeFixed(FriendlyByteBuf buf, float value) {
        long n = Math.round(value * FIXED_SCALE);
        buf.writeVarLong((n << 1) ^ (n >> 63));
    }

    private static float readFixed(FriendlyByteBuf buf) {
        long z = buf.readVarLong();
        long n = (z >>> 1) ^ -(z & 1);
        return n / FIXED_SCALE;
    }
}
