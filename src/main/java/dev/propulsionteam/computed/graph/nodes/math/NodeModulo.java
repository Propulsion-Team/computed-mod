package dev.propulsionteam.computed.graph.nodes.math;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeModulo extends NodeType {
    public static final int ID = 0x14;

    public NodeModulo() {
        super(ID, "modulo", "math");
        input("a", 0.0);
        input("b", 0.0);
        output("result");
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = in[1] == 0 ? 0 : in[0] - in[1] * Math.floor(in[0] / in[1]);
    }
}
