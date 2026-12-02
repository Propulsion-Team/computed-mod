package dev.propulsionteam.computed.graph.nodes.create;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeCreateLinkSender extends NodeType {
    public static final int ID = 0xB2;

    public NodeCreateLinkSender() {
        super(ID, "create_link_sender", "create");
        input("trigger", PortType.BOOLEAN, "false");
        input("event", PortType.EVENT);
        input("strength", 0.0);
        field(FieldDef.item("first", "minecraft:air"));
        field(FieldDef.item("second", "minecraft:air"));
    }
}
