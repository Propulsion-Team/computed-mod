package dev.propulsionteam.computed.graph.nodes.widgets;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeTextWidget extends WidgetNode {
    public static final int ID = 0x90;

    public NodeTextWidget() {
        super(ID, "text_widget", "widgets");
        input("text", PortType.STRING, "");
        input("color", 4294967295.0);
        output("widget", PortType.WIDGET);
        layoutFields(64, 12);
        field(FieldDef.choice("alignment", "center", "left", "center", "right"));
    }
}
