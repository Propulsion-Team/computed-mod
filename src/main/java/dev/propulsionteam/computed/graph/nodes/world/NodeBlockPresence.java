package dev.propulsionteam.computed.graph.nodes.world;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeBlockPresence extends NodeType {
    public static final int ID = 0xA3;

    public NodeBlockPresence() {
        super(ID, "block_presence", "world");
        output("present", PortType.BOOLEAN);
        field(FieldDef.direction("face", "front"));
    }
}
