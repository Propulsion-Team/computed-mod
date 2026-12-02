package dev.propulsionteam.computed.graph.nodes.world;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeRedstoneInput extends NodeType {
    public static final int ID = 0xA5;

    public NodeRedstoneInput() {
        super(ID, "redstone_input", "world");
        output("level");
        field(FieldDef.direction("face", "front"));
    }
}
