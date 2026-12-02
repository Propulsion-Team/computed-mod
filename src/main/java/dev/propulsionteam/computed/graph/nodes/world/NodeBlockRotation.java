package dev.propulsionteam.computed.graph.nodes.world;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeBlockRotation extends NodeType {
    public static final int ID = 0xA2;

    public NodeBlockRotation() {
        super(ID, "block_rotation", "world");
        output("yaw");
        output("pitch");
        output("roll");
    }
}
