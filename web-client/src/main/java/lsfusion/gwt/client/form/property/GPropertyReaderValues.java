package lsfusion.gwt.client.form.property;

import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.form.object.GGroupObjectValue;

import java.util.function.Consumer;

import static lsfusion.gwt.client.base.GwtSharedUtils.*;

// THE VALUES OF AN OWNER'S READERS - a property's caption, its colours, its classes ..., a group's row colours -, as the
// form last sent them, with the client's own on top: kept by the owner that draws from them - a table's view, a
// property's panel, an entry of a React view, its group's rows - and asked by the reader (GPropertyDraw.backgroundReader
// ...). A reader nothing is kept of has none - null, which is not what a reader sent with no values has
public class GPropertyReaderValues {
    private final NativeSIDMap<GPropertyReader, NativeHashMap<GGroupObjectValue, PValue>> values = new NativeSIDMap<>();

    // a delivery of a reader is the server's WHOLE set of its values, so it replaces what was kept
    public void put(GPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> readerValues) {
        values.put(reader, readerValues);
    }
    // ... but a partial one, the client's own of the keys it changed, adds to what is kept. Every key whose value differs
    // from what was kept, or that is gone, is told
    public void update(GPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> readerValues, boolean partial, Consumer<GGroupObjectValue> changed) {
        NativeHashMap<GGroupObjectValue, PValue> previous = values.get(reader);
        NativeHashMap<GGroupObjectValue, PValue> kept = partial && previous != null ? override(previous, readerValues) : readerValues;
        put(reader, kept);
        kept.foreachEntry((key, value) -> {
            if (previous == null || !nullEquals(previous.get(key), value))
                changed.accept(key);
        });
        if (previous != null)
            previous.foreachKey(key -> {
                if (!kept.containsKey(key))
                    changed.accept(key);
            });
    }
    // one value, the client's own: kept - whether it differs from what was
    public boolean put(GPropertyReader reader, GGroupObjectValue key, PValue value) {
        if (nullEquals(get(reader, key), value))
            return false;
        putToDoubleNativeMap(values, reader, key, value);
        return true;
    }
    public NativeHashMap<GGroupObjectValue, PValue> get(GPropertyReader reader) {
        return values.get(reader);
    }
    // ... a reader's value for a key, null for one it has none for
    public PValue get(GPropertyReader reader, GGroupObjectValue key) {
        return getFromDoubleMap(values, reader, key);
    }
    public void remove(GPropertyReader reader) {
        values.remove(reader);
    }
    // ... and all the readers of a property a table no longer shows
    public void removeExtraReaders(GPropertyDraw property) {
        values.foreachKey(reader -> {
            if (reader instanceof GExtraPropertyReader && ((GExtraPropertyReader) reader).propertyID == property.ID)
                values.remove(reader);
        });
    }
}
