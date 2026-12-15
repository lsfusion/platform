package lsfusion.server.logics.form.struct.property.oraction;

import lsfusion.base.Pair;
import lsfusion.base.col.interfaces.immutable.ImRevMap;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.mutability.TwinImmutableObject;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.form.ObjectMapping;
import lsfusion.server.logics.form.interactive.MappingInterface;
import lsfusion.server.logics.form.interactive.action.input.InputPropertyValueList;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.FormInstanceContext;
import lsfusion.server.logics.form.struct.action.ActionObjectEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.implement.PropertyMapImplement;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.physics.admin.Settings;

import java.util.function.Function;

public abstract class ActionOrPropertyObjectEntity<P extends PropertyInterface, T extends ActionOrProperty<P>, This extends ActionOrPropertyObjectEntity<P, T, This>> extends TwinImmutableObject implements MappingInterface<This> {

    public T property;
    public ImRevMap<P, ObjectEntity> mapping;

    protected ActionOrPropertyObjectEntity() {
        //нужен для десериализации
    }

    public String toString() {
        return property.toString();
    }

    public boolean calcTwins(TwinImmutableObject o) {
        return property.equals(((ActionOrPropertyObjectEntity) o).property) && mapping.equals(((ActionOrPropertyObjectEntity) o).mapping);
    }

    public int immutableHashCode() {
        return property.hashCode() * 31 + mapping.hashCode();
    }

    public ActionOrPropertyObjectEntity(T property, ImRevMap<P, ObjectEntity> mapping) {
        this.property = property;
        this.mapping = mapping;
        assert !mapping.containsNull();
        assert property.interfaces.equals(mapping.keys());
    }

    public ImSet<ObjectEntity> getObjectInstances() {
        return mapping.valuesSet();
    }

    public static <I extends PropertyInterface, T extends ActionOrProperty<I>> ActionOrPropertyObjectEntity<I, ?, ?> create(T property, ImRevMap<I, ObjectEntity> map) {
        if(property instanceof Property)
            return new PropertyObjectEntity<>((Property<I>) property, map);
        else
            return new ActionObjectEntity<>((Action<I>) property, map);
    }

    // which options of a selection are read: all of them; only the ones picked, the element looking the rest up by the text
    // typed; up to as many as a drop-down list holds all of them, and over that only the picked ones - or none
    public enum SelectOptions {
        ALL, SELECTED, ALL_OR_SELECTED, ALL_OR_NONE
    }

    public static <P extends PropertyInterface> PropertyObjectEntity.Select getSelectProperty(FormInstanceContext context, SelectOptions options, Property.MapSelect<P> mapSelect) {
        if(mapSelect != null) {
            Property.Select<P> select = mapSelect.select;

            Pair<Long, Long> stats = select.stat;
            boolean actualStats = false;
            if(select.values != null && context.dbManager != null) {
                stats = getActualSelectStats(context, select);
                actualStats = true;
            }
            boolean many = stats.second > Settings.get().getMaxInterfaceStatForValueDropdown();
            if(many && options == SelectOptions.ALL_OR_NONE)
                return null;
            boolean filterSelected = options == SelectOptions.SELECTED || (many && options == SelectOptions.ALL_OR_SELECTED);
            PropertyMapImplement<?, P> selectProperty = select.property.get(filterSelected);
            if(selectProperty == null)
                return null;
            boolean multi = select.multi;
            return new PropertyObjectEntity.Select(selectProperty.mapEntityObjects(mapSelect.mapping), stats.first, stats.second, actualStats, multi ? PropertyObjectEntity.Select.Type.MULTI : (select.notNull ? PropertyObjectEntity.Select.Type.NOTNULL : PropertyObjectEntity.Select.Type.NULL), select.html, select.separator);
        }
        return null;
    }

    private static <P extends PropertyInterface> Pair<Long, Long> getActualSelectStats(FormInstanceContext context, Property.Select<P> select) {
        Pair<Long, Long> actualStats = new Pair<>(0L, 0L);
        for(InputPropertyValueList value : select.values) {
            Pair<Long, Long> readValues = context.getValues(value);
            if(actualStats.second < readValues.second)
                actualStats = readValues;
        }
        return actualStats;
    }

    // copy-constructor
    public ActionOrPropertyObjectEntity(ActionOrPropertyObjectEntity<P, T, This> src, ObjectMapping mapping) {
        this.property = src.property;

        this.mapping = mapping.gets(src.mapping);
    }
}
