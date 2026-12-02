package dev.propulsionteam.computed.graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.propulsionteam.computed.Computed;

public abstract class NodeType {
    public record Port(String name, PortType type, String defaultValue) {
    }

    public record OutPort(String name, PortType type) {
    }

    private final int id;
    private final String name;
    private final String category;
    private final List<FieldDef> fields = new ArrayList<>();
    private final List<Port> inputs = new ArrayList<>();
    private final List<OutPort> outputs = new ArrayList<>();

    protected NodeType(int id, String name, String category) {
        this.id = id;
        this.name = name;
        this.category = category;
    }

    protected void field(FieldDef field) {
        fields.add(field);
    }

    protected void input(String port, PortType type, String defaultValue) {
        inputs.add(new Port(port, type, defaultValue));
    }

    protected void input(String port, PortType type) {
        input(port, type, type.defaultValue());
    }

    protected void input(String port, double defaultValue) {
        input(port, PortType.NUMBER, PortType.format(defaultValue));
    }

    protected void output(String port, PortType type) {
        outputs.add(new OutPort(port, type));
    }

    protected void output(String port) {
        output(port, PortType.NUMBER);
    }

    public void compute(double[] in, double[] out) {
    }

    public boolean computable() {
        return false;
    }

    public int id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String category() {
        return category;
    }

    public List<FieldDef> fields() {
        return Collections.unmodifiableList(fields);
    }

    public List<Port> inputs() {
        return Collections.unmodifiableList(inputs);
    }

    public List<OutPort> outputs() {
        return Collections.unmodifiableList(outputs);
    }

    public int firstInput(PortType type) {
        for (int i = 0; i < inputs.size(); i++) {
            if (inputs.get(i).type() == type) {
                return i;
            }
        }
        return -1;
    }

    public int firstOutput(PortType type) {
        for (int i = 0; i < outputs.size(); i++) {
            if (outputs.get(i).type() == type) {
                return i;
            }
        }
        return -1;
    }

    public String translationKey() {
        return "node." + Computed.MODID + "." + name;
    }

    public String labelKey(String label) {
        return translationKey() + "." + label;
    }

    @Override
    public String toString() {
        return name + "(0x" + Integer.toHexString(id) + ")";
    }
}
