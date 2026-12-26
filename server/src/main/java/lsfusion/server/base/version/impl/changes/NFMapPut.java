package lsfusion.server.base.version.impl.changes;

import lsfusion.server.base.version.Version;

import java.util.List;

public class NFMapPut<K, V> implements NFOrderMapChange<K, V> {
    private final K key;
    private final V value;

    public NFMapPut(K key, V value) {
        this.key = key;
        this.value = value;
    }

    @Override
    public void proceedOrderMap(List<K> keysList, List<V> valuesList, Version version) {
        put(keysList, valuesList, key, value);
    }

    static <K, V> void put(List<K> keysList, List<V> valuesList, K key, V value) {
        int index = keysList.indexOf(key);
        if(index >= 0)
            valuesList.set(index, value);
        else {
            keysList.add(key);
            valuesList.add(value);
        }
    }
}
