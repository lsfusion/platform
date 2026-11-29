package lsfusion.gwt.client.form.order.user;

import lsfusion.gwt.client.form.object.GGroupObjectValue;

import java.io.Serializable;

// a user order as a client sends it (SetPropertyOrders): a property's column and the direction
public class GPropertyOrderDTO implements Serializable {
    public int propertyID;
    public GGroupObjectValue columnKey;
    public boolean ascending;

    public GPropertyOrderDTO() {}

    public GPropertyOrderDTO(int propertyID, GGroupObjectValue columnKey, boolean ascending) {
        this.propertyID = propertyID;
        this.columnKey = columnKey;
        this.ascending = ascending;
    }
}
