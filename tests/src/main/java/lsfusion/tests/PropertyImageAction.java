package lsfusion.tests;

import lsfusion.server.base.AppServerImage;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawExtraType;
import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

// the image a client gets for a property of a form - its file or icon, and the property computing it, which goes before
// the file -, and a failure unless it is the one another property of the form has, both by their names in the form
public class PropertyImageAction extends InternalAction {

    public PropertyImageAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        FormEntity form = context.getBL().findForm((String) getParam(0, context));
        String propertySID = (String) getParam(1, context);
        String expectedSID = (String) getParam(2, context);

        String actual = image(form.getPropertyDraw(propertySID), context);
        String expected = image(form.getPropertyDraw(expectedSID), context);
        if (!expected.equals(actual))
            throw new RuntimeException(propertySID + " has the image " + actual + ", not " + expected + " as " + expectedSID);
    }

    private static String image(PropertyDrawEntity<?, ?> property, ExecutionContext<ClassPropertyInterface> context) {
        AppServerImage image = property.getImage(context.getRemoteContext());
        PropertyObjectEntity<?> computed = property.getPropertyExtra(PropertyDrawExtraType.IMAGE);
        return (image != null ? image.imagePath + " " + image.fontClasses : null) + ", computed by " + (computed != null ? computed.property.getName() : null);
    }
}
