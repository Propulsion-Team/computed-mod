package dev.propulsionteam.computed.graph.nodes.io;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeCommand extends NodeType {
    public static final int ID = 0x75;

    public NodeCommand() {
        super(ID, "command", "io");
        input("trigger", PortType.BOOLEAN, "false");
        input("event", PortType.EVENT);
        field(FieldDef.text("command", ""));
    }
}
