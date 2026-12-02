package dev.propulsionteam.computed.graph.nodes.widgets;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.PortType;
import dev.propulsionteam.computed.graph.RegisterNode;

@RegisterNode
public final class NodeProgressBarWidget extends WidgetNode {
    public static final int ID = 0x94;

    public NodeProgressBarWidget() {
        super(ID, "progress_bar_widget", "widgets");
        input("value", 0.0);
        input("maximum", 1.0);
        input("color", 4294967295.0);
        output("widget", PortType.WIDGET);
        layoutFields(64, 12);
        field(FieldDef.number("segments", 0).min(0));
    }
}
