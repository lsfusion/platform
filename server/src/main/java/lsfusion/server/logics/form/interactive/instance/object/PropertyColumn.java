package lsfusion.server.logics.form.interactive.instance.object;

import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.mutability.ImmutableObject;
import lsfusion.base.mutability.TwinImmutableObject;
import lsfusion.interop.form.property.PropertyGroupType;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.logics.form.interactive.instance.property.PropertyDrawInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyObjectInstance;

public class PropertyColumn extends TwinImmutableObject {

    public final PropertyDrawInstance property;
    public final ImMap<ObjectInstance, DataObject> columnKeys;

    public PropertyColumn(PropertyDrawInstance property, ImMap<ObjectInstance, DataObject> columnKeys) {
        this.property = property;
        this.columnKeys = columnKeys;
    }

    public PropertyObjectInstance<?> getGroupProperty() {
        return property.getGroupProperty().getRemappedPropertyObject(columnKeys, false);
    }

    protected boolean calcTwins(TwinImmutableObject o) {
        return property.equals(((PropertyColumn)o).property) && columnKeys.equals(((PropertyColumn)o).columnKeys);
    }

    public int immutableHashCode() {
        return property.hashCode() * 31 + columnKeys.hashCode();
    }
}
