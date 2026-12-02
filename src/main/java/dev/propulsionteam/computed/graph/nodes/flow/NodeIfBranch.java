package dev.propulsionteam.computed.graph.nodes.flow;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeIfBranch extends NodeType {
    public static final int ID = 0x03;

    public NodeIfBranch() {
        super(ID, "if_branch", "flow");
        input("condition", PortType.BOOLEAN, "false");
        output("true_branch", PortType.BOOLEAN);
        output("false_branch", PortType.BOOLEAN);
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = in[0];
        out[1] = in[0] != 0 ? 0 : 1;
    }
}
