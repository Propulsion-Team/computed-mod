package dev.propulsionteam.computed.graph.nodes.math;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeRandom extends NodeType {
    public static final int ID = 0x23;

    public NodeRandom() {
        super(ID, "random", "math");
        output("result");
        field(FieldDef.number("minimum", 0));
        field(FieldDef.number("maximum", 1));
    }
}
