package dev.propulsionteam.computed.graph.nodes.io;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeDisplay extends NodeType {
    public static final int ID = 0x72;

    public NodeDisplay() {
        super(ID, "display", "io");
        input("value", 0.0);
    }
}
