package dev.propulsionteam.computed.graph.nodes.math;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeClamp extends NodeType {
    public static final int ID = 0x20;

    public NodeClamp() {
        super(ID, "clamp", "math");
        input("value", 0.0);
        input("minimum", 0.0);
        input("maximum", 1.0);
        output("result");
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = Math.max(in[1], Math.min(in[2], in[0]));
    }
}
