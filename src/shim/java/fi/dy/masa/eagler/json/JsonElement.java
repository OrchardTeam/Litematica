package fi.dy.masa.eagler.json;

public abstract class JsonElement {
    public boolean isJsonObject() {
        return this instanceof JsonObject;
    }

    public boolean isJsonArray() {
        return this instanceof JsonArray;
    }

    public boolean isJsonPrimitive() {
        return this instanceof JsonPrimitive;
    }

    public boolean isJsonNull() {
        return this == JsonNull.INSTANCE;
    }

    public JsonObject getAsJsonObject() {
        return (JsonObject) this;
    }

    public JsonArray getAsJsonArray() {
        return (JsonArray) this;
    }

    public JsonPrimitive getAsJsonPrimitive() {
        return (JsonPrimitive) this;
    }

    public String getAsString() {
        throw new UnsupportedOperationException();
    }

    public boolean getAsBoolean() {
        return Boolean.parseBoolean(getAsString());
    }

    public double getAsDouble() {
        return Double.parseDouble(getAsString());
    }

    public float getAsFloat() {
        return (float) getAsDouble();
    }

    public long getAsLong() {
        String text = getAsString();
        return text.indexOf('.') < 0 && text.indexOf('e') < 0 && text.indexOf('E') < 0 ? Long.parseLong(text) : (long) getAsDouble();
    }

    public int getAsInt() {
        return (int) getAsLong();
    }

    abstract void write(StringBuilder out, String indent);

    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        write(out, "\n");
        return out.toString();
    }
}
