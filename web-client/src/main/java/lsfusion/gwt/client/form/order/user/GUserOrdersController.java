package lsfusion.gwt.client.form.order.user;

import lsfusion.gwt.client.base.GwtSharedUtils;
import lsfusion.gwt.client.base.jsni.NativeSIDMap;
import lsfusion.gwt.client.form.design.GComponent;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.table.grid.GGridProperty;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.view.Column;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

// THE FORM'S CONTROLLER OF A TABLE'S USER ORDERS - a grid's group, or a tree's groups, one list for all -: one model,
// whoever draws them and whoever states them. It holds each group's sortings in their priority order, true - ascending.
// Each change is sent at once, so the working list is the one sent last or reported by the server. Where the design
// places ORDERS, it alone edits the list. The rows still show their order - two views of the same list (View).
// A click in the platform's header or editor states the column's group's list alone, a view's member or the form's
// controller the whole table's, in one request (Transport)
public final class GUserOrdersController {
    // what sends the groups' lists in one request - the form (GFormController)
    public interface Transport {
        void changeOrders(List<GGroupObject> groups, Function<GGroupObject, LinkedHashMap<Column, Boolean>> orders);
    }
    public interface View {
        void changed();
    }

    private final List<GGroupObject> groups;
    private final Transport transport;
    private final NativeSIDMap<GGroupObject, LinkedHashMap<Column, Boolean>> orders = new NativeSIDMap<>();
    private final ArrayList<View> views = new ArrayList<>();

    public GUserOrdersController(List<GGroupObject> groups, Transport transport) {
        this.groups = groups;
        this.transport = transport;
    }
    // a group in PANEL view has no rows to order
    public static final GUserOrdersController NONE = new GUserOrdersController(Collections.emptyList(), null);

    public void addView(View view) {
        if (!groups.isEmpty())
            views.add(view);
    }

    // the one component that edits the list, whoever draws it
    public static GComponent getEditor(GGridProperty table) {
        return table.orders.isInForm() ? table.orders : table;
    }

    // ===== READ
    // the table's list as the views show it, groups top down, each in its own priority order
    public void forEachOrder(BiConsumer<Column, Boolean> order) {
        for (GGroupObject group : groups)
            getOrders(group).forEach(order);
    }
    // ... one column's direction - a column the user may not sort by (noSort) can have a sorting too
    public Boolean getDirection(Column column) {
        return getOrders(column.property.groupObject).get(column);
    }
    // ... and a group's list, read, never changed in place
    public LinkedHashMap<Column, Boolean> getOrders(GGroupObject group) {
        LinkedHashMap<Column, Boolean> current = orders.get(group);
        return current != null ? current : new LinkedHashMap<>();
    }

    // ===== WRITE
    // a group's list the server reports, its own ORDERS in the first changes, then every list it sets
    public void updateOrders(GGroupObject group, LinkedHashMap<Column, Boolean> reported) {
        if (!groups.isEmpty() && setOrders(group, reported))
            changed();
    }

    // a click on the header: replace the group's list and turn the column, add, turn or remove it in place
    public void changeHeaderOrder(Column column, GOrder change) {
        if (groups.isEmpty() || column.property.noSort)
            return;
        GGroupObject group = column.property.groupObject;
        GGridProperty table = group.getDrawComponent();
        if (getEditor(table) != table)
            return;

        LinkedHashMap<Column, Boolean> next = new LinkedHashMap<>(getOrders(group));
        switch (change) {
            case REPLACE:
                boolean direction = next.getOrDefault(column, false);
                next.clear();
                next.put(column, !direction);
                break;
            case ADD:
                next.put(column, true);
                break;
            case DIR:
                next.put(column, !next.get(column));
                break;
            case REMOVE:
                next.remove(column);
                break;
        }
        applyOrders(Collections.singletonList(group), setOrders(group, next));
    }

    // ... one order in the platform's editor, or one a view states over the table's whole list. A column already
    // sorted keeps its place, a new one goes last, no direction takes it off. Unshown sortings keep their places
    public void changeOrder(Column column, Boolean ascending) {
        changeOrder(Collections.singletonList(column.property.groupObject), column, ascending);
    }
    public void mergeOrder(Column column, Boolean ascending) {
        changeOrder(groups, column, ascending);
    }
    private void changeOrder(List<GGroupObject> sent, Column column, Boolean ascending) {
        if (groups.isEmpty())
            return;
        GGroupObject group = column.property.groupObject;
        LinkedHashMap<Column, Boolean> next = new LinkedHashMap<>(getOrders(group));
        if (ascending == null)
            next.remove(column);
        else
            next.put(column, ascending);
        applyOrders(sent, setOrders(group, next));
    }

    // ... the whole table's list, or just the sortings the writer can name. Each group fills its own places,
    // so even a group the array leaves out keeps the sortings the writer cannot name.
    public void changeOrders(LinkedHashMap<Column, Boolean> stated) {
        changeOrders(stated, property -> true);
    }
    public void changeOrders(LinkedHashMap<Column, Boolean> stated, Predicate<GPropertyDraw> nameable) {
        boolean changed = false;
        for (GGroupObject group : groups) {
            List<Map.Entry<Column, Boolean>> replacements = new ArrayList<>();
            for (Map.Entry<Column, Boolean> order : stated.entrySet())
                if (order.getKey().property.groupObject == group)
                    replacements.add(order);
            LinkedHashMap<Column, Boolean> next = new LinkedHashMap<>();
            for (Map.Entry<Column, Boolean> order : GwtSharedUtils.replaceElements(getOrders(group).entrySet(),
                    entry -> nameable.test(entry.getKey().property), replacements))
                next.put(order.getKey(), order.getValue());
            changed |= setOrders(group, next);
        }
        applyOrders(groups, changed);
    }

    // ===== HOW
    // the same sortings in another priority are other ones
    private boolean setOrders(GGroupObject group, LinkedHashMap<Column, Boolean> next) {
        LinkedHashMap<Column, Boolean> current = orders.get(group);
        if (current != null && new ArrayList<>(current.entrySet()).equals(new ArrayList<>(next.entrySet())))
            return false;
        orders.put(group, next);
        return true;
    }
    // show a change at once, send even the same list again: an action of the batch may have sorted the group,
    // or a request of an earlier batch been lost
    private void applyOrders(List<GGroupObject> groups, boolean changed) {
        if (changed)
            changed();
        if (!groups.isEmpty())
            transport.changeOrders(groups, this::getOrders);
    }
    private void changed() {
        for (View view : views)
            view.changed();
    }
}
