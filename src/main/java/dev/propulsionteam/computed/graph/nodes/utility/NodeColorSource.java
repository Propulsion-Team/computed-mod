package dev.propulsionteam.computed.graph.nodes.utility;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeColorSource extends NodeType {
    public static final int ID = 0x08;

    public NodeColorSource() {
        super(ID, "color_source", "utility");
        output("color");
        field(FieldDef.color("color", 4294928042L));
    }
}
