package dev.propulsionteam.computed.graph.nodes.logic;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeEdgeRise extends NodeType {
    public static final int ID = 0x4D;

    public NodeEdgeRise() {
        super(ID, "edge_rise", "logic");
        input("value", PortType.BOOLEAN, "false");
        output("pulse", PortType.BOOLEAN);
    }
}
