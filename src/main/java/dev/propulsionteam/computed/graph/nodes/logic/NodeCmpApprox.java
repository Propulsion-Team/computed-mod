package dev.propulsionteam.computed.graph.nodes.logic;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeCmpApprox extends NodeType {
    public static final int ID = 0x4C;

    public NodeCmpApprox() {
        super(ID, "cmp_approx", "logic");
        input("a", 0.0);
        input("b", 0.0);
        output("result", PortType.BOOLEAN);
        field(FieldDef.number("epsilon", 0.5).range(0, 15));
    }
}
