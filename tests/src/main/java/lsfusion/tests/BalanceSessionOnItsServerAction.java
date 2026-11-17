package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.server.data.sql.SQLSession;
import lsfusion.server.data.sql.adapter.DataAdapter;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.admin.log.ServerLoggers;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;
import org.apache.log4j.AppenderSkeleton;
import org.apache.log4j.spi.LoggingEvent;

import java.lang.reflect.Method;
import java.sql.SQLException;

// what the connection balancing does with a session already on the server it would move it to - with the one database
// server of the tests, every session : a session holding a private connection is balanced as the round does it
// (balanceConnection, private, reached by reflection), and the connections opened meanwhile by this thread are counted
// from the connection log. What it ended with goes into cbFailure
public class BalanceSessionOnItsServerAction extends InternalAction {

    public BalanceSessionOnItsServerAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        Thread thread = Thread.currentThread();
        int[] opened = new int[1];
        AppenderSkeleton counter = new AppenderSkeleton() {
            protected void append(LoggingEvent event) {
                if (thread.getName().equals(event.getThreadName()) && String.valueOf(event.getMessage()).startsWith("NEW CONNECTION"))
                    opened[0]++;
            }
            public void close() {
            }
            public boolean requiresLayout() {
                return false;
            }
        };

        SQLSession sql = context.getDbManager().createSQL();
        String failure;
        try {
            sql.pushNoReadOnly(); // keeps the session's connection private until popNoReadOnly, as an INTERNAL <sql> does
            ServerLoggers.sqlConnectionLogger.addAppender(counter);
            try {
                Method balance = SQLSession.class.getDeclaredMethod("balanceConnection", DataAdapter.NeedServer.class, boolean.class);
                balance.setAccessible(true);
                Object moved = balance.invoke(sql, DataAdapter.NeedServer.BEST, false);
                failure = Boolean.TRUE.equals(moved) ? "a session was moved to the server it is on"
                        : opened[0] > 0 ? "balancing a session on the only server opened " + opened[0] + " connection(s)" : null;
            } finally {
                ServerLoggers.sqlConnectionLogger.removeAppender(counter);
                sql.popNoReadOnly();
            }
        } catch (Exception e) {
            throw Throwables.propagate(e);
        } finally {
            sql.close();
        }

        try {
            findProperty("cbFailure[]").change(failure, context);
        } catch (ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }
}
