package dev.propulsionteam.computed.graph.nodes.logic;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeSchmitt extends NodeType {
    public static final int ID = 0x4F;

    public NodeSchmitt() {
        super(ID, "schmitt", "logic");
        input("value", 0.0);
        output("result", PortType.BOOLEAN);
        field(FieldDef.number("low", 5).range(0, 15));
        field(FieldDef.number("high", 10).range(0, 15));
    }
}
