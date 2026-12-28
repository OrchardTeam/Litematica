package fi.dy.masa.eagler.json;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class JsonArray extends JsonElement implements Iterable<JsonElement> {
    private final List<JsonElement> elements = new ArrayList<>();

    public void add(JsonElement element) {
        elements.add(element == null ? JsonNull.INSTANCE : element);
    }

    public void add(String value) {
        add(new JsonPrimitive(value));
    }

    public void add(Number value) {
        add(new JsonPrimitive(value));
    }

    public JsonElement get(int index) {
        return elements.get(index);
    }

    public int size() {
        return elements.size();
    }

    @Override
    public Iterator<JsonElement> iterator() {
        return elements.iterator();
    }

    @Override
    void write(StringBuilder out, String indent) {
        if (elements.isEmpty()) {
            out.append("[]");
            return;
        }
        String next = indent + "  ";
        String between = "[";
        for (JsonElement element : elements) {
            out.append(between).append(next);
            element.write(out, next);
            between = ",";
        }
        out.append(indent).append(']');
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof JsonArray && ((JsonArray) o).elements.equals(elements);
    }

    @Override
    public int hashCode() {
        return elements.hashCode();
    }
}
