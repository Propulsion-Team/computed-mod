package dev.propulsionteam.computed.graph.nodes.state;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeSampleHold extends NodeType {
    public static final int ID = 0x63;

    public NodeSampleHold() {
        super(ID, "sample_hold", "state");
        input("value", 0.0);
        input("clock", PortType.BOOLEAN, "false");
        output("held");
    }
}
