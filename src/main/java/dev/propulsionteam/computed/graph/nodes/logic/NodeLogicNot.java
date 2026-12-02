package dev.propulsionteam.computed.graph.nodes.logic;

import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeLogicNot extends NodeType {
    public static final int ID = 0x40;

    public NodeLogicNot() {
        super(ID, "logic_not", "logic");
        input("value", PortType.BOOLEAN, "false");
        output("result", PortType.BOOLEAN);
    }

    @Override
    public boolean computable() {
        return true;
    }

    @Override
    public void compute(double[] in, double[] out) {
        out[0] = in[0] != 0 ? 0 : 1;
    }
}
