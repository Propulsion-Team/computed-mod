package dev.propulsionteam.computed.graph.nodes.math;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeAverage extends NodeType {
    public static final int ID = 0x2A;

    public NodeAverage() {
        super(ID, "average", "math");
        input("value", 0.0);
        output("mean");
    }
}
