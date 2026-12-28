package fi.dy.masa.eagler.json;

import java.io.IOException;
import java.io.Reader;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

public class JsonParser {
    public JsonElement parse(Reader reader) throws IOException {
        StringBuilder text = new StringBuilder();
        char[] buffer = new char[4096];
        int read;
        while ((read = reader.read(buffer)) > 0) {
            text.append(buffer, 0, read);
        }
        return parse(text.toString());
    }

    public JsonElement parse(String text) {
        return convert(new JSONTokener(text).nextValue());
    }

    private static JsonElement convert(Object value) {
        if (value instanceof JSONObject) {
            JsonObject object = new JsonObject();
            for (String key : ((JSONObject) value).keySet()) {
                object.add(key, convert(((JSONObject) value).get(key)));
            }
            return object;
        }
        if (value instanceof JSONArray) {
            JsonArray array = new JsonArray();
            for (Object each : (JSONArray) value) {
                array.add(convert(each));
            }
            return array;
        }
        if (value instanceof Number) {
            return new JsonPrimitive((Number) value);
        }
        if (value instanceof Boolean) {
            return new JsonPrimitive((Boolean) value);
        }
        return value instanceof String ? new JsonPrimitive((String) value) : JsonNull.INSTANCE;
    }
}
