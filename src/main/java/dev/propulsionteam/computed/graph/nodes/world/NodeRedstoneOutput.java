package dev.propulsionteam.computed.graph.nodes.world;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeRedstoneOutput extends NodeType {
    public static final int ID = 0xA6;

    public NodeRedstoneOutput() {
        super(ID, "redstone_output", "world");
        input("trigger", PortType.BOOLEAN, "false");
        input("event", PortType.EVENT);
        input("level", 0.0);
        field(FieldDef.direction("face", "front"));
    }
}
