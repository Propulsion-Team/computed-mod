package dev.propulsionteam.computed.graph.nodes.widgets;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeMonitor extends WidgetNode {
    public static final int ID = 0x95;

    public NodeMonitor() {
        super(ID, "monitor", "widgets");
        input("widget_1", PortType.WIDGET);
        input("widget_2", PortType.WIDGET);
        input("widget_3", PortType.WIDGET);
        input("widget_4", PortType.WIDGET);
        input("widget_5", PortType.WIDGET);
        input("widget_6", PortType.WIDGET);
        input("widget_7", PortType.WIDGET);
        input("widget_8", PortType.WIDGET);
        field(FieldDef.direction("face", "front"));
        field(FieldDef.number("distance", 5).min(1));
        field(FieldDef.number("width", 0).min(0));
    }
}
