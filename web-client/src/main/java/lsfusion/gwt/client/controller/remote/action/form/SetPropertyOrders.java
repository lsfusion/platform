package lsfusion.gwt.client.controller.remote.action.form;

import lsfusion.gwt.client.form.order.user.GPropertyOrderDTO;

import java.util.List;
import java.util.Map;

public class SetPropertyOrders extends FormRequestCountingAction<ServerResponseResult> {
    public Map<Integer, List<GPropertyOrderDTO>> orders;

    public SetPropertyOrders() {}

    public SetPropertyOrders(Map<Integer, List<GPropertyOrderDTO>> orders) {
        this.orders = orders;
    }
}
