package dev.propulsionteam.computed.graph;

import java.util.List;
import java.util.regex.Pattern;

public final class FieldDef {
    public enum Kind { NUMBER, TEXT, COLOR, CHOICE, BOOLEAN, DIRECTION, ITEM }

    private static final Pattern ITEM_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9/._-]+");
    private static final List<String> DIRECTIONS = List.of("front", "back", "left", "right", "up", "down");

    private final String name;
    private final Kind kind;
    private final String defaultValue;
    private final List<String> choices;
    private double min = Double.NEGATIVE_INFINITY;
    private double max = Double.POSITIVE_INFINITY;
    private String visibleField;
    private String visibleEquals;

    private FieldDef(String name, Kind kind, String defaultValue, List<String> choices) {
        this.name = name;
        this.kind = kind;
        this.defaultValue = defaultValue;
        this.choices = choices;
    }

    public static FieldDef number(String name, double def) {
        return new FieldDef(name, Kind.NUMBER, PortType.format(def), List.of());
    }

    public static FieldDef text(String name, String def) {
        return new FieldDef(name, Kind.TEXT, def, List.of());
    }

    public static FieldDef color(String name, long argb) {
        return new FieldDef(name, Kind.COLOR, Long.toString(argb), List.of());
    }

    public static FieldDef choice(String name, String def, String... choices) {
        return new FieldDef(name, Kind.CHOICE, def, List.of(choices));
    }

    public static FieldDef bool(String name, boolean def) {
        return new FieldDef(name, Kind.BOOLEAN, Boolean.toString(def), List.of("false", "true"));
    }

    public static FieldDef direction(String name, String def) {
        return new FieldDef(name, Kind.DIRECTION, def, DIRECTIONS);
    }

    public static FieldDef item(String name, String def) {
        return new FieldDef(name, Kind.ITEM, def, List.of());
    }

    public FieldDef range(double min, double max) {
        this.min = min;
        this.max = max;
        return this;
    }

    public FieldDef min(double min) {
        this.min = min;
        return this;
    }

    public FieldDef visibleWhen(String field, String equals) {
        this.visibleField = field;
        this.visibleEquals = equals;
        return this;
    }

    public String name() {
        return name;
    }

    public Kind kind() {
        return kind;
    }

    public String defaultValue() {
        return defaultValue;
    }

    public List<String> choices() {
        return choices;
    }

    public String visibleField() {
        return visibleField;
    }

    public String visibleEquals() {
        return visibleEquals;
    }

    public boolean cycles() {
        return kind == Kind.CHOICE || kind == Kind.BOOLEAN || kind == Kind.DIRECTION;
    }

    public String next(String current, int step) {
        int index = choices.indexOf(current);
        int size = choices.size();
        return choices.get(Math.floorMod(index + step, size));
    }

    public String sanitize(String raw) {
        if (raw == null || raw.length() > 256) {
            return null;
        }
        switch (kind) {
            case NUMBER: {
                try {
                    double value = Double.parseDouble(raw.trim());
                    if (!Double.isFinite(value)) {
                        return null;
                    }
                    return PortType.format(Math.max(min, Math.min(max, value)));
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            case COLOR: {
                try {
                    String text = raw.trim();
                    long value = text.startsWith("#") ? Long.parseLong(text.substring(1), 16) : Long.parseLong(text);
                    if (text.startsWith("#") && text.length() <= 7) {
                        value |= 0xFF000000L;
                    }
                    return value >= 0 && value <= 0xFFFFFFFFL ? Long.toString(value) : null;
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            case CHOICE:
            case BOOLEAN:
            case DIRECTION:
                return choices.contains(raw) ? raw : null;
            case ITEM:
                return ITEM_ID.matcher(raw).matches() ? raw : null;
            default:
                return raw;
        }
    }
}
