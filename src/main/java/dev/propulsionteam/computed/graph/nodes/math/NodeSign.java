package dev.propulsionteam.computed.graph.nodes.math;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeSign extends NodeType {
    public static final int ID = 0x29;

    public NodeSign() {
        super(ID, "sign", "math");
        input("value", 0.0);
        output("result");
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = in[0] > 0 ? 1 : (in[0] < 0 ? -1 : 0);
    }
}
