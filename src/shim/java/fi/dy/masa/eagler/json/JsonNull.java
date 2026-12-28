package fi.dy.masa.eagler.json;

public class JsonNull extends JsonElement {
    public static final JsonNull INSTANCE = new JsonNull();

    private JsonNull() {
    }

    @Override
    void write(StringBuilder out, String indent) {
        out.append("null");
    }
}
