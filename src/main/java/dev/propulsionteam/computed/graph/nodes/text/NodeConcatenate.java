package dev.propulsionteam.computed.graph.nodes.text;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeConcatenate extends NodeType {
    public static final int ID = 0x81;

    public NodeConcatenate() {
        super(ID, "concatenate", "text");
        input("a", PortType.STRING, "");
        input("b", PortType.STRING, "");
        output("text", PortType.STRING);
    }
}
