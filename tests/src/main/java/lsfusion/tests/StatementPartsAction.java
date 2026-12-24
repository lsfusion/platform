package lsfusion.tests;

import lsfusion.base.col.SetFact;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.StatementParts;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

// the parts of a statement the given rules of the grammar read, each as its rule and its text, and a failure unless they
// are the parts expected
public class StatementPartsAction extends InternalAction {

    public StatementPartsAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        String statement = (String) getParam(0, context);
        String rules = (String) getParam(1, context);
        String expected = (String) getParam(2, context);

        String actual = StatementParts.get(context.getBL(), statement, SetFact.toSet(rules.split(", ")))
                .toString(part -> part.rule + ": " + statement.substring(part.start, part.end), "\n");
        if (!expected.equals(actual))
            throw new RuntimeException("the parts of `" + statement + "` are\n" + actual + "\nnot\n" + expected);
    }
}
