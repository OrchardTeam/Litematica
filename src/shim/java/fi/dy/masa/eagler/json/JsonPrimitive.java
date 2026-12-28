package fi.dy.masa.eagler.json;

import org.json.JSONObject;

public class JsonPrimitive extends JsonElement {
    private final Object value;

    public JsonPrimitive(String value) {
        this.value = value;
    }

    public JsonPrimitive(Number value) {
        this.value = value;
    }

    public JsonPrimitive(Boolean value) {
        this.value = value;
    }

    public boolean isString() {
        return value instanceof String;
    }

    public boolean isNumber() {
        return value instanceof Number;
    }

    public boolean isBoolean() {
        return value instanceof Boolean;
    }

    @Override
    public String getAsString() {
        return String.valueOf(value);
    }

    @Override
    void write(StringBuilder out, String indent) {
        out.append(value instanceof String ? JSONObject.quote((String) value) : String.valueOf(value));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof JsonPrimitive && ((JsonPrimitive) o).getAsString().equals(getAsString());
    }

    @Override
    public int hashCode() {
        return getAsString().hashCode();
    }
}
