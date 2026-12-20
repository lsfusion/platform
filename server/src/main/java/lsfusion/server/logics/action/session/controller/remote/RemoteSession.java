package lsfusion.server.logics.action.session.controller.remote;

import com.google.common.base.Throwables;
import lsfusion.base.BaseUtils;
import lsfusion.base.col.SetFact;
import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.ServerResponse;
import lsfusion.interop.base.exception.AuthenticationException;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.connection.ConnectionInfo;
import lsfusion.interop.connection.UserInfo;
import lsfusion.interop.session.SessionInfo;
import lsfusion.interop.session.remote.RemoteSessionInterface;
import lsfusion.server.base.controller.context.Context;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.LogicsInstance;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.navigator.controller.env.ChangesController;
import lsfusion.server.logics.navigator.controller.env.FormController;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.authentication.controller.remote.RemoteConnection;
import lsfusion.server.physics.admin.log.ServerLoggers;
import lsfusion.server.physics.exec.db.controller.manager.DBManager;

import java.rmi.RemoteException;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

public class RemoteSession extends RemoteConnection implements RemoteSessionInterface {
    private DataSession dataSession;

    public RemoteSession(int port, LogicsInstance logicsInstance, AuthenticationToken token, SessionInfo sessionInfo, ExecutionStack stack) throws RemoteException, ClassNotFoundException, SQLException, SQLHandledException, InstantiationException, IllegalAccessException {
        super(port, "session", logicsInstance, token, sessionInfo, stack);
    }

    @Override
    protected Context createContext() {
        return new RemoteSessionContext(this);
    }

    @Override
    protected void initContext(LogicsInstance logicsInstance) throws SQLException, InstantiationException, IllegalAccessException, ClassNotFoundException, SQLHandledException {
        super.initContext(logicsInstance);

        this.dataSession = createSession();
    }

    private ConnectionInfo connectionInfo;
    // whether the session is of the call's token and connection : the session of the pool the call takes, checked once it is taken
    // (servesAsIs) - till then another call can take it and build it again for its own context
    public boolean equalsConnectionContext(AuthenticationToken token, ConnectionInfo connectionInfo) {
        return token.equals(this.token) && BaseUtils.hashEquals(connectionInfo, this.connectionInfo);
    }

    // whether the session, taken from the pool for a call, serves it as it is : it is of the call's token and connection, the token
    // is not expired, and what the context of the user is built of has not changed since (the version - none is never current)
    public boolean servesAsIs(AuthenticationToken token, ConnectionInfo connectionInfo) {
        if(Settings.get().isReinitAPISession() || !equalsConnectionContext(token, connectionInfo)) // none does if the context is built again on every call
            return false;
        try { // we have to recheck token for its expiration
            securityManager.parseToken(token);
        } catch (AuthenticationException e) {
            return false;
        }
        return contextVersion != null && contextVersion.equals(readContextVersion());
    }

    // the version of what the context of the user is built of (Security.connectionContextVersion) this context was built at,
    // read before anything of it. The version is LAZY WAIT : the server keeps its value, so it is read with no session, as a
    // rule with no query
    private Object contextVersion;
    private Object readContextVersion() {
        LP version = businessLogics.securityLM.connectionContextVersion;
        try {
            return dbManager.readLazyValue(version.property, version.getMapValues(user)).getValue();
        } catch (SQLException | SQLHandledException e) {
            throw Throwables.propagate(e);
        }
    }
    @Override
    public void initConnectionContext(AuthenticationToken token, ConnectionInfo connectionInfo, ExecutionStack stack) throws SQLException, SQLHandledException {
        userContextInitialized = false; // the user is not initialized yet (or is the previous one when the pooled session is reinitialized), so the client context should not be changed in getExecSession
        try {
            this.connectionInfo = connectionInfo;
            super.initConnectionContext(token, connectionInfo, stack);
        } catch (AuthenticationException e) { // if we have authentication exception, postpone it maybe only noauth will be used (authenticate with anonymous token)
            authException = e;
            super.initConnectionContext(AuthenticationToken.ANONYMOUS, connectionInfo, stack);
        }
    }

    // the client context is not persisted for the API sessions : the API user is usually shared by many clients / threads
    // (and the session context is reinitialized on almost every request), so persisting it would update the same user row
    // on every request with different values (which leads to update conflicts)
    // the changes are made in the session (so the request sees its client context in the user properties) before every request
    // (see getExecSession), and stay there until the session is cleaned / closed (or applied by the request itself)
    private boolean userContextInitialized;
    @Override
    protected void initUserContext(UserInfo userInfo, DataSession session, ExecutionStack stack) throws SQLException, SQLHandledException {
        contextVersion = readContextVersion();
        changeUserContext(userInfo, session);
        try {
            initUserContext(session);
        } finally { // the connection initialization can apply the session (see initComputer), so the changes should not stay in it
            session.cancelSession(SetFact.EMPTY());
        }

        userContextInitialized = true;
    }

    @Override
    protected ServerResponse prepareResponse(long requestIndex, List<ClientAction> pendingActions, ExecutionStack stack, boolean forceLocalEvents, boolean paused) {
        return null;
    }

    @Override
    protected Set<Thread> getAllContextThreads() {
        return null;
    }

    @Override
    protected String getCurrentAuthToken() {
        //assert authException == null; // in theory checkEnableApi always should be called first
        return super.getCurrentAuthToken();
    }

    @Override
    protected FormController createFormController() {
        return new FormController() {
            @Override
            public void changeCurrentForm(String form) {
                throw new RuntimeException("not supported");
            }

            @Override
            public String getCurrentForm() {
                return null;
            }

            @Override
            public String getActiveForm() {
                return null;
            }
        };
    }

    @Override
    protected ChangesController createChangesController() {
        return new ChangesController() {
            protected DBManager getDbManager() {
                return dbManager;
            }
        };
    }

    @Override
    protected Long getConnectionId() {
        return null;
    }

    @Override
    public Object getProfiledObject() {
        return "rs";
    }

    @Override
    protected void onClose() {
        try {
            dataSession.close();
        } catch (Throwable t) {
            ServerLoggers.sqlSuppLog(t);
        }
        
        super.onClose();
    }

    // whether the session is clean for the pool : the changes of the call it served are cancelled
    public boolean clean() {
        try {
            authException = null; // we need to clean authException before getting to the pool
            return dataSession.cancelSession(SetFact.EMPTY());
        } catch (Throwable t) {
            ServerLoggers.sqlSuppLog(t);
            return false;
        }
    }

    @Override
    public ExecSession getExecSession() throws SQLException, SQLHandledException {
        if(userContextInitialized) { // the client context is not changed yet (after the initialization), or the changes could have been canceled (when the pooled session was cleaned, or by the previous request in the same session)
            changeUserContext(connectionInfo.userInfo, dataSession);
            // the session is made before any user, and one of the pool is taken by the calls of others : the user's
            // right is read again for each call, under its role's settings, as a session made for a call reads it
            dataSession.env.canEvaluate = dataSession.user.canEvaluate();
        }

        return new ExecSession(dataSession);
    }
}
