package dev.propulsionteam.computed.graph.nodes.utility;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeConstant extends NodeType {
    public static final int ID = 0x07;

    public NodeConstant() {
        super(ID, "constant", "utility");
        output("value");
        field(FieldDef.number("value", 10));
    }
}
