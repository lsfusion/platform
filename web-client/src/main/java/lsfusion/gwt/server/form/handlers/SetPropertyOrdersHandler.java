package lsfusion.gwt.server.form.handlers;

import lsfusion.gwt.client.controller.remote.action.form.SetPropertyOrders;
import lsfusion.gwt.client.form.order.user.GPropertyOrderDTO;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.gwt.server.convert.GwtToClientConverter;
import lsfusion.gwt.server.form.BatchRequestHandler;
import lsfusion.interop.form.remote.BatchRequest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SetPropertyOrdersHandler extends BatchRequestHandler<SetPropertyOrders> {
    private static GwtToClientConverter gwtConverter = GwtToClientConverter.getInstance();

    public SetPropertyOrdersHandler(MainDispatchServlet servlet) {
        super(servlet);
    }

    @Override
    public BatchRequest getBatchRequest(SetPropertyOrders action) {
        Map<Integer, List<BatchRequest.SetPropertyOrders.PropertyOrder>> orders = new LinkedHashMap<>();
        for (Map.Entry<Integer, List<GPropertyOrderDTO>> groupOrders : action.orders.entrySet()) {
            List<BatchRequest.SetPropertyOrders.PropertyOrder> converted = new ArrayList<>();
            for (GPropertyOrderDTO order : groupOrders.getValue())
                converted.add(new BatchRequest.SetPropertyOrders.PropertyOrder(order.propertyID, gwtConverter.convertOrCast(order.columnKey), order.ascending));
            orders.put(groupOrders.getKey(), converted);
        }
        return new BatchRequest.SetPropertyOrders(orders);
    }
}
