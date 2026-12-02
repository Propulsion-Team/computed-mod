package dev.propulsionteam.computed.graph.nodes.io;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeQuantizeRedstone extends NodeType {
    public static final int ID = 0x74;

    public NodeQuantizeRedstone() {
        super(ID, "quantize_redstone", "io");
        input("value", 0.0);
        output("result");
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = Math.max(0, Math.min(15, Math.floor(in[0] + 0.5)));
    }
}
