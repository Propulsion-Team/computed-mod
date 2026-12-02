package dev.propulsionteam.computed.graph.nodes.io;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeBoolToLevel extends NodeType {
    public static final int ID = 0x70;

    public NodeBoolToLevel() {
        super(ID, "bool_to_level", "io");
        input("value", PortType.BOOLEAN, "false");
        output("level");
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = in[0] != 0 ? 15 : 0;
    }
}
