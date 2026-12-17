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
        if (columnIndex != -1 && !(ignoreFirstColumn && columnIndex==0)) {
            Column column = getColumn(columnIndex);
            if (shiftDown) {
                changeOrder(column, GOrder.REMOVE);
            } else if (ctrlDown) {
                if (getSortDirection(column) == null) {
                    changeOrder(column, GOrder.ADD);
                } else {
                    changeOrder(column, GOrder.DIR);
                }
            } else {
                changeOrder(column, GOrder.REPLACE);
            }
        }
    }

    public final Boolean getSortDirection(int column) {
        return getSortDirection(getColumn(column));
    }

    private Boolean getSortDirection(Column column) {
        return column != null ? userOrders.apply(column.property.groupObject).getDirection(column) : null;
    }

    public final void changeOrder(Column column, GOrder change) {
        if (column != null) // a tree's expand column has no property
            userOrders.apply(column.property.groupObject).changeHeaderOrder(column, change);
    }

    // the column the header shows at an index, null for none
    protected abstract Column getColumn(int column);
}
