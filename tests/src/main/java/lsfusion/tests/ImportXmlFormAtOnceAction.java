package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.base.col.SetFact;
import lsfusion.base.file.RawFileData;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.stat.struct.hierarchy.FormParseNode;
import lsfusion.server.logics.form.stat.struct.hierarchy.PropertyGroupParseNode;
import lsfusion.server.logics.form.stat.struct.imports.hierarchy.xml.ImportXMLAction;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

// two threads making the first IMPORT XML of one form at once : the one that comes first gives the form and its groups
// the namespaces they declare, which all the later imports of the form read. The name of the form's group holds it there,
// until the second thread either waits for it or goes on to read the file - and then the group has to have its
// namespaces too. What the test saw goes into ieoAtOnceFailure, and so does a run that did not have the two at once
public class ImportXmlFormAtOnceAction extends AtOnceAction {

    public ImportXmlFormAtOnceAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        try {
            Hold hold = new Hold();
            PropertyGroupParseNode group = new PropertyGroupParseNode(SetFact.EMPTYORDER(), null) {
                @Override
                public String getKey() {
                    return hold.call(() -> "details");
                }
            };
            FormParseNode form = new FormParseNode(SetFact.singletonOrder(group), "ieoNoNamespace");

            ImportXMLAction importXML = new ImportXMLAction(1, context.getBL().findForm("ImportExportOptions.ieoNoNamespace"), false, false, false);
            RawFileData file = new RawFileData("<doc/>".getBytes(StandardCharsets.UTF_8));
            String failure = runAtOnce(context, hold, form, "two threads gave the groups of one form their namespaces at once",
                    () -> importXML.getRootNode(file, null, null, form),
                    () -> {
                        importXML.getRootNode(file, null, null, form);
                        if (group.namespaceElement == null)
                            throw new IllegalStateException("an import began to read the file before the form's group got its namespaces");
                    });

            findProperty("ieoAtOnceFailure[]").change(failure, context);
        } catch (ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }
}
