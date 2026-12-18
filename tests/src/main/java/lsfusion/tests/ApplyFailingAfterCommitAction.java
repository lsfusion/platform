package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.server.data.sql.SQLSession;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.navigator.controller.env.SQLSessionLSNProvider;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;
import org.postgresql.replication.LogSequenceNumber;

import java.lang.reflect.Field;
import java.sql.SQLException;

// applies the changes of its session with a commit that fails once done, as one does when the connection is lost as the
// database confirms it : the step after the commit that writes the LSN (SQLSession.commitTransaction) throws, through the
// session's LSN provider, swapped for the apply by reflection. The apply failing so is caught - the changes are committed -, any
// other end of it fails the test
public class ApplyFailingAfterCommitAction extends InternalAction {

    public ApplyFailingAfterCommitAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        DataSession session = context.getSession();
        try {
            Field field = SQLSession.class.getDeclaredField("lsnProvider");
            field.setAccessible(true);
            SQLSessionLSNProvider provider = (SQLSessionLSNProvider) field.get(session.sql);
            RuntimeException failure = new RuntimeException("the commit fails once done");
            field.set(session.sql, new SQLSessionLSNProvider() {
                public void updateLSN(LogSequenceNumber lsn) {
                    throw failure;
                }

                public LogSequenceNumber getLSN() {
                    return provider.getLSN();
                }
            });
            Throwable failed = null;
            try {
                session.applyException(context.getBL(), context.stack);
            } catch (Throwable t) {
                failed = t;
            } finally {
                field.set(session.sql, provider);
            }
            if(failed == null || !Throwables.getCausalChain(failed).contains(failure))
                throw new RuntimeException("the apply did not fail with its commit failing once done", failed);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw Throwables.propagate(e);
        }
    }
}
