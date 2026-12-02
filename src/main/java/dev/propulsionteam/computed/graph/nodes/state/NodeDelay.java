package dev.propulsionteam.computed.graph.nodes.state;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeDelay extends NodeType {
    public static final int ID = 0x61;

    public NodeDelay() {
        super(ID, "delay", "state");
        input("value", 0.0);
        output("delayed");
        field(FieldDef.number("delay", 1).range(0, 200));
    }
}
