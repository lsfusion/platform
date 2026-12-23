package lsfusion.tests;

import lsfusion.server.base.AppServerImage;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

// the caption a form opens with and the file of its icon, and a failure unless they are the ones expected
public class FormTitledAction extends InternalAction {

    public FormTitledAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        String formName = (String) getParam(0, context);
        String expectedCaption = (String) getParam(1, context);
        String expectedImage = (String) getParam(2, context);

        FormEntity form = context.getBL().findForm(formName);
        AppServerImage image = form.getImage(context.getRemoteContext());
        String actualCaption = ThreadLocalContext.localize(form.getCaption());
        String actualImage = image != null ? image.imagePath : null;
        if (!expectedCaption.equals(actualCaption) || !expectedImage.equals(actualImage))
            throw new RuntimeException(formName + " opens with " + actualCaption + ", " + actualImage + ", not with " + expectedCaption + ", " + expectedImage);
    }
}
