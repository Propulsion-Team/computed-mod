package dev.propulsionteam.computed.graph.nodes.widgets;

import dev.propulsionteam.computed.graph.FieldDef;
import dev.propulsionteam.computed.graph.NodeType;

public abstract class WidgetNode extends NodeType {
    protected WidgetNode(int id, String name, String category) {
        super(id, name, category);
    }

    protected void layoutFields(int width, int height) {
        field(FieldDef.choice("layout_mode", "line", "line", "manual"));
        field(FieldDef.number("line", 1).min(1).visibleWhen("layout_mode", "line"));
        field(FieldDef.number("span", 1).min(1).visibleWhen("layout_mode", "line"));
        field(FieldDef.choice("fit", "auto", "auto", "fill").visibleWhen("layout_mode", "line"));
        field(FieldDef.number("x", 0).visibleWhen("layout_mode", "manual"));
        field(FieldDef.number("y", 0).visibleWhen("layout_mode", "manual"));
        field(FieldDef.number("width", width).min(1).visibleWhen("layout_mode", "manual"));
        field(FieldDef.number("height", height).min(1).visibleWhen("layout_mode", "manual"));
    }
}
