package lsfusion.server.logics.form.interactive.action.userevent;

import lsfusion.base.col.interfaces.immutable.ImOrderMap;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.form.interactive.instance.object.GroupObjectInstance;
import lsfusion.server.logics.form.interactive.instance.object.PropertyColumn;
import lsfusion.server.logics.form.stat.struct.hierarchy.json.OrderedJSONObject;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class ReadOrdersAction extends ReadUserEventsAction {
    public ReadOrdersAction(GroupObjectEntity groupObject, LP<?> toProperty) {
        super(groupObject, toProperty);
    }

    @Override
    public List<JSONObject> createJSON(GroupObjectInstance group) {
        ImOrderMap<PropertyColumn, Boolean> orders = group.getUserOrders();
        List<JSONObject> objects = new ArrayList<>();
        for (PropertyColumn column : orders.keyOrderSet()) {
            Boolean order = orders.get(column);
            if (order != null) {
                JSONObject json = new OrderedJSONObject(); // its keys in the order the docs list them in

                json.put(UserEventAction.PROPERTY_KEY, column.property.getSID());
                json.put(OrderAction.DESC_KEY, order); // true is for desc on server

                objects.add(json);
            }
        }

        return objects;
    }

    @Override
    public LP<?> getDefaultToProperty(BusinessLogics BL) {
        return BL.userEventsLM.orders;
    }
}
