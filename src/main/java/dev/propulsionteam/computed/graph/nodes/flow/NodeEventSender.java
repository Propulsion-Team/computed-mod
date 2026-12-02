package dev.propulsionteam.computed.graph.nodes.flow;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeEventSender extends NodeType {
    public static final int ID = 0x05;

    public NodeEventSender() {
        super(ID, "event_sender", "flow");
        input("trigger", PortType.BOOLEAN, "false");
        field(FieldDef.text("event_name", "event"));
    }
}
