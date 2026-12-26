package lsfusion.server.base.version.impl.changes;

import lsfusion.base.col.interfaces.mutable.MMap;
import lsfusion.server.base.version.Version;

import java.util.List;

public class NFMapRemove<K, V> implements NFOrderMapChange<K, V>, NFMapChange<K, V> {
    private final K key;

    public NFMapRemove(K key) {
        this.key = key;
    }

    @Override
    public void proceedOrderMap(List<K> keysList, List<V> valuesList, Version version) {
        int index = keysList.indexOf(key);
        if(index >= 0) {
            keysList.remove(index);
            valuesList.remove(index);
        }
    }

    @Override
    public void proceedMap(MMap<K, V> map, Version version) {
        map.add(key, null); // goes with the empty values once all the changes are made (NFMapImpl.getNF)
    }
}
