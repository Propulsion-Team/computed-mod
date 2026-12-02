package dev.propulsionteam.computed.graph.nodes.world;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeWorldTime extends NodeType {
    public static final int ID = 0xA0;

    public NodeWorldTime() {
        super(ID, "world_time", "world");
        output("time");
    }
}
