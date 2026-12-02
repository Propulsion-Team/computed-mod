package dev.propulsionteam.computed.graph.nodes.flow;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodePulse extends NodeType {
    public static final int ID = 0x02;

    public NodePulse() {
        super(ID, "pulse", "flow");
        output("pulse", PortType.BOOLEAN);
        field(FieldDef.number("period", 20).range(1, 20));
    }
}
