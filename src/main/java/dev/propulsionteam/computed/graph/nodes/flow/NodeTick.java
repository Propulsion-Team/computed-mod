package dev.propulsionteam.computed.graph.nodes.flow;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeTick extends NodeType {
    public static final int ID = 0x01;

    public NodeTick() {
        super(ID, "tick", "flow");
        output("tick");
        output("delta");
        field(FieldDef.number("rate", 20).range(0, 20));
    }
}
