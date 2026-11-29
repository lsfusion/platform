package lsfusion.server.physics.admin.authentication.property;

import lsfusion.server.data.sql.SQLSession;
import lsfusion.server.logics.classes.data.LogicalClass;
import lsfusion.server.logics.property.CurrentEnvironmentProperty;
import lsfusion.server.physics.dev.i18n.LocalizedString;

// the user of the connection may evaluate a script, and so write a customization code (UserController.canEvaluate, the
// gate of /eval) : as currentUser, a parameter of every query of the session, TRUE in the server's own sessions
public class CanEvaluateProperty extends CurrentEnvironmentProperty {

    public CanEvaluateProperty() {
        super(LocalizedString.create("Can evaluate"), SQLSession.canEvaluateParam, LogicalClass.instance);

        finalizeInit();
    }
}
