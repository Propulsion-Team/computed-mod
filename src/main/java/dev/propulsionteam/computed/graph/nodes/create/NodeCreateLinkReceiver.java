package dev.propulsionteam.computed.graph.nodes.create;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeCreateLinkReceiver extends NodeType {
    public static final int ID = 0xB1;

    public NodeCreateLinkReceiver() {
        super(ID, "create_link_receiver", "create");
        output("strength");
        field(FieldDef.item("first", "minecraft:air"));
        field(FieldDef.item("second", "minecraft:air"));
    }
}
