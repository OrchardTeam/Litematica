package fi.dy.masa.eagler.json;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.json.JSONObject;

public class JsonObject extends JsonElement {
    private final Map<String, JsonElement> members = new LinkedHashMap<>();

    public void add(String name, JsonElement element) {
        members.put(name, element == null ? JsonNull.INSTANCE : element);
    }

    public void addProperty(String name, String value) {
        add(name, value == null ? null : new JsonPrimitive(value));
    }

    public void addProperty(String name, Number value) {
        add(name, new JsonPrimitive(value));
    }

    public void addProperty(String name, Boolean value) {
        add(name, new JsonPrimitive(value));
    }

    public JsonElement remove(String name) {
        return members.remove(name);
    }

    public boolean has(String name) {
        return members.containsKey(name);
    }

    public JsonElement get(String name) {
        return members.get(name);
    }

    public Set<Map.Entry<String, JsonElement>> entrySet() {
        return members.entrySet();
    }

    @Override
    void write(StringBuilder out, String indent) {
        if (members.isEmpty()) {
            out.append("{}");
            return;
        }
        String next = indent + "  ";
        String between = "{";
        for (Map.Entry<String, JsonElement> entry : members.entrySet()) {
            out.append(between).append(next).append(JSONObject.quote(entry.getKey())).append(": ");
            entry.getValue().write(out, next);
            between = ",";
        }
        out.append(indent).append('}');
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof JsonObject && ((JsonObject) o).members.equals(members);
    }

    @Override
    public int hashCode() {
        return members.hashCode();
    }
}
