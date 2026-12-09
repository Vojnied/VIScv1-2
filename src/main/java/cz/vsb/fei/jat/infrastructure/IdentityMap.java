package cz.vsb.fei.jat.infrastructure;

import java.util.HashMap;
import java.util.Map;

//Identity map of one unit of work, shared by all its repositories and mappers
public final class IdentityMap {

    private record Key(Class<?> type, int id) {
    }

    private final Map<Key, Object> items = new HashMap<>();

    //Returns the loaded instance of the entity, or null
    public <T> T get(Class<T> type, int id) {
        return type.cast(items.get(new Key(type, id)));
    }

    //Stores the entity if absent and returns the stored instance
    public <T> T register(Class<T> type, int id, T entity) {
        Object existing = items.putIfAbsent(new Key(type, id), entity);
        return existing == null ? entity : type.cast(existing);
    }

    //Forgets one entity after it was changed
    public void remove(Class<?> type, int id) {
        items.remove(new Key(type, id));
    }

    //Forgets all entities of one type
    public void removeAll(Class<?> type) {
        items.keySet().removeIf(key -> key.type() == type);
    }

    //Number of stored entities
    public int size() {
        return items.size();
    }
}
