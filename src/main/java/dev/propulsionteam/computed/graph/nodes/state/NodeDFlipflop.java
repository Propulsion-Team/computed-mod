package dev.propulsionteam.computed.graph.nodes.state;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeDFlipflop extends NodeType {
    public static final int ID = 0x65;

    public NodeDFlipflop() {
        super(ID, "d_flipflop", "state");
        input("data", PortType.BOOLEAN, "false");
        input("clock", PortType.BOOLEAN, "false");
        output("q", PortType.BOOLEAN);
    }
}
