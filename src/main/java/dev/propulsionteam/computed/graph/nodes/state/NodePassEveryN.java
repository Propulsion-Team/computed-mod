package dev.propulsionteam.computed.graph.nodes.state;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodePassEveryN extends NodeType {
    public static final int ID = 0x62;

    public NodePassEveryN() {
        super(ID, "pass_every_n", "state");
        input("trigger", PortType.BOOLEAN, "false");
        output("pulse", PortType.BOOLEAN);
        field(FieldDef.number("count", 2).min(1));
    }
}
