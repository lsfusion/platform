package lsfusion.tests;

import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.action.edit.FormSessionScope;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

// the caption of a property of a form, by its name in the form, and its session scope, APPLY, PIVOT options, QUICKFILTER
// and CUSTOM or NOCUSTOM, the ones it has, written as FORM writes them, and a failure unless they are the ones expected.
// Only the form keeps them all, so only java can ask
public class PropertyOptionsAction extends InternalAction {

    public PropertyOptionsAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        String formName = (String) getParam(0, context);
        String propertySID = (String) getParam(1, context);
        String expected = (String) getParam(2, context);

        String actual = options(context.getBL().findForm(formName).getPropertyDraw(propertySID));
        if (!expected.equals(actual))
            throw new RuntimeException(formName + " has " + propertySID + " with the options " + actual + ", not " + expected);
    }

    private static String options(PropertyDrawEntity<?, ?> property) {
        String options = "'" + ThreadLocalContext.localize(property.getCaption()) + "'";
        FormSessionScope scope = property.getDefaultChangeEventScope();
        if (scope != null)
            options += " " + (scope == FormSessionScope.OLDSESSION ? "THISSESSION" : scope);
        if (property.getApplyChange() != null)
            options += " APPLY";
        if (property.getAggrFunc() != null)
            options += " PIVOT " + property.getAggrFunc();
        ImList<PropertyObjectEntity> lastColumns = property.getLastAggrColumns();
        if (!lastColumns.isEmpty())
            options += " PIVOT LAST" + (property.isLastAggrDesc() ? " DESC" : "") + " (" + lastColumns.toString(column -> column.property.getName(), ", ") + ")";
        if (property.getFormula() != null)
            options += " PIVOT FORMULA '" + property.getFormula() + "' (" + property.getFormulaOperands().toString(PropertyDrawEntity::getSID, ", ") + ")";
        if (property.getQuickFilterProperty() != null)
            options += " QUICKFILTER " + property.getQuickFilterProperty().getSID();
        if (property.hasExplicitCustom())
            options += property.getCustom() != null ? " CUSTOM '" + property.getCustom() + "'" : " NOCUSTOM";
        return options;
    }
}
