package dev.propulsionteam.computed.graph.nodes.widgets;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeSliderWidget extends WidgetNode {
    public static final int ID = 0x93;

    public NodeSliderWidget() {
        super(ID, "slider_widget", "widgets");
        input("minimum", 0.0);
        input("maximum", 1.0);
        input("color", 4294967295.0);
        output("widget", PortType.WIDGET);
        output("value");
        layoutFields(64, 16);
        field(FieldDef.number("step", 0.01).min(0));
    }
}
