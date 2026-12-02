package dev.propulsionteam.computed.graph.nodes.text;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeTextSource extends NodeType {
    public static final int ID = 0x80;

    public NodeTextSource() {
        super(ID, "text_source", "text");
        output("text", PortType.STRING);
        field(FieldDef.text("text", ""));
    }
}
