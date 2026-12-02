package dev.propulsionteam.computed.graph.nodes.logic;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeEdgeFall extends NodeType {
    public static final int ID = 0x4E;

    public NodeEdgeFall() {
        super(ID, "edge_fall", "logic");
        input("value", PortType.BOOLEAN, "false");
        output("pulse", PortType.BOOLEAN);
    }
}
