package dev.propulsionteam.computed.graph.nodes.widgets;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeClockWidget extends WidgetNode {
    public static final int ID = 0x91;

    public NodeClockWidget() {
        super(ID, "clock_widget", "widgets");
        input("color", 4294967295.0);
        output("widget", PortType.WIDGET);
        layoutFields(60, 12);
        field(FieldDef.bool("show_seconds", true));
        field(FieldDef.choice("alignment", "center", "left", "center", "right"));
    }
}
