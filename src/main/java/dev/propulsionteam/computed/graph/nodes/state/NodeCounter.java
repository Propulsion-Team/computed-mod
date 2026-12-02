package dev.propulsionteam.computed.graph.nodes.state;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeCounter extends NodeType {
    public static final int ID = 0x60;

    public NodeCounter() {
        super(ID, "counter", "state");
        input("increment", 0.0);
        output("count");
        field(FieldDef.number("step", 1));
    }
}
