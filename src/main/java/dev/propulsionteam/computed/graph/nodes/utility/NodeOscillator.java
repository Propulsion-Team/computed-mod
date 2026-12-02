package dev.propulsionteam.computed.graph.nodes.utility;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeOscillator extends NodeType {
    public static final int ID = 0x09;

    public NodeOscillator() {
        super(ID, "oscillator", "utility");
        output("value");
        field(FieldDef.number("period", 20).range(1, 200));
        field(FieldDef.number("amplitude", 1).range(1, 100));
    }
}
