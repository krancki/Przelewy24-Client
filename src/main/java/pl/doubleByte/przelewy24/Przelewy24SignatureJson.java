package pl.doubleByte.przelewy24;

final class Przelewy24SignatureJson {

    private final StringBuilder json = new StringBuilder("{");

    private Przelewy24SignatureJson() {
    }

    static Przelewy24SignatureJson create() {
        return new Przelewy24SignatureJson();
    }

    Przelewy24SignatureJson add(String name, String value) {
        appendName(name);
        if (value == null) {
            json.append("null");
        } else {
            appendString(value);
        }
        return this;
    }

    Przelewy24SignatureJson add(String name, long value) {
        appendName(name);
        json.append(value);
        return this;
    }

    Przelewy24SignatureJson add(String name, boolean value) {
        appendName(name);
        json.append(value);
        return this;
    }

    String build() {
        return json + "}";
    }

    private void appendName(String name) {
        if (json.length() > 1) {
            json.append(',');
        }
        appendString(name);
        json.append(':');
    }

    // Matches PHP json_encode(..., JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES) used by Przelewy24
    private void appendString(String value) {
        json.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\b' -> json.append("\\b");
                case '\f' -> json.append("\\f");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                case ' ', ' ' -> json.append(String.format("\\u%04x", (int) c));
                default -> {
                    if (c < 0x20) {
                        json.append(String.format("\\u%04x", (int) c));
                    } else {
                        json.append(c);
                    }
                }
            }
        }
        json.append('"');
    }
}
