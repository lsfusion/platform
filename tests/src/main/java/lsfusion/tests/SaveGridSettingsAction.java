package lsfusion.tests;

import lsfusion.interop.form.design.FontInfo;
import lsfusion.interop.form.object.table.grid.user.design.ColumnUserPreferences;
import lsfusion.interop.form.object.table.grid.user.design.GroupObjectUserPreferences;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.sql.SQLException;
import java.util.Collections;

// the settings of a grid of the open form the action runs in - a column's caption, the column shown -, saved as the grid's
// settings dialog saves them: for the current user, for all users, or for each user in place of the user's own
public class SaveGridSettingsAction extends InternalAction {

    public SaveGridSettingsAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        String groupSID = (String) getParam(0, context);
        String propertySID = (String) getParam(1, context);
        String caption = (String) getParam(2, context);
        String scope = (String) getParam(3, context);

        ColumnUserPreferences column = new ColumnUserPreferences(false, caption, null, null, null, null, null, null, true);
        GroupObjectUserPreferences settings = new GroupObjectUserPreferences(Collections.singletonMap(propertySID, column), groupSID,
                new FontInfo(null, 0, false, false), null, null, true);
        context.getFormInstance(false, true).saveUserPreferences(context.stack, settings, scope.equals("all"), scope.equals("each"));
    }
}
