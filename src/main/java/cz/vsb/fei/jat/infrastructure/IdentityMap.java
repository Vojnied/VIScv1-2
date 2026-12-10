package cz.vsb.fei.jat.infrastructure;

import java.util.HashMap;
import java.util.Map;

public final class IdentityMap {

    private record Key(Class<?> type, int id) {
    }

    private final Map<Key, Object> items = new HashMap<>();

    public <T> T get(Class<T> type, int id) {
        return type.cast(items.get(new Key(type, id)));
    }

    public <T> T register(Class<T> type, int id, T entity) {
        Object existing = items.putIfAbsent(new Key(type, id), entity);
        return existing == null ? entity : type.cast(existing);
    }

    public void remove(Class<?> type, int id) {
        items.remove(new Key(type, id));
    }

    public void removeAll(Class<?> type) {
        items.keySet().removeIf(key -> key.type() == type);
    }

    public int size() {
        return items.size();
    }
}
