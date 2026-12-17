package lsfusion.gwt.client.form.order.user;

import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.view.Column;

import java.util.function.Function;

// what a header shows of the sortings and what a click on it asks for. The model keeps the orders of each group, and the
// header reads them as it draws a column - a property in one of its columns -, which its property's group is sorted by:
// a tree's header has its last group's columns, the other groups' properties drawn in their places. true - ascending
public abstract class GGridSortableHeaderManager {
    private final Function<GGroupObject, GUserOrdersController> userOrders;
    private final boolean ignoreFirstColumn;

    public GGridSortableHeaderManager(Function<GGroupObject, GUserOrdersController> userOrders, boolean ignoreFirstColumn) {
        this.userOrders = userOrders;
        this.ignoreFirstColumn = ignoreFirstColumn;
    }

    public void headerClicked(int columnIndex, boolean ctrlDown, boolean shiftDown) {
        if (columnIndex == -1 || ignoreFirstColumn && columnIndex == 0)
            return;
        Column column = getColumn(columnIndex);
        GUserOrdersController orders = getUserOrders(column);
        if (orders == null)
            return;
        GOrder change = GOrder.REPLACE;
        if (shiftDown)
            change = GOrder.REMOVE;
        else if (ctrlDown)
            change = orders.getDirection(column) == null ? GOrder.ADD : GOrder.DIR;
        orders.changeHeaderOrder(column, change);
    }

    public final Boolean getSortDirection(int index) {
        Column column = getColumn(index);
        GUserOrdersController orders = getUserOrders(column);
        return orders != null ? orders.getDirection(column) : null;
    }

    // A tree's expand column has no property. With ORDERS placed, the header has no sortings.
    private GUserOrdersController getUserOrders(Column column) {
        if (column == null)
            return null;
        GGroupObject group = column.property.groupObject;
        return group.getDrawComponent().orders.isInForm() ? null : userOrders.apply(group);
    }

    // the column the header shows at an index, null for none
    protected abstract Column getColumn(int column);
}
