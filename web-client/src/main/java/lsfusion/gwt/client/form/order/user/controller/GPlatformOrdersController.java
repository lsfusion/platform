package lsfusion.gwt.client.form.order.user.controller;

import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.Pair;
import lsfusion.gwt.client.form.design.view.GFormLayout;
import lsfusion.gwt.client.form.object.table.GOrders;
import lsfusion.gwt.client.form.object.table.controller.GTableController;
import lsfusion.gwt.client.form.order.user.GUserOrdersController;
import lsfusion.gwt.client.form.order.user.view.GOrdersView;
import lsfusion.gwt.client.form.view.Column;

import java.util.ArrayList;
import java.util.List;

// ORDERS(g) where the platform draws it, one editor for all the groups of a tree. A chip shows a sorting the
// table has a column for now. A change to it leaves even the sortings the editor cannot show in their places
public final class GPlatformOrdersController implements GTableController.OrdersEditor {
    private final GUserOrdersController userOrders;
    private final GTableController rows;
    private final GOrdersView view;
    // what the chips show now: the orders and their captions
    private List<Pair<Column, Boolean>> shownOrders;
    private List<String> shownCaptions;

    public GPlatformOrdersController(GFormLayout layout, GOrders orders, GTableController rows, GUserOrdersController userOrders) {
        this.userOrders = userOrders;
        this.rows = rows;
        view = new GOrdersView(this);
        layout.addBaseComponent(orders, view, null);
    }

    public void changed() {
        update();
    }
    // after the rows update too: the first delta builds their columns, and a later one may hide or rename one - the
    // chips are rebuilt only when what they show changes, so a click is not lost to a delta that changed nothing here
    public void update() {
        List<Pair<Column, String>> columns = rows.getOrderColumns();
        List<Pair<Column, Boolean>> orders = new ArrayList<>();
        List<String> captions = new ArrayList<>();
        userOrders.forEachOrder((column, ascending) -> {
            if (!column.property.noSort)
                for (Pair<Column, String> shown : columns)
                    if (shown.first.equals(column)) {
                        orders.add(new Pair<>(shown.first, ascending));
                        captions.add(shown.second);
                        break;
                    }
        });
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
        return !column.property.noSort && userOrders.getDirection(column) == null;
    }
    // The server may have hidden the column or sorted by it while the menu was open.
    public void addOrder(Column column) {
        for (Pair<Column, String> shown : rows.getOrderColumns())
            if (shown.first.equals(column) && canAddOrder(column)) {
                changeOrder(column, true);
                return;
            }
    }
    public void changeOrder(Column column, Boolean ascending) {
        userOrders.changeOrder(column, ascending);
    }
    public void setVisible(boolean visible) {
        GwtClientUtils.setGridVisible(view, visible);
    }
    public void destroy() {
        view.hideMenu();
    }
}
