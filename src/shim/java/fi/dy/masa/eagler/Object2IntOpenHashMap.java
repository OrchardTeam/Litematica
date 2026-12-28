package fi.dy.masa.eagler;

import java.util.HashMap;

public class Object2IntOpenHashMap<K> extends HashMap<K, Integer> {
    public int getInt(Object key) {
        Integer value = get(key);
        return value == null ? 0 : value;
    }

    public int addTo(K key, int amount) {
        int before = getInt(key);
        put(key, before + amount);
        return before;
    }
}
