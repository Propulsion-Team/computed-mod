package dev.propulsionteam.computed.graph.nodes.flow;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeEventReceiver extends NodeType {
    public static final int ID = 0x06;

    public NodeEventReceiver() {
        super(ID, "event_receiver", "flow");
        output("triggered", PortType.EVENT);
        field(FieldDef.text("event_name", "event"));
    }
}
