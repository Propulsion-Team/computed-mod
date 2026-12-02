package dev.propulsionteam.computed.graph.nodes.math;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeMapRange extends NodeType {
    public static final int ID = 0x22;

    public NodeMapRange() {
        super(ID, "map_range", "math");
        input("value", 0.0);
        input("input_minimum", 0.0);
        input("input_maximum", 1.0);
        input("output_minimum", 0.0);
        input("output_maximum", 1.0);
        output("result");
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        double result = in[3];
        if (in[2] != in[1]) {
            result += (in[0] - in[1]) / (in[2] - in[1]) * (in[4] - in[3]);
        }
        out[0] = result;
    }
}
