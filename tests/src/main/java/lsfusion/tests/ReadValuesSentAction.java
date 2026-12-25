package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.base.ReflectionUtils;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.interop.form.property.PropertyReadType;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.changed.FormChanges;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyDrawInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyReaderInstance;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

// the properties of the form the action runs in whose values its answer to its client carries
// (FormChanges.getGroupProperties, which the answer's JSON is made of), read the way the form reads that answer - a form
// opened with no client never does it by itself. A property the client does not show - on a page its tab strip does not
// show, in a collapsed container - is not read: the answer only says it is hidden. Each property of the form is marked in
// valueSentInForm by its name in the form, and in extraSentInForm with each extra - its caption, footer, background, ... -
// and each order of its PIVOT LAST - LAST0, LAST1, ... - and PIVOT ORDER - ORDER0, ... - the answer carries of it
public class ReadValuesSentAction extends InternalAction {

    public ReadValuesSentAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        LP<?> sent;
        LP<?> extraSent;
        try {
            sent = findProperty("valueSentInForm[STRING]");
            extraSent = findProperty("extraSentInForm[STRING,STRING]");
        } catch (ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }

        FormInstance form = context.getFormInstance(false, true);
        FormChanges changes = form.getChanges(context.stack, form.context);
        Set<PropertyDrawInstance> values = new HashSet<>();
        for (ImSet<PropertyDrawInstance> groupValues : changes.getGroupProperties().valueIt())
            for (PropertyDrawInstance property : groupValues)
                values.add(property);
        for (PropertyDrawInstance<?> property : form.properties)
            sent.change(values.contains(property) ? true : null, context, new DataObject(property.getSID()));

        ImMap<PropertyReaderInstance, ?> readers = (ImMap<PropertyReaderInstance, ?>) ReflectionUtils.getPrivateFieldValue(changes, "properties");
        for (PropertyReaderInstance reader : readers.keyIt()) {
            String extra = null;
            if (reader instanceof PropertyDrawInstance.ExtraReaderInstance)
                extra = ((PropertyDrawInstance<?>.ExtraReaderInstance) reader).getType().name();
            else if (reader instanceof PropertyDrawInstance.OrderReaderInstance)
                extra = (reader.getTypeID() == PropertyReadType.LAST ? "LAST" : "ORDER") + ((PropertyDrawInstance<?>.OrderReaderInstance) reader).index;
            if (extra != null)
                extraSent.change(true, context, new DataObject(reader.getPropertyDraw().getSID()), new DataObject(extra));
        }
    }
}
