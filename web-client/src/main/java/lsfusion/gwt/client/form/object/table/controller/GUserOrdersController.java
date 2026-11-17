package lsfusion.gwt.client.form.object.table.controller;

import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.view.Column;

import java.util.LinkedHashMap;

// a presentation of a group's USER ORDERS (GFormController.userOrdersControllers): whoever draws its rows, and
// whoever draws ORDERS(g), each told of both the server's lists and optimistic changes over the form's one state.
// React has a part in each distinct scope (GReactFormData.OrdersPart); the platform's header and ORDERS editor show
// the same lists. A tree has one presentation for all its groups, the changes handed over group by group
public interface GUserOrdersController {
    // the group's user orders as the server reports them - the form's own ORDERS in the first changes, then every list
    // it sets -: shown, not sent; true - ascending
    void updateOrders(GGroupObject group, LinkedHashMap<Column, Boolean> orders);
    // ... and as the form changes them, before the server answers - which a header only asks for, so it shows them as
    // it shows the reported ones
    void changeOrders(GGroupObject group, LinkedHashMap<Column, Boolean> orders);
    // what shows them where nothing does - a group in PANEL view, which shows no rows to order: nothing, the form
    // keeping them all the same
    GUserOrdersController NONE = new GUserOrdersController() {
        public void updateOrders(GGroupObject group, LinkedHashMap<Column, Boolean> orders) {
        }
        public void changeOrders(GGroupObject group, LinkedHashMap<Column, Boolean> orders) {
        }
    };
}
