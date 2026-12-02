package dev.propulsionteam.computed.graph.nodes.state;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeSrLatch extends NodeType {
    public static final int ID = 0x64;

    public NodeSrLatch() {
        super(ID, "sr_latch", "state");
        input("set", PortType.BOOLEAN, "false");
        input("reset", PortType.BOOLEAN, "false");
        output("q", PortType.BOOLEAN);
    }
}
