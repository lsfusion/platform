package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.server.base.MutableClosedObject;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.BusinessLogicsBootstrap;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.action.session.controller.remote.RemoteSession;
import lsfusion.server.logics.action.session.controller.remote.RemoteSessionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.controller.remote.RemoteLogics;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.authentication.controller.remote.RemoteConnection;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.util.Set;
import java.util.concurrent.TimeUnit;

// with no parameter, run by a call of the Action API, makes the session of the call refuse to cancel its changes, as a
// session marked in a transaction and told not to cancel in it does (DataSession.cancelSession) - a full pool would close
// the session anyway, so that call is refused; with a parameter, waits until that session is back in the pool or closed :
// the server does either once the call has answered (RemoteLogics.runInNewSession). The session's flag, the pool, the
// context's session and a connection's being closed are private, reached by reflection
public class RefuseCancelOfAPISessionAction extends InternalAction {

    private static volatile RemoteSession refused;

    public RefuseCancelOfAPISessionAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        try {
            if (getOrderInterfaces().isEmpty())
                refuse(context);
            else
                waitCleaned();
        } catch (ReflectiveOperationException e) {
            throw Throwables.propagate(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw Throwables.propagate(e);
        }
    }

    private static void refuse(ExecutionContext<ClassPropertyInterface> context) throws ReflectiveOperationException {
        // a full pool closes the session anyway
        if (getPool().size() >= Settings.get().getFreeAPISessions())
            throw new Error("the pool has no room for the session of the call");

        DataSession session = context.getSession();
        Field inTransaction = DataSession.class.getDeclaredField("isInTransaction");
        inTransaction.setAccessible(true);
        inTransaction.set(session, true);
        session.setNoCancelInTransaction(true);

        Field sessionField = RemoteSessionContext.class.getDeclaredField("session");
        sessionField.setAccessible(true);
        refused = (RemoteSession) sessionField.get(ThreadLocalContext.get());
    }

    private static Set<RemoteSession> getPool() throws ReflectiveOperationException {
        RemoteLogics remoteLogics = (RemoteLogics) BusinessLogicsBootstrap.getSpringContextBean("remoteLogics");
        Field poolField = RemoteLogics.class.getDeclaredField("sessionsPool");
        poolField.setAccessible(true);
        return (Set<RemoteSession>) poolField.get(remoteLogics);
    }

    private static void waitCleaned() throws ReflectiveOperationException, InterruptedException {
        RemoteSession session = refused;
        refused = null;
        if (session == null)
            throw new Error("no session of a call refused to cancel its changes");

        Set<RemoteSession> pool = getPool();

        // a session closed by the pool is closed locally (RemoteSession.localClose), which closes its connection to the
        // database : its flag is read as another thread writes it
        Field sqlField = RemoteConnection.class.getDeclaredField("sql");
        sqlField.setAccessible(true);
        Object sql = sqlField.get(session);
        VarHandle closed = MethodHandles.privateLookupIn(MutableClosedObject.class, MethodHandles.lookup()).findVarHandle(MutableClosedObject.class, "closed", boolean.class);

        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!pool.contains(session) && !(boolean) closed.getVolatile(sql)) {
            if (System.nanoTime() - deadline >= 0)
                throw new Error("the session of the call neither came back to the pool nor was closed");
            Thread.sleep(20);
        }
    }
}
