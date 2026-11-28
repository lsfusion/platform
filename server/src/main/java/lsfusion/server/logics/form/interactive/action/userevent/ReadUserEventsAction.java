package lsfusion.server.logics.form.interactive.action.userevent;

import lsfusion.base.file.RawFileData;
import lsfusion.interop.session.ExternalUtils;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.action.SystemExplicitAction;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.object.GroupObjectInstance;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.Charset;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

public abstract class ReadUserEventsAction extends SystemExplicitAction {
    protected final GroupObjectEntity groupObject;
    protected final LP<?> toProperty;

    public ReadUserEventsAction(GroupObjectEntity groupObject, LP<?> toProperty) {
        this.groupObject = groupObject;
        this.toProperty = toProperty;
    }

    @Override
    protected void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        FormInstance formInstance = context.getFormInstance(true, false);
        GroupObjectInstance groupObjectInstance = formInstance != null ? formInstance.instanceFactory.getExInstance(groupObject) : null;
        // a group of another form, or of no form, has none here: the empty value, as a group with none gets
        store(context, groupObjectInstance != null ? createJSON(groupObjectInstance) : Collections.emptyList());
    }

    public void store(ExecutionContext<ClassPropertyInterface> context, List<JSONObject> objects) throws SQLException, SQLHandledException {
        LP<?> filterEventProperty = toProperty;
        if (filterEventProperty == null) {
            filterEventProperty = getDefaultToProperty(context.getBL());
        }
        String writeObject = null;
        if (!objects.isEmpty()) {
            // always writing JSON array for proper import into orders/filters form
            writeObject = new JSONArray(objects).toString();
        }
        Charset jsonCharset = ExternalUtils.jsonCharset;
        writeResult(filterEventProperty, writeObject != null ? new RawFileData(writeObject, jsonCharset) : RawFileData.EMPTY, "json", context, jsonCharset.toString());
    }

    public abstract List<JSONObject> createJSON(GroupObjectInstance group);
    public abstract LP<?> getDefaultToProperty(BusinessLogics BL);
}
