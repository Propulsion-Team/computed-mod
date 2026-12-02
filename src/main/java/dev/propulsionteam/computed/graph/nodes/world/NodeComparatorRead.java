package dev.propulsionteam.computed.graph.nodes.world;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeComparatorRead extends NodeType {
    public static final int ID = 0xA4;

    public NodeComparatorRead() {
        super(ID, "comparator_read", "world");
        output("level");
        field(FieldDef.direction("face", "front"));
    }
}
