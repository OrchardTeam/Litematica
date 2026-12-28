package fi.dy.masa.eagler;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class IntIdentityHashBiMap<K> {
    private final Map<K, Integer> ids = new IdentityHashMap<>();
    private final List<K> values = new ArrayList<>();

    public IntIdentityHashBiMap(int size) {
    }

    public int getId(K value) {
        Integer id = ids.get(value);
        return id == null ? -1 : id;
    }

    public K get(int id) {
        return id >= 0 && id < values.size() ? values.get(id) : null;
    }

    public int add(K value) {
        int id = values.size();
        ids.put(value, id);
        values.add(value);
        return id;
    }

    public int size() {
        return values.size();
    }

    public void clear() {
        ids.clear();
        values.clear();
    }
}
