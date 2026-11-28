package lsfusion.server.logics.form.interactive.action.userevent;

import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.form.interactive.instance.filter.UserFilterInstance;
import lsfusion.server.logics.form.interactive.instance.object.GroupObjectInstance;
import lsfusion.server.logics.form.stat.struct.hierarchy.json.OrderedJSONObject;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class ReadFiltersAction extends ReadUserEventsAction {
    public ReadFiltersAction(GroupObjectEntity groupObject, LP<?> toProperty) {
        super(groupObject, toProperty);
    }

    @Override
    public List<JSONObject> createJSON(GroupObjectInstance group) {
        ImList<UserFilterInstance> filters = group.getUserFilters();
        List<JSONObject> objects = new ArrayList<>();
        for (UserFilterInstance filter : filters) {
            JSONObject filterObject = new OrderedJSONObject(); // its keys in the order the docs list them in
            filterObject.put(UserEventAction.PROPERTY_KEY, filter.column.property.getSID());
            filterObject.put(FilterAction.COMPARE_KEY, filter.compare.toString());
            filterObject.put(FilterAction.NEGATION_KEY, filter.negation);
            // storing String because filter JSON may be imported into filters form
            // and no cast to String is being done during import
            Object value = filter.value.getValue();
            if (value != null)
                filterObject.put(FilterAction.VALUE_KEY, value.toString());
            if (!filter.junction) {
                filterObject.put(FilterAction.OR_KEY, true);
            }
            objects.add(filterObject);
        }
        return objects;
    }

    @Override
    public LP<?> getDefaultToProperty(BusinessLogics BL) {
        return BL.userEventsLM.filters;
    }
}
