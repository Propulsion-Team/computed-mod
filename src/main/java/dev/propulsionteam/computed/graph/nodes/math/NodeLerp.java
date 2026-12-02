package dev.propulsionteam.computed.graph.nodes.math;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeLerp extends NodeType {
    public static final int ID = 0x21;

    public NodeLerp() {
        super(ID, "lerp", "math");
        input("a", 0.0);
        input("b", 1.0);
        input("amount", 0.5);
        output("result");
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = in[0] + (in[1] - in[0]) * in[2];
    }
}
