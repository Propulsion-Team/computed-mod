package dev.propulsionteam.computed.graph.nodes.widgets;

import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeButtonWidget extends WidgetNode {
    public static final int ID = 0x92;

    public NodeButtonWidget() {
        super(ID, "button_widget", "widgets");
        input("label", PortType.STRING, "Button");
        input("color", 4294967295.0);
        output("widget", PortType.WIDGET);
        output("clicked", PortType.BOOLEAN);
        layoutFields(64, 16);
    }
}
