package dev.propulsionteam.computed.graph.nodes.math;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeLog extends NodeType {
    public static final int ID = 0x26;

    public NodeLog() {
        super(ID, "log", "math");
        input("value", 0.0);
        output("result");
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = in[0] > 0 ? Math.log(in[0]) : 0;
    }
}
