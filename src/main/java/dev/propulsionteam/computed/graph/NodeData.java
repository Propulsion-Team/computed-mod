package dev.propulsionteam.computed.graph;

public class NodeData {
    public final NodeType type;
    public float x;
    public float y;
    public final String[] inputs;
    public final String[] fields;

    public NodeData(NodeType type, float x, float y) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.inputs = new String[type.inputs().size()];
        for (int i = 0; i < inputs.length; i++) {
            inputs[i] = type.inputs().get(i).defaultValue();
        }
        this.fields = new String[type.fields().size()];
        for (int i = 0; i < fields.length; i++) {
            fields[i] = type.fields().get(i).defaultValue();
        }
    }

    public String field(String name) {
        for (int i = 0; i < fields.length; i++) {
            if (type.fields().get(i).name().equals(name)) {
                return fields[i];
            }
        }
        return null;
    }

    public boolean fieldVisible(int index) {
        FieldDef def = type.fields().get(index);
        return def.visibleField() == null || def.visibleEquals().equals(field(def.visibleField()));
    }
}
