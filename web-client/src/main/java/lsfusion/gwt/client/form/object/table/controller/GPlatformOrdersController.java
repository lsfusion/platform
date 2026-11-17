package lsfusion.gwt.client.form.object.table.controller;

import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.table.grid.GGridProperty;
import lsfusion.gwt.client.form.order.user.view.GOrdersView;
import lsfusion.gwt.client.form.view.Column;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// ORDERS(g) where the platform draws it, one editor for all the groups of a tree. The form keeps the state; the
// editor reads it anew for every command, changes one column in place and sends the group's whole list. Orders it
// cannot show - columns no longer shown, or forbidden by noSort - stay in that list in their priority order.
public final class GPlatformOrdersController implements GUserOrdersController {
    private final GFormController form;
    private final GGridProperty table;
    private final GTableController rows;
    private final GOrdersView view;
    // what the chips show now: the orders and their captions
    private List<Pair<Column, Boolean>> shownOrders;
    private List<String> shownCaptions;

    public GPlatformOrdersController(GFormController form, GGridProperty table, GTableController rows) {
        this.form = form;
        this.table = table;
        this.rows = rows;
        view = new GOrdersView(this);
        form.getFormLayout().addBaseComponent(table.orders, view, null);
    }

    public void updateOrders(GGroupObject group, LinkedHashMap<Column, Boolean> orders) {
        update();
    }
    public void changeOrders(GGroupObject group, LinkedHashMap<Column, Boolean> orders) {
        update();
    }
    // after the rows update too: the first delta builds their columns, and a later one may hide or rename one - the
    // chips are rebuilt only when what they show changes, so a click is not lost to a delta that changed nothing here
    public void update() {
        List<Pair<Column, String>> columns = rows.getOrderColumns();
        List<Pair<Column, Boolean>> orders = new ArrayList<>();
        List<String> captions = new ArrayList<>();
        for (GGroupObject group : table.getGroups())
            for (Map.Entry<Column, Boolean> order : form.getOrders(group).entrySet())
                if (!order.getKey().property.noSort)
                    for (Pair<Column, String> column : columns)
                        if (column.first.equals(order.getKey())) {
                            orders.add(new Pair<>(column.first, order.getValue()));
                            captions.add(column.second);
                            break;
                        }
        if (orders.equals(shownOrders) && captions.equals(shownCaptions))
            return;
        shownOrders = orders;
        shownCaptions = captions;
        view.clearOrders();
        for (int i = 0; i < orders.size(); i++)
            view.addOrder(orders.get(i).first, captions.get(i), orders.get(i).second);
    }
    public void showMenu() {
        view.clearMenu();
        for (Pair<Column, String> column : rows.getOrderColumns())
            if (canAddOrder(column.first))
                view.addMenuOrder(column.first, column.second);
        view.showMenu();
    }
    private boolean canAddOrder(Column column) {
        return !column.property.noSort && !form.getOrders(column.property.groupObject).containsKey(column);
    }
    // The server may have hidden the column or sorted by it while the menu was open.
    public void addOrder(Column column) {
        for (Pair<Column, String> shown : rows.getOrderColumns())
            if (shown.first.equals(column) && canAddOrder(column)) {
                changeOrder(column, true);
                return;
            }
    }
    // null removes the one order; a direction changes it in place or appends a new one, ascending
    public void changeOrder(Column column, Boolean ascending) {
        GGroupObject group = column.property.groupObject;
        LinkedHashMap<Column, Boolean> orders = new LinkedHashMap<>(form.getOrders(group));
        if (ascending == null)
            orders.remove(column);
        else
            orders.put(column, ascending);
        form.changeOrders(group, orders);
    }
    public void destroy() {
        view.hideMenu();
    }
}
