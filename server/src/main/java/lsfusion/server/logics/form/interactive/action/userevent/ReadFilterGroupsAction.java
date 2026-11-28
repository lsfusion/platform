package lsfusion.server.logics.form.interactive.action.userevent;

import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.action.SystemExplicitAction;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.filter.RegularFilterGroupInstance;
import lsfusion.server.logics.form.struct.filter.RegularFilterGroupEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;

import java.sql.SQLException;

import static lsfusion.base.BaseUtils.nvl;

public class ReadFilterGroupsAction extends SystemExplicitAction {
    private final RegularFilterGroupEntity filterGroup;
    private final LP<?> toProperty;

    public ReadFilterGroupsAction(RegularFilterGroupEntity filterGroup, LP<?> toProperty) {
        this.filterGroup = filterGroup;
        this.toProperty = toProperty;
    }

    @Override
    protected void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        FormInstance formInstance = context.getFormInstance(true, false);
        RegularFilterGroupInstance regularFilterGroup = formInstance != null ? formInstance.instanceFactory.getExInstance(filterGroup) : null;

        Integer index = 0; // no filter selected, as in a filter group of another form, or of no form, which has none here
        if (regularFilterGroup != null)
            index = regularFilterGroup.filters.indexOf(formInstance.regularFilterValues.get(regularFilterGroup)) + 1;

        nvl(toProperty, context.getBL().userEventsLM.filterGroups).change(index, context.getSession());
    }
}
