package dev.propulsionteam.computed.graph.nodes.world;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeBlockLocation extends NodeType {
    public static final int ID = 0xA1;

    public NodeBlockLocation() {
        super(ID, "block_location", "world");
        output("x");
        output("y");
        output("z");
    }
}
