package dev.propulsionteam.computed.graph.nodes.create;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeCreateKinetic extends NodeType {
    public static final int ID = 0xB0;

    public NodeCreateKinetic() {
        super(ID, "create_kinetic", "create");
        output("speed");
        output("stress");
        output("capacity");
        field(FieldDef.direction("face", "front"));
    }
}
