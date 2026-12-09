package cz.vsb.fei.jat.infrastructure;

import java.util.HashMap;
import java.util.Map;


//Identity map of one unit of work
//All repositories and mappers of a unit share it
public final class IdentityMap {

    private record Key(Class<?> type, int id) {
    }

    private final Map<Key, Object> items = new HashMap<>();

    //Returns the known instance of the entity, or null if it is not loaded
    public <T> T get(Class<T> type, int id) {
        return type.cast(items.get(new Key(type, id)));
    }

    //Registers the entity if absent; always returns the canonical instance
    public <T> T register(Class<T> type, int id, T entity) {
        Object existing = items.putIfAbsent(new Key(type, id), entity);
        return existing == null ? entity : type.cast(existing);
    }

    //Forgets one entity if an update made it stale
    public void remove(Class<?> type, int id) {
        items.remove(new Key(type, id));
    }

    //Forgets every entity of one type (aggregate invalidation)
    public void removeAll(Class<?> type) {
        items.keySet().removeIf(key -> key.type() == type);
    }

    //Number of cached entities; for tests
    public int size() {
        return items.size();
    }
}
