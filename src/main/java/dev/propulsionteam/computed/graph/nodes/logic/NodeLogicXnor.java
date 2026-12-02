package dev.propulsionteam.computed.graph.nodes.logic;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeLogicXnor extends NodeType {
    public static final int ID = 0x46;

    public NodeLogicXnor() {
        super(ID, "logic_xnor", "logic");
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
        out[0] = ((in[0] != 0) == (in[1] != 0)) ? 1 : 0;
    }
}
