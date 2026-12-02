package dev.propulsionteam.computed.graph.nodes.io;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeLevelToBool extends NodeType {
    public static final int ID = 0x71;

    public NodeLevelToBool() {
        super(ID, "level_to_bool", "io");
        input("level", 0.0);
        output("value", PortType.BOOLEAN);
        field(FieldDef.number("threshold", 8).range(0, 15));
    }
}
