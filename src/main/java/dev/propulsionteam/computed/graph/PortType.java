package dev.propulsionteam.computed.graph;

public enum PortType {
    NUMBER(0xFF4FD1C5, true, "0"),
    BOOLEAN(0xFFE5606E, true, "false"),
    STRING(0xFFD27BE8, true, ""),
    EVENT(0xFFF2D14B, false, ""),
    WIDGET(0xFFF29A4B, false, "");

    private final int color;
    private final boolean editable;
    private final String defaultValue;

    PortType(int color, boolean editable, String defaultValue) {
        this.color = color;
        this.editable = editable;
        this.defaultValue = defaultValue;
    }

    public int color() {
        return color;
    }

    public boolean editable() {
        return editable;
    }

    public String defaultValue() {
        return defaultValue;
    }

    public String sanitize(String raw) {
        switch (this) {
            case NUMBER: {
                try {
                    double value = Double.parseDouble(raw.trim());
                    return Double.isFinite(value) ? format(value) : null;
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            case BOOLEAN:
                return "true".equals(raw) || "false".equals(raw) ? raw : null;
            case STRING:
                return raw.length() <= 256 ? raw : null;
            default:
                return raw.isEmpty() ? raw : null;
        }
    }

    public static String format(double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1e15) {
            return Long.toString((long) value);
        }
        String text = String.format(java.util.Locale.ROOT, "%.4f", value);
        return text.contains(".") ? text.replaceAll("0+$", "").replaceAll("\\.$", "") : text;
    }
}
