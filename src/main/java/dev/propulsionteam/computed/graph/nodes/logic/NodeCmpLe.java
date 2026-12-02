package dev.propulsionteam.computed.graph.nodes.logic;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeCmpLe extends NodeType {
    public static final int ID = 0x4B;

    public NodeCmpLe() {
        super(ID, "cmp_le", "logic");
        input("a", 0.0);
        input("b", 0.0);
        output("result", PortType.BOOLEAN);
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = (in[0] <= in[1]) ? 1 : 0;
    }
}
