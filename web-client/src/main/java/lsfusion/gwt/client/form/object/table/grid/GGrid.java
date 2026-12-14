package lsfusion.gwt.client.form.object.table.grid;

import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeStringMap;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.form.design.GComponent;
import lsfusion.gwt.client.form.design.GContainer;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.table.tree.GTreeGroup;
import lsfusion.gwt.client.form.property.GPropertyDraw;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import static lsfusion.gwt.client.base.GwtSharedUtils.getFromDoubleMap;
import static lsfusion.gwt.client.base.GwtSharedUtils.putToDoubleNativeMap;

public class GGrid extends GGridProperty {
    public GGroupObject groupObject;
    public boolean quickSearch;

    public GContainer record;

    @Override
    public List<GComponent> getChildren() { // a grid's record has no container: it is inside its grid
        return record != null ? Collections.singletonList(record) : Collections.emptyList();
    }

    @Override
    public List<GGroupObject> getGroups() {
        return Collections.singletonList(groupObject);
    }

    // properties under one COLUMNS name with the same column groups take turns for each key, at the first
    // property's place in the grid, whoever draws its rows
    public static <P> List<List<P>> getColumnGroups(List<P> properties, Function<P, GPropertyDraw> getProperty) {
        List<List<P>> groups = new ArrayList<>();
        NativeStringMap<NativeHashMap<List<GGroupObject>, List<P>>> named = new NativeStringMap<>();
        for (P entry : properties) {
            GPropertyDraw property = getProperty.apply(entry);
            if (property.columnsName == null || property.columnGroupObjects == null) {
                groups.add(Collections.singletonList(entry));
                continue;
            }
            List<P> group = getFromDoubleMap(named, property.columnsName, property.columnGroupObjects);
            if (group == null) {
                group = new ArrayList<>();
                putToDoubleNativeMap(named, property.columnsName, property.columnGroupObjects, group);
                groups.add(group);
            }
            group.add(entry);
        }
        return groups;
    }

    @Override
    public <R> R match(Function<GGrid, R> grid, Function<GTreeGroup, R> tree) {
        return grid.apply(this);
    }

    @Override
    protected GSize getExtraWidth() {
        return GSize.ZERO;
    }
}
