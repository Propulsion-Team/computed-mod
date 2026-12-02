package dev.propulsionteam.computed.graph.nodes.math;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeSqrt extends NodeType {
    public static final int ID = 0x1D;

    public NodeSqrt() {
        super(ID, "sqrt", "math");
        input("value", 0.0);
        output("result");
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = Math.sqrt(Math.max(0, in[0]));
    }
}
