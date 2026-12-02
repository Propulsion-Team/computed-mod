package dev.propulsionteam.computed.graph.nodes.math;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeFloor extends NodeType {
    public static final int ID = 0x1A;

    public NodeFloor() {
        super(ID, "floor", "math");
        input("value", 0.0);
        output("result");
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = Math.floor(in[0]);
    }
}
