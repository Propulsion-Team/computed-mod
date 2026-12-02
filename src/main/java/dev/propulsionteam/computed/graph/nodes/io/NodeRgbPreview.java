package dev.propulsionteam.computed.graph.nodes.io;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeRgbPreview extends NodeType {
    public static final int ID = 0x73;

    public NodeRgbPreview() {
        super(ID, "rgb_preview", "io");
        input("red", 0.0);
        input("green", 0.0);
        input("blue", 0.0);
    }
}
