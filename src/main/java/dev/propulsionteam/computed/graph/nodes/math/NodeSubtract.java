package dev.propulsionteam.computed.graph.nodes.math;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeSubtract extends NodeType {
    public static final int ID = 0x11;

    public NodeSubtract() {
        super(ID, "subtract", "math");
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
        out[0] = in[0] - in[1];
    }
}
