package lsfusion.gwt.client.form.object.table.view;

import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.GPropertyReader;
import lsfusion.gwt.client.form.property.PValue;

// WHAT A VIEW'S PROPERTIES ARE DRAWN WITH, as the form last sent it: the values of each property's readers - its
// caption, its colours, its classes ... -, kept by the view that draws from them and asked by the reader, which the
// property names (GPropertyDraw.backgroundReader ...). A reader the form sent nothing of has none - null, which is not
// what a reader sent with no values has
public class GPropertyReaderValues {
    private final NativeSIDMap<GPropertyDraw, NativeSIDMap<GPropertyReader, NativeHashMap<GGroupObjectValue, PValue>>> values = new NativeSIDMap<>();

    public void put(GPropertyDraw property, GPropertyReader reader, NativeHashMap<GGroupObjectValue, PValue> readerValues) {
        values.computeIfAbsent(property, p -> new NativeSIDMap<>()).put(reader, readerValues);
    }
    public NativeHashMap<GGroupObjectValue, PValue> get(GPropertyDraw property, GPropertyReader reader) {
        NativeSIDMap<GPropertyReader, NativeHashMap<GGroupObjectValue, PValue>> propertyValues = values.get(property);
        return propertyValues == null ? null : propertyValues.get(reader);
    }
    // ... a reader's value for a key, null for one it has none for
    public PValue get(GPropertyDraw property, GPropertyReader reader, GGroupObjectValue key) {
        NativeHashMap<GGroupObjectValue, PValue> readerValues = get(property, reader);
        return readerValues == null ? null : readerValues.get(key);
    }
    // ... and a property the view no longer shows, all it was drawn with gone with it
    public void remove(GPropertyDraw property) {
        values.remove(property);
    }
}
