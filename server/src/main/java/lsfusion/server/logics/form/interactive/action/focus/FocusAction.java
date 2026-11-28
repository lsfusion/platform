package lsfusion.server.logics.form.interactive.action.focus;

import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.logics.action.SystemExplicitAction;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;

import java.sql.SQLException;

// сбрасывает объект в null
public class FocusAction extends SystemExplicitAction {
    private final PropertyDrawEntity property;

    public FocusAction(PropertyDrawEntity property) {
        this.property = property;
    }

    protected void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        FormInstance formInstance = context.getFormInstance(false, false);
        // a customized copy's own property, none of another form or with no form: nothing to focus, as ACTIVATE TAB selects
        // no tab there
        PropertyDrawEntity property = formInstance != null ? formInstance.entity.getExEntity(this.property) : null;
        if(property != null)
            formInstance.activateProperty(property);
    }
}
