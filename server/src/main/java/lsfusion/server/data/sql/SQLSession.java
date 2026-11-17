package lsfusion.server.data.sql;

import com.google.common.base.Throwables;
import lsfusion.base.*;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.heavy.concurrent.weak.ConcurrentIdentityWeakHashMap;
import lsfusion.base.col.heavy.concurrent.weak.ConcurrentWeakHashMap;
import lsfusion.base.col.heavy.weak.WeakLinkedHashSet;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.base.col.interfaces.mutable.MExclMap;
import lsfusion.base.col.interfaces.mutable.mapvalue.ImFilterValueMap;
import lsfusion.base.col.lru.LRUUtil;
import lsfusion.base.col.lru.LRUWSVSMap;
import lsfusion.base.lambda.EConsumer;
import lsfusion.base.lambda.ERunnable;
import lsfusion.base.lambda.Provider;
import lsfusion.server.base.MutableClosedObject;
import lsfusion.server.base.controller.stack.ExecutionStackAspect;
import lsfusion.server.base.controller.stack.ParamMessage;
import lsfusion.server.base.controller.stack.StackMessage;
import lsfusion.server.base.controller.stack.ThrowableWithStack;
import lsfusion.server.base.controller.thread.ThreadUtils;
import lsfusion.server.data.OperationOwner;
import lsfusion.server.data.QueryEnvironment;
import lsfusion.server.data.expr.key.KeyExpr;
import lsfusion.server.data.expr.query.GroupType;
import lsfusion.server.data.expr.value.ValueExpr;
import lsfusion.server.data.query.IQuery;
import lsfusion.server.data.query.Query;
import lsfusion.server.data.query.compile.CompileOrder;
import lsfusion.server.data.query.exec.*;
import lsfusion.server.data.query.exec.materialize.PureTime;
import lsfusion.server.data.query.exec.materialize.PureTimeInterface;
import lsfusion.server.data.query.modify.ModifyQuery;
import lsfusion.server.data.query.result.MapResultHandler;
import lsfusion.server.data.query.result.ReadAllResultHandler;
import lsfusion.server.data.query.result.ReadBatchResultHandler;
import lsfusion.server.data.query.result.ResultHandler;
import lsfusion.server.data.sql.adapter.DataAdapter;
import lsfusion.server.data.sql.connection.ConnectionPool;
import lsfusion.server.data.sql.connection.ExConnection;
import lsfusion.server.data.sql.exception.SQLTimeoutException;
import lsfusion.server.data.sql.exception.*;
import lsfusion.server.data.sql.lambda.SQLConsumer;
import lsfusion.server.data.sql.lambda.SQLRunnable;
import lsfusion.server.data.sql.statement.ParsedStatement;
import lsfusion.server.data.sql.statement.PreParsedStatement;
import lsfusion.server.data.sql.syntax.SQLSyntax;
import lsfusion.server.data.sql.table.GlobalTempTablePool;
import lsfusion.server.data.sql.table.SQLTemporaryPool;
import lsfusion.server.data.sql.table.TemporaryTableStruct;
import lsfusion.server.data.stat.Cost;
import lsfusion.server.data.stat.PropStat;
import lsfusion.server.data.stat.Stat;
import lsfusion.server.data.table.*;
import lsfusion.server.data.type.ConcatenateType;
import lsfusion.server.data.type.Type;
import lsfusion.server.data.type.TypeFunc;
import lsfusion.server.data.type.TypeObject;
import lsfusion.server.data.type.exec.TypeEnvironment;
import lsfusion.server.data.type.exec.TypePool;
import lsfusion.server.data.type.parse.AbstractParseInterface;
import lsfusion.server.data.type.parse.ParseInterface;
import lsfusion.server.data.type.reader.Reader;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.data.value.Value;
import lsfusion.server.data.where.Where;
import lsfusion.server.data.where.classes.ClassWhere;
import lsfusion.server.logics.action.session.change.modifier.Modifier;
import lsfusion.server.logics.action.session.change.modifier.SessionModifier;
import lsfusion.server.logics.classes.data.ArrayClass;
import lsfusion.server.logics.classes.data.StringClass;
import lsfusion.server.logics.classes.data.TSVectorClass;
import lsfusion.server.logics.classes.data.file.StringFileBasedClass;
import lsfusion.server.logics.classes.data.integral.IntegerClass;
import lsfusion.server.logics.form.stat.LimitOffset;
import lsfusion.server.logics.form.stat.struct.plain.JDBCTable;
import lsfusion.server.logics.navigator.controller.env.SQLSessionContextProvider;
import lsfusion.server.logics.navigator.controller.env.SQLSessionLSNProvider;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.log.ServerLoggers;
import lsfusion.server.physics.admin.monitor.StatusMessage;
import lsfusion.server.physics.admin.monitor.ThreadDebugInfo;
import lsfusion.server.physics.admin.monitor.sql.SQLDebugInfo;
import lsfusion.server.physics.admin.monitor.sql.SQLThreadInfo;
import lsfusion.server.physics.exec.db.controller.manager.DBManager;
import lsfusion.server.physics.exec.db.table.DBTable;
import lsfusion.server.physics.exec.db.table.ImplementTable;
import org.apache.log4j.Logger;
import org.postgresql.PGConnection;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;

import java.lang.management.ManagementFactory;
import java.lang.ref.WeakReference;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static lsfusion.base.BaseUtils.nvl;
import static lsfusion.server.data.table.IndexType.*;
import static lsfusion.server.physics.admin.log.ServerLoggers.*;

public class SQLSession extends MutableClosedObject<OperationOwner> implements AutoCloseable {

    public static Thread getJavaSQLSession(long processId) throws SQLException {
        for(SQLSession sqlSession : sqlSessionMap.keySet()) {
            ExecutingStatement executingStatement = sqlSession.executingStatement;
            if(executingStatement != null && ((PGConnection)executingStatement.statement.getConnection()).getBackendPID() == processId)
                return sqlSession.getActiveThread();
        }
        return null;
    }
    private ExecutingStatement executingStatement;

    private static final Logger logger = ServerLoggers.sqlLogger;
    private static final Logger handLogger = ServerLoggers.sqlHandLogger;
    private static final Logger sqlConflictLogger = ServerLoggers.sqlConflictLogger;

    private static ConcurrentIdentityWeakHashMap<SQLSession, Integer> sqlSessionMap = MapFact.getGlobalConcurrentIdentityWeakHashMap();
    public static ConcurrentHashMap<Long, Long> threadAllocatedBytesAMap = MapFact.getGlobalConcurrentHashMap();
    public static ConcurrentHashMap<Long, Long> threadAllocatedBytesBMap = MapFact.getGlobalConcurrentHashMap();

    private Long startTransaction;
    private Map<String, Integer> attemptCountMap = new HashMap<>();
    public StatusMessage statusMessage;

    public static SQLSession getSQLSessionJava(Thread thread) {
        for(SQLSession sqlSession : sqlSessionMap.keySet()) {
            Thread activeThread = sqlSession.getActiveThread();
            if(activeThread != null && activeThread == thread)
                return sqlSession;
        }
        logger.error(String.format("Failed to interrupt process %s: no private connection found", thread));
        return null;
    }

    // safe cancel
    public static boolean cancelExecutingStatement(DBManager dbManager, Thread thread, ThrowableWithStack interrupt) throws SQLException, SQLHandledException {
        // assert interrupt => Thread.interrupted
        // having both thread and statement in executing statement is the only way to guarantee that we'll cancel the statement of the required processId
        Result<Boolean> canceled = new Result(false);
        SQLSession cancelSession = SQLSession.getSQLSessionJava(thread);
        if(cancelSession != null) {
            cancelSession.runSyncActiveThread(thread, () -> {
                ExecutingStatement executingStatement = cancelSession.executingStatement;
                if(executingStatement != null) {
                    ServerLoggers.exinfoLog("SQL SESSION INTERRUPT " + thread + " PROCESS " + thread.getId() + " SQL " + ((PGConnection) executingStatement.statement.getConnection()).getBackendPID() + " QUERY " + executingStatement.statement.toString());

                    // we're trying to cancel executing statement, because ddl task might stop some query in pooled connection that is already used by some other thread
                    executingStatement.interrupt = interrupt;
                    executingStatement.forcedCancel = true;
                    executingStatement.statement.cancel();
                    canceled.set(true);
                }
            });
        }
        return canceled.result;
    }

    public static Map<Integer, SQLThreadInfo> getSQLThreadMap() {
        ConcurrentWeakHashMap<Thread, SQLDebugInfo> sqlDebugInfoMap = SQLDebugInfo.getSqlDebugInfoMap();

        Map<Integer, SQLThreadInfo> sessionMap = new HashMap<>();
        for (SQLSession sqlSession : sqlSessionMap.keySet()) {
            Thread javaThread = sqlSession.getActiveThread();
            SQLDebugInfo sqlDebugInfo = sqlDebugInfoMap.get(javaThread);
            String debugInfo = sqlDebugInfo == null ? null : sqlDebugInfo.toString(sqlSession);

            ExConnection connection = sqlSession.getDebugConnection();
            if (connection != null) {
                sessionMap.put(((PGConnection) connection.sql).getBackendPID(), new SQLThreadInfo(javaThread,
                        sqlSession.threadDebugInfo, sqlSession.isInTransaction(), sqlSession.startTransaction, sqlSession.getAttemptCountMap(),
                        sqlSession.contextProvider.getThreadCurrentUser(), sqlSession.contextProvider.getThreadCurrentComputer(),
                        sqlSession.getExecutingStatement(), sqlSession.isDisabledNestLoop, sqlSession.getQueryTimeout(),
                        debugInfo, sqlSession.statusMessage));
            }
        }
        return sessionMap;
    }

    public static Long getThreadAllocatedBytes(Long currentAllocatedBytes, Long id) {
            Long a = threadAllocatedBytesAMap.get(id);
            return (currentAllocatedBytes == null ? 0 : currentAllocatedBytes) - (a == null ? 0 : a);
    }

    public static void updateThreadAllocatedBytesMap() {
        threadAllocatedBytesAMap = MapFact.getGlobalConcurrentHashMap(threadAllocatedBytesBMap);
        threadAllocatedBytesBMap.clear();
        long[] allThreadIds = ManagementFactory.getThreadMXBean().getAllThreadIds();
        long[] threadAllocatedBytes = ThreadUtils.getThreadAllocatedBytes(allThreadIds);
        if (threadAllocatedBytes != null) {
            for (int i=0;i<allThreadIds.length;i++) {
                threadAllocatedBytesBMap.put(allThreadIds[i], threadAllocatedBytes[i]);
            }
        }
    }

    public String getExecutingStatement() {
        return executingStatement == null ? null : executingStatement.statement.toString();
    }

    // forced unsafe cancel
    public static void cancelExecutingStatement(SQLSession sql, Integer processId) throws SQLException {
        sql.executeDDL(sql.syntax.getCancelActiveTaskQuery(processId));
    }

    // the reaction to a table that no longer exists, run from afterStatementExecute / afterExStatementExecute for every statement path at once - and run THERE rather than in the catch blocks
    // because it takes temporaryTablesLock : the opposite order is taken by every truncate of a returned table (returnTemporaryTable holds temporaryTablesLock and goes down to lockConnection),
    // so reacting while the connection lock is still held would deadlock against it - and both threads hold the session read lock, so nothing could restart or close the session afterwards
    // marking the transaction as aborted is NOT done here : those paths also catch what the driver throws on this side (binding a parameter before the statement is sent, reading a result of a
    // query that succeeded), and postgres has not aborted anything then - the mark would only make a later truncate a silent no-op and put a dirty table back in the pool
    private void handleNotExistingTable(Throwable t, ExConnection connection) {
        if(!(t instanceof SQLException))
            return;

        SQLException e = (SQLException) t;
        if(syntax.isTableDoesNotExist(e)) {
            String table = getNotExistingTable(e);
            handLogger.info("TABLE DOES NOT EXIST " + (table != null ? table + ", " : "") + sessionDebugInfo); // the name it is about : this log is also where a 42P01 on a PERMANENT table ends up

            if(table != null)
                evictNotExistingTable(table, connection);
        }
    }

    // the same two steps for every statement path that catches the throwable itself : log it and keep it for afterStatementExecute, which both rethrows it and reacts to a vanished table
    private void handleStatementException(Throwable e, Statement statement, Result<Throwable> firstException) {
        logger.error((statement == null ? "PREPARING STATEMENT" : statement.toString()) + " " + e.getMessage());
        firstException.set(e);
    }

    private Throwable handle(SQLException e, String message, ExConnection connection) {
        return handle(e, message, false, connection, true, false, null);
    }

    public Integer getQueryTimeout() {
        try {
            return executingStatement == null ? null : executingStatement.statement.getQueryTimeout();
        } catch (SQLException e) {
            return null;
        }
    }

    public static void runSuppressed(SQLRunnable run, Result<Throwable> firstException) {
        try {
            run.run();
        } catch (Throwable t) {
            if(t instanceof ThreadDeath)
                ServerLoggers.exinfoLog("UNEXPECTED THREAD DEATH");
            if(firstException.result == null)
                firstException.set(t);
            else
                try {
                    ServerLoggers.sqlSuppLog(t);
                } catch (Throwable sl) { // suppress'им логирование, так как runSuppressed не оборачиваются в try finally а важно, что при Interrupt'е надо выполнить остальные                
                }
        }
    }

    public static void finishExceptions(Result<Throwable> firstException) throws SQLException {
        if(firstException.result != null)
            throw ExceptionUtils.propagate(firstException.result, SQLException.class);
    }

    private void finishHandledExceptions(Result<Throwable> firstException) throws SQLException, SQLHandledException {
        if(firstException.result != null)
            throw ExceptionUtils.propagate(firstException.result, SQLException.class, SQLHandledException.class);
    }

    public SQLSyntax syntax;

    public final SQLSessionContextProvider contextProvider;
    public final SQLSessionLSNProvider lsnProvider;

    public <F extends Field> Function<F, String> getDeclare(final TypeEnvironment typeEnv) {
        return getDeclare(syntax, typeEnv);
    }
    
    public static <F extends Field> Function<F, String> getDeclare(final SQLSyntax syntax, final TypeEnvironment typeEnv) {
        return value -> value.getDeclare(syntax, typeEnv);
    }

    private final ConnectionPool connectionPool;
    private final DataAdapter adapter;
    public final TypePool typePool;

    public ExConnection getConnection() throws SQLException {
        temporaryTablesLock.lock();
        ExConnection resultConnection = null;
        boolean useCommon = false;
        if (privateConnection != null) {
            explicitNeedPrivate++; // нужно чтобы никто не вернул connection, до returnConnection, по сути мы требуем private, если он уже есть

            needPrivate(); // на самом деле не обязательно вызывать (connection уже private), чисто для скобок needPrivate / tryCommon в returnConnection

            resultConnection = privateConnection;
            temporaryTablesLock.unlock();
        } else
            useCommon = true;

        try {
            if (useCommon)
                resultConnection = connectionPool.getConnection(this, poolNeedServer(), lsnProvider, contextProvider);
            resultConnection.checkClosed();
            resultConnection.updateLogLevel(syntax);
        } catch (Throwable t) {
            if(useCommon)
                temporaryTablesLock.unlock();
            throw Throwables.propagate(t);
        }
        debugConnection = resultConnection;
        return resultConnection;
    }

    public void returnConnection(ExConnection connection, OperationOwner owner) throws SQLException {
        debugConnection = null;
        if(privateConnection !=null) { // вернутся / изменится не может так как explicitNeedPrivate включен
            assert privateConnection == connection;
            // по сути lockTryCommon, но так как в getConnection lockNeedPrivate - нельзя использовать, оставим здесь этот код в явную
            temporaryTablesLock.lock();

            try {
                explicitNeedPrivate--;

                tryCommon(owner, false); // здесь не может быть true, так как в removeUnused идут DDL команды, которые тоже используют get/returnConnection, и получается бесконечный цикл
            } finally {
                temporaryTablesLock.unlock();
            }
        } else { // висит полный lock
            try {
                connectionPool.returnConnection(this, connection, false);
            } finally {
                temporaryTablesLock.unlock();
            }
        }
    }

    private ExConnection privateConnection = null;
    
    private ExConnection debugConnection = null; // executing connection, usually private, but sometimes common
    public ExConnection getDebugConnection() {
        if(debugConnection != null)
            return debugConnection;
        return privateConnection;
    }

    public boolean inconsistent = false;

    public final static char paramPrefix = '\uE000';
    public final static char paramPostfix = '\u2063';
    public final static String userParam = getParamName("user");
    public final static String authTokenParam = getParamName("authtoken");
    public final static String isServerRestartingParam = getParamName("isServerRestarting");
    public final static String computerParam = getParamName("computer");
    public final static String formParam = getParamName("form");
    public final static String activeFormParam = getParamName("activeForm");
    public final static String connectionParam = getParamName("connection");
    public final static String canEvaluateParam = getParamName("canEvaluate");
    public final static String isDevParam = getParamName("isDev");
    public final static String isLightStartParam = getParamName("isLightStart");
    public final static String inTestModeParam = getParamName("inTestMode");
    public final static String projectLSFDirParam = getParamName("projectLSFDirParam");
    public final static String limitParam = getParamName("limitParam");
    public final static String offsetParam = getParamName("offsetParam");

    public static String getParamName(String param) {
        return paramPrefix + param + paramPostfix;
    }

    private ReentrantReadWriteLock lock = new ReentrantReadWriteLock(true);
    private ReentrantLock temporaryTablesLock = new ReentrantLock(true);
    private ReentrantReadWriteLock connectionLock = new ReentrantReadWriteLock(true);

    public final ThreadDebugInfo threadDebugInfo;

    public SQLSession(DataAdapter adapter, SQLSessionContextProvider contextProvider, SQLSessionLSNProvider lsnProvider) {
        syntax = adapter.syntax;
        connectionPool = adapter;
        this.adapter = adapter;
        typePool = adapter;
        this.contextProvider = contextProvider;
        this.lsnProvider = lsnProvider;
        sqlSessionMap.put(this, 1);

        ServerLoggers.exinfoLog("SQL SESSION OPEN " + this);

        Thread currentThread = Thread.currentThread();
        threadDebugInfo = new ThreadDebugInfo(currentThread.getName(),
                Settings.get().isStacktraceInSQLSession() ? ThreadUtils.getJavaStack(currentThread.getStackTrace()) : null);
    }

    private void needPrivate() throws SQLException {
        needPrivate(poolNeedServer());
    }

    // a slot is a relation of ONE server, and a session holding nothing else gives its connection back (see tryCommon) - so the next connection it takes has to be to the same server, or the
    // statement lands where the relation does not exist and the pool reads that as somebody having swept its tables. Null when no slot is held, which is the ordinary choice by load.
    // Every slot a session holds is on one server, which is what makes "the first one" an answer for all of them : they are taken on the connection the session is on, and a move takes them
    // all together. The assertion is there because a session split over two servers has no good answer here - whichever is picked, the statements about the others fail on a missing relation
    private DataAdapter.NeedServer poolNeedServer() {
        DataAdapter.Server needServer = null;
        for(String table : sessionTablesMap.keySet())
            if(GlobalTempTablePool.isPoolName(table)) {
                DataAdapter.Server server = adapter.tempTablePool.getServer(table);
                if(server != null) {
                    if(needServer != null && !needServer.equals(server)) // inside the branch : the message is not worth building on a path that runs for every connection a session takes
                        ServerLoggers.assertLog(false, "POOL SLOTS OF ONE SESSION ON TWO SERVERS : " + table + " ON " + server.host + " AND " + needServer.host);
                    needServer = server;
                }
            }
        return needServer != null ? DataAdapter.NeedExplicitServer.EXPLICIT(needServer) : null;
    }

    // where the slots are comes FIRST, and the server being asked for second : a session that gave its connection back while holding slots has nowhere to copy them from, so taking the asked
    // for server straight away would leave them behind on the other one - and the session would then be holding slots on two servers, with the next statement about either failing on a
    // relation that is not there. Taking their server first gives the balancing below a source to move them from, which is what makes the move to the asked for server a move at all
    private void needBalancedPrivate(DataAdapter.NeedServer needServer) throws SQLException, SQLHandledException {
        DataAdapter.NeedServer slotServer = poolNeedServer();
        needPrivate(slotServer != null ? slotServer : needServer);

        balanceConnection(needServer, true);
    }

    private void needPrivate(DataAdapter.NeedServer needServer) throws SQLException { // получает unique connection
        assertLock();
        if(privateConnection ==null) {
            assert transactionTables.isEmpty();
            privateConnection = connectionPool.getConnection(this, needServer, lsnProvider, contextProvider);
//            sqlHandLogger.info("Obtaining backend PID: " + ((PGConnection) privateConnection.sql).getBackendPID());
//            System.out.println(this + " : NULL -> " + privateConnection + " " + " " + sessionTablesMap.keySet() + ExceptionUtils.getStackTrace());
        }
    }

    private void tryCommon(OperationOwner owner, boolean removeUnused) throws SQLException { // пытается вернуться к
        assertLock();

        if(removeUnused)
            removeUnusedTemporaryTables(false, owner);

        // в зависимости от политики или локальный пул (для сессии) или глобальный пул
        // a table of the connection's own pool is a reason to keep the connection ; a slot of the node pool is not - it is a permanent relation, and any connection to the same server reads it.
        // The needPrivate / tryCommon braces no longer match one to one because of that : a session that gave its connection back over a slot comes here again with nothing to give
        if(privateConnection != null && inTransaction == 0 && !hasLocalTables() && explicitNeedPrivate == 0) { // вернемся к commonConnection'у
            connectionPool.returnConnection(this, privateConnection, false);
//            System.out.println(this + " " + privateConnection + " -> NULL " + " " + sessionTablesMap.keySet() +  ExceptionUtils.getStackTrace());
//            sqlHandLogger.info("Returning backend PID: " + ((PGConnection) privateConnection.sql).getBackendPID());
            privateConnection = null;
        }
    }

    public boolean isWriteLockedByCurrentThread() {
        return lock.isWriteLockedByCurrentThread();
    }

    private void assertLock() {
        ServerLoggers.assertLog((temporaryTablesLock.isLocked() && lock.getReadLockCount() > 0) || lock.isWriteLocked(), "TEMPORARY TABLE SHOULD BY LOCKED");
    }

    private int explicitNeedPrivate;
    public void lockNeedPrivate() throws SQLException {
        temporaryTablesLock.lock();

        try {
            explicitNeedPrivate++;

            needPrivate();
        } finally {
            temporaryTablesLock.unlock();
        }
    }

    public void lockTryCommon(OperationOwner owner) throws SQLException {
        temporaryTablesLock.lock();
        try {
            explicitNeedPrivate--;

            tryCommon(owner, false);
        } finally {
            temporaryTablesLock.unlock();
        }
    }

    private volatile int inTransaction = 0; // счетчик для по сути распределенных транзакций; volatile - a task read it from its own thread while its submitter waits (see ExecutionStack.isInTransaction)

    // the transactions of the executing thread, so that a check deep inside the user interaction path can find them without the session being passed down the stack
    // (and the transaction can be another session's anyway); a list rather than a single entry : the thread can enter a transaction on another sql session while holding this one
    private static final ThreadLocal<List<SQLSession>> threadTransactions = ThreadLocal.withInitial(ArrayList::new);
    public static boolean isThreadInTransaction() {
        for(SQLSession sqlSession : threadTransactions.get())
            if(sqlSession.isInTransaction()) // reading the session rather than trusting the list : a missed removal (a pooled thread) then simply reports no transaction
                return true;
        return false;
    }

    public boolean isInTransaction() {
        return inTransaction > 0;
    }

    public int getTransactionLevel() { // to tell whether the level a caller started is still open - isInTransaction alone would also see an outer one (see DBManager.run)
        return inTransaction;
    }

    public static void setACID(Connection connection, boolean ACID, SQLSyntax syntax) throws SQLException {
        if(ACID) // setting parameters before starting / after ending transaction to do not have transaction aborted exception 
            setEnvParams(connection, true, syntax);

        connection.setAutoCommit(!ACID);
        connection.setReadOnly(!ACID);

        if(!ACID)
            setEnvParams(connection, false, syntax);
    }

    public static void setEnvParams(Connection connection, boolean ACID, SQLSyntax syntax) throws SQLException {
        try (Statement statement = createSingleStatement(connection)) {
            syntax.setACID(statement, ACID);
        } catch (SQLException e) { // there can be permission denied, so we'll just suppress that exception
            sqlSuppLog(e);
        }
    }

    private void lockRead(OperationOwner owner) {
        lockRead(owner, false);
    }

    private boolean tryLockRead(OperationOwner owner) {
        return lockRead(owner, true);
    }

    private boolean lockRead(OperationOwner owner, boolean tryLock) {
        checkClosed();

        if(tryLock) {
            boolean locked = lock.readLock().tryLock();
            if(!locked)
                return false;
        } else {
//            ServerLoggers.pausableLogStack("LOCKREAD TRY " + this);
            lock.readLock().lock();
        }
//        ServerLoggers.pausableLogStack("LOCKREAD GET " + this);

        setActiveThread(owner, lock.readLock());

        return true;
    }


    @Override
    public String toString() {
        return "SQL@"+System.identityHashCode(this);
    }

    private void checkClosed() {
        ServerLoggers.assertLog(!isClosed(), "SQL SESSION IS ALREADY CLOSED " + this);
        if(isClosed())
            throw new RuntimeException("Sql session is already closed"); // иначе может начать работать в чужом connection'е
    }

    private void unlockRead() {
        unlockRead(false);
    }

    private void unlockRead(boolean dropActiveThread) {
        dropActiveThread(dropActiveThread);
        lock.readLock().unlock();
//        ServerLoggers.pausableLogStack("UNLOCKREAD " + this);
    }
    
    private OperationOwner writeOwner;

    private void lockWrite(OperationOwner owner) {
        lockWrite(owner, false);
    }
    private boolean tryLockWrite(OperationOwner owner) {
        return lockWrite(owner, true);
    }
    private boolean lockWrite(OperationOwner owner, boolean tryLock) {
        if(tryLock) {
            // a try comes from the connection balancing or restart, which go through the sessions they took a while
            // ago : one its owner has closed since then is not taken, rather than failed on (a session it locks before
            // the close goes through, or after it, it finds with no connection to move)
            if(isClosed())
                return false;
            boolean locked = lock.writeLock().tryLock();
            if(!locked)
                return false;
        } else {
            checkClosed();
//            ServerLoggers.pausableLogStack("LOCKWRITE TRY " + this);
            lock.writeLock().lock();
        }
//        ServerLoggers.pausableLogStack("LOCKWRITE GET " + this);

        setActiveThread(owner, lock.writeLock()); // the access check here also catches the nested transaction start (the outer transaction is another session's)
        writeOwner = owner;

        return true;
    }

    private void unlockWrite() {
        unlockWrite(false);
    }

    private void unlockWrite(boolean dropActiveThread) {
        writeOwner = null;

        dropActiveThread(dropActiveThread);
        lock.writeLock().unlock();
//        ServerLoggers.pausableLogStack("UNLOCKWRITE " + this);
    }
    
    private Integer prevIsolation;
    private long transStartTime;
    public int getSecondsFromTransactStart() {
        assert isInTransaction();
        return (int) ((System.currentTimeMillis() - transStartTime)/1000);
    }

    private boolean slaveTransaction;

    public void startFakeTransaction(DataAdapter.NeedServer needServer, OperationOwner owner) throws SQLException, SQLHandledException {
        lockWrite(owner);

        explicitNeedPrivate++;

        needBalancedPrivate(needServer);

        privateConnection.sql.setReadOnly(false);
    }

    public void endFakeTransaction(OperationOwner owner) throws SQLException {
        try {
            privateConnection.sql.setReadOnly(true);

            explicitNeedPrivate--;

            tryCommon(owner, false);
        } finally {
            unlockWrite();
        }
    }

    public void startTransaction(boolean serializable, DataAdapter.NeedExplicitServer needServer, OperationOwner owner) throws SQLException, SQLHandledException {
        startTransaction(serializable, needServer, owner, new HashMap<>(), false, 0, false);
    }

    public void startTransaction(boolean serializable, DataAdapter.NeedExplicitServer needServer, OperationOwner owner, Map<String, Integer> attemptCountMap, boolean useDeadLockPriority, long applyStartTime, boolean trueSerializable) throws SQLException, SQLHandledException {
        lockWrite(owner); // a nested start is a particular case of another session working in this one's transaction, and is rejected there (see OperationOwner.checkThreadSafeAccess) :
                          // the only two callers are DataSession (under its own owner) and DBManager.run (under an unknown one, and knowingly - it sets allowNestedTransaction around its block)

        startTransaction = System.currentTimeMillis();
        this.attemptCountMap = attemptCountMap;
        assert isInTransaction() || transactionTables.isEmpty();
        if(inTransaction == 0) {
            poolTables.startStamp = null; // before anything that can throw : a start that failed would otherwise leave its stamp behind, and it would keep rejecting slots for every later transaction
            try {
                if(Settings.get().isApplyVolatileStats())
                    pushVolatileStats(owner);

                transStartTime = System.currentTimeMillis();
                logTempTables = Settings.get().isLogTempTables();

                slaveTransaction = !needServer.isMaster();

                needBalancedPrivate(needServer);

                if(isExplainTemporaryTablesEnabled())
                    addTTLog("ST", owner);

                if(serializable) {
                    prevIsolation = privateConnection.sql.getTransactionIsolation();
                    privateConnection.sql.setTransactionIsolation(trueSerializable ? Connection.TRANSACTION_SERIALIZABLE : Connection.TRANSACTION_REPEATABLE_READ);
                    // this transaction keeps one snapshot for all of its statements, so a slot emptied after it started would still show it the previous owner's rows - and say nothing about it.
                    // Only a slot that was already free when the transaction started may be handed to it
                    poolTables.startStamp = adapter.tempTablePool.nextStamp();
                }
                setACID(privateConnection.sql, true, syntax);

                this.useDeadLockPriority = useDeadLockPriority;
                this.applyStartTime = applyStartTime;
            } catch (Throwable t) {
                unlockWrite();

                if(t instanceof SQLException)
                    handleAndPropagate((SQLException) t, "START TRANSACTION");
                else
                    throw Throwables.propagate(t);
            }
        }
        inTransaction++;
        if(inTransaction == 1) // the nested levels are the same session, it is already registered
            threadTransactions.get().add(this);
    }

    public void handleAndPropagate(SQLException e, String message) throws SQLException, SQLHandledException {
        throw ExceptionUtils.propagate(handle(e, message, privateConnection), SQLException.class, SQLHandledException.class);
    }

    private void endTransaction(final OperationOwner owner) throws SQLException {
        Result<Throwable> firstException = new Result<>();

        assert isInTransaction();
        runSuppressed(() -> {
            if(inTransaction == 1) {
                if(useDeadLockPriority) {
                    if(deadLockPriority != null)
                        setDeadLockPriority(privateConnection, owner, null);
                    useDeadLockPriority = false;
                }
                applyStartTime = 0;

                setACID(privateConnection.sql, false, syntax);
                if(prevIsolation != null) {
                    privateConnection.sql.setTransactionIsolation(prevIsolation);
                    prevIsolation = null;
                }
            }

            transactionCounter = null;
            transactionTables.clear();
            if(inTransaction == 1) { // a nested level ends without ending the transaction : its slots are still the outer one's, to publish at its commit or discard at its rollback
                poolTables.clear();
                transactionParked.clear();
                transactionRetaken.clear();
            }
            endTransactionSessionTablesCount();
            endTransactionDBTables();

            if(Settings.get().isApplyVolatileStats())
                popVolatileStats(owner);
        }, firstException);

        runSuppressed(() -> {
            inTransaction--;
            if(inTransaction == 0)
                threadTransactions.get().removeIf(sqlSession -> sqlSession == this); // by identity : List.remove(Object) would call equals, and MutableObject.equals is an assert (identity only contract)
        }, firstException);

        runSuppressed(() -> {
            if(inTransaction == 0)
                logTempTableTransaction();
        }, firstException);

        runSuppressed(() -> tryCommon(owner, true), firstException);

        runSuppressed(() -> { // in the suppressed sequence, so that the assertion (that throws under -ea) can not leave the session locked
            if(inTransaction == 0) { // only the outer end owns the problem : at a nested end it has to survive, so that the outer commit still fails on it (and the nested rollback does not reset it either - see rollbackTransaction)
                // the problem must not survive the transaction : rollback resets it, commit fails on it (see commitTransaction) - otherwise truncate() stays a silent no-op forever and every returned table goes back to the pool dirty
                ServerLoggers.assertLog(problemInTransaction == null, "TRANSACTION PROBLEM SHOULD NOT SURVIVE THE TRANSACTION : " + problemInTransaction);
                problemInTransaction = null;
            }
        }, firstException);

        startTransaction = null;
        attemptCountMap = new HashMap<>();
        unlockWrite();

        finishExceptions(firstException);
    }

    public void rollbackTransaction() throws SQLException {
        rollbackTransaction(OperationOwner.unknown);
    }
    public void rollbackTransaction(final OperationOwner owner) throws SQLException {
        Result<Throwable> firstException = new Result<>();

        if(inTransaction == 1) { // транзакция заканчивается
            // every name is compensated in its own suppressed step : the transaction created them one by one, and a failure on one of them (a stale name removed twice, a broken registry)
            // used to abort the whole compensation - the remaining names then stayed in the pool with no physical table behind them, and the counter was not restored either
            if(transactionCounter!=null) {
                runSuppressed(() -> {
                    // в зависимости от политики или локальный пул (для сессии) или глобальный пул
                    int transTablesCount = privateConnection.temporary.getCounter() - transactionCounter;
                    if(transactionTables.size() != transTablesCount)
                        ServerLoggers.assertLog(false, "CONSEQUENT TRANSACTION TABLES : COUNT " + transTablesCount + " " + transactionCounter + " " + transactionTables);
                }, firstException);

                for(String transactionTable : transactionTables)
                    runSuppressed(() -> {
                        //                dropTemporaryTableFromDB(transactionTable);

//                            String transactionTable = privateConnection.temporary.getTableName(i+transactionCounter);

//                            returnUsed(transactionTable, sessionTablesMap);
                        WeakReference<TableOwner> tableOwner = sessionTablesMap.remove(transactionTable);
                        try {
                            if(isExplainTemporaryTablesEnabled())
                                addTTLog("TRANSRET", transactionTable, tableOwner == null ? null : tableOwner.get(), owner);
                        } finally { // the accounting must be dropped even if the logging above fails : the counter is rewound anyway, and the name would be handed out again with no physical table behind it
                            lastReturnedStamp.remove(transactionTable);
                            privateConnection.temporary.removeTable(transactionTable);
                        }
                    }, firstException);

                runSuppressed(() -> privateConnection.temporary.setCounter(transactionCounter), firstException);
            } else
                runSuppressed(() -> ServerLoggers.assertLog(transactionTables.size() == 0, "CONSEQUENT TRANSACTION TABLES"), firstException);

            // the slots that cannot survive this rollback : the ones this transaction created, whose table is gone with the create, and the ones parked for a publication that is not
            // going to happen, whose rows came back with the emptying and whose owner has let them go. What is left in either is not something this pool works out
            for(String poolTable : poolTables.discarded())
                runSuppressed(() -> {
                    sessionTablesMap.remove(poolTable);
                    // and its accounting with it : a parked slot keeps its rows counted until the commit hands it over, and the rollback that kills it here would otherwise leave this
                    // session counting the rows of a table it does not hold and that is about to be dropped - which is what decides when its connection is restarted and rebalanced
                    forgetPoolTableCount(poolTable);
                    adapter.tempTablePool.kill(poolTable);
                }, firstException);


            runSuppressed(this::rollbackTransactionSessionTablesCount, firstException);

            if(!(problemInTransaction == Problem.CLOSED))
                runSuppressed(() -> privateConnection.sql.rollback(), firstException);
            problemInTransaction = null;

            // AFTER the rollback : what it leaves empty goes back to the pool rather than out of it - the commit is not the only end a parked slot can have, and killing every one of them
            // would churn the pool exactly under the contention it is there to help. Before the rollback these tables still hold this transaction's rows.
            // Whether the rollback statement itself got through does not come into it. These slots were empty in the committed state when they were taken, so the only thing that could
            // leave rows in one is a COMMIT of this transaction - and there is no ending here that commits, including the ones where the connection is gone and the server ends the
            // transaction on its own
            for(String poolTable : poolTables.released())
                runSuppressed(() -> {
                    forgetPoolTableCount(poolTable);
                    adapter.tempTablePool.release(poolTable);
                }, firstException);
        }

        if(isExplainTemporaryTablesEnabled())
            addTTLog("RBACK", owner);

        runSuppressed(() -> endTransaction(owner), firstException);

        finishExceptions(firstException);
    }

    public void checkSessionTableMap(SessionTable table, Object owner) {
        assert sessionTablesMap.get(table.getName()).get() == owner;
    }

    public void commitTransaction() throws SQLException, SQLHandledException {
        commitTransaction(OperationOwner.unknown, () -> {});
    }
    public void commitTransaction(OperationOwner owner, SQLRunnable afterCommit) throws SQLException, SQLHandledException {
        if(inTransaction == 1) {
            try {
                // PostgreSQL silently converts COMMIT of an aborted transaction into ROLLBACK (without throwing), so a "successful" commit here would be a silent data loss
                // (and the temp tables created in the transaction would be physically dropped with their registries still filled) - fail explicitly, the caller goes through its regular rollback path
                if(problemInTransaction != null)
                    throw new SQLException("COMMIT OF AN ABORTED TRANSACTION (PROBLEM : " + problemInTransaction + ")");

                privateConnection.sql.commit();
            } catch (SQLException e) {
                handleAndPropagate(e, "COMMIT TRANSACTION");
            }

            commitTransactionDBTables();

            // the emptyings of this transaction are final now, so the names it gave back are free for anybody. The ones it took and did not give back stay with their owners.
            // Both sets are emptied in the same breath : anything after the commit can still throw, and the caller then goes through its rollback path - which would discard names another
            // session may already be using
            List<String> publish = poolTables.publish();
            for(String returnedPoolTable : publish) {
                forgetPoolTableCount(returnedPoolTable);
                adapter.tempTablePool.release(returnedPoolTable);
            }
            // the same breath for the connection's own : what this transaction handed on is committed now, and a restoration that came after this point would be taking a table from an owner
            // whose rows are no longer going anywhere. Anything below can still throw and send the caller through its rollback, so the fact has to be gone before it can
            transactionParked.clear();
            transactionRetaken.clear();
        }
        if(!slaveTransaction)
            lsnProvider.updateLSN(connectionPool.getMasterLSN(privateConnection.sql)); // assert that it is write locked

        afterCommit.run();

        if(isExplainTemporaryTablesEnabled())
            addTTLog("CMT", owner);

        endTransaction(owner);
    }

    public void ensureTable(StoredTable table) throws SQLException {
        ExConnection connection = getConnection();
        try {
            DatabaseMetaData metaData = connection.sql.getMetaData();
            ResultSet tables = metaData.getTables(null, null, syntax.getMetaName(table.getName()), new String[]{"TABLE"});
            if (!tables.next()) {
                createTable(table, table.keys, false);
                for (PropertyField property : table.properties)
                    addColumn(table, property, false);
            }
        } finally {
            returnConnection(connection, OperationOwner.unknown);
        }
    }

    private DBManager.IndexData<ImOrderMap<Field, Boolean>> getExtraIndexes(ImOrderSet<KeyField> keys) {
        List<ImOrderMap<Field, Boolean>> indexes = new ArrayList<>();
        for(int i=1;i<keys.size();i++)
            indexes.add(BaseUtils.<ImOrderSet<Field>>immutableCast(keys).subOrder(i, keys.size()).toOrderMap(true));
        return new DBManager.IndexData<>(indexes, new IndexOptions(true, DEFAULT, null));
    }

    public void addExtraIndexes(StoredTable table, ImOrderSet<KeyField> keys, boolean ifNotExists) throws SQLException {
        DBManager.IndexData<ImOrderMap<Field, Boolean>> extraIndexes = getExtraIndexes(keys);
        for(ImOrderMap<Field, Boolean> fields : extraIndexes.fields)
            addIndex(table, fields, extraIndexes.options, ifNotExists);
    }

    public void checkExtraIndexes(StoredTable table, ImOrderSet<KeyField> keys) throws SQLException, SQLHandledException {
        DBManager.IndexData<ImOrderMap<Field, Boolean>> extraIndexes = getExtraIndexes(keys);
        for(ImOrderMap<Field, Boolean> fields : extraIndexes.fields)
            checkDefaultIndex(table, fields, extraIndexes.options);
    }

    private String getConstraintName(String table) {
        return syntax.getConstraintName("PK_" + table);
    }

    private static String getConstraintDeclare(String table, ImOrderSet<KeyField> keys, SQLSyntax syntax) {
        String keyString = keys.toString(Field.nameGetter(syntax), ",");
        // "CONSTRAINT " + getConstraintName(table) + " "
        return "PRIMARY KEY " + syntax.getClustered() + " (" + keyString + ")";
    }

    public static ImSet<ImOrderSet<Field>> getKeyIndexes(final ImOrderSet<KeyField> keys) {
        return SetFact.toOrderExclSet(keys.size(), i -> BaseUtils.<ImOrderSet<Field>>immutableCast(keys).subOrder(i, keys.size())).getSet();
    }

    public void createTable(StoredTable table, ImOrderSet<KeyField> keys, boolean ifNotExists) throws SQLException {
        MStaticExecuteEnvironment env = StaticExecuteEnvironmentImpl.mEnv();

        if (keys.size() == 0)
            keys = SetFact.singletonOrder(KeyField.dumb);
        String createString = keys.toString(this.getDeclare(env), ",");
        createString = createString + "," + getConstraintDeclare(table.getName(), keys, syntax);

//        System.out.println("CREATE TABLE "+Table.Name+" ("+CreateString+")");
        executeDDL("CREATE TABLE " + (ifNotExists ? "IF NOT EXISTS " : "")  + table.getName(syntax) + " (" + createString + ")", env.finish());
        addExtraIndexes(table, keys, ifNotExists);
    }

    public void renameTable(StoredTable table, String newTableName) throws SQLException {
        executeDDL("ALTER TABLE " + table.getName(syntax) + " RENAME TO " + syntax.getTableName(newTableName));
    }

    public void dropTable(StoredTable table, boolean ifExists) throws SQLException {
        executeDDL("DROP TABLE " + (ifExists ? "IF EXISTS " : "" )+ table.getName(syntax));
    }

    static String getIndexName(StoredTable table, String dbName, ImOrderMap<String, Boolean> fields, SQLSyntax syntax) {
        return getIndexName(table, fields, dbName, null, false, false, syntax);
    }

    public String getIndexName(StoredTable table, DBManager.IndexData<Field> index) {
        return getIndexName(table, syntax, index.options.dbName, getOrderFields(table.keys, index.options, SetFact.fromJavaOrderSet(index.fields)), index.options.type.suffix());
    }
    
    public String getOldIndexName(StoredTable table, DBManager.IndexData<String> index) {
        ImOrderMap<String, Boolean> orderFields = getOrderFields(table.keys, SetFact.fromJavaOrderSet(index.fields), index.options);
        return getIndexName(table, orderFields, index.options.dbName, index.options.type.suffix(), false, false, syntax);
    }
    
    static String getIndexName(StoredTable table, SQLSyntax syntax, String dbName, ImOrderMap<Field, Boolean> fields, String suffix) {
        return getIndexName(table, syntax, dbName, fields, suffix, false, false);
    }

    static String getIndexName(StoredTable table, SQLSyntax syntax, String dbName, ImOrderMap<Field, Boolean> fields, String suffix, boolean suffixInTheEnd, boolean old) {
        return getIndexName(table, fields.mapOrderKeys(Field.nameGetter()), dbName, suffix, suffixInTheEnd, old, syntax);
    }

    static String getIndexName(StoredTable table, ImOrderMap<String, Boolean> fields, String dbName, String suffix, boolean suffixInTheEnd, boolean old, SQLSyntax syntax) {
        if(dbName != null)
            return dbName;
        if (suffixInTheEnd) {
            return syntax.getIndexName(fields.keyOrderSet().toString("_") + "_idx" + (syntax.isIndexNameLocal() ? "" : "_" + table.getName())) + suffix;
        } else if (old) { // old style before 2015
            return syntax.getIndexName((syntax.isIndexNameLocal() ? "" : table.getName() + "_") + fields.keyOrderSet().toString("_") + "_idx");
        } else { // new style
            return syntax.getIndexName(fields.keyOrderSet().toString("_") + nvl(suffix, "") + "_idx" + (syntax.isIndexNameLocal() ? "" : "_" + table.getName()));
        }
    }

    private ImOrderMap<String, Boolean> getOrderFields(ImOrderSet<KeyField> keyFields, ImOrderSet<String> fields, IndexOptions indexOptions) {
        ImOrderMap<String, Boolean> result = fields.toOrderMap(false);
        if(indexOptions.order && indexOptions.type.isDefault())
            result = result.addOrderExcl(keyFields.mapOrderSetValues(Field.nameGetter()).toOrderMap(true));
        return result;
    }

    private ImOrderMap<Field, Boolean> getOrderFields(ImOrderSet<KeyField> keyFields, IndexOptions indexOptions, ImOrderSet<Field> fields) {
        ImOrderMap<Field, Boolean> result = fields.mapOrderValues((Field value) -> value instanceof KeyField);
        if(indexOptions.order && indexOptions.type.isDefault())
            result = result.addOrderExcl(keyFields.toOrderMap(true));
        return result;
    }

    public void checkIndex(StoredTable table, ImOrderSet<KeyField> keyFields, ImOrderSet<Field> fields, IndexOptions indexOptions) throws SQLException, SQLHandledException {
        ImOrderMap<Field, Boolean> fieldsMap = getOrderFields(keyFields, indexOptions, fields);
        if (indexOptions.type.isDefault()) {
            checkDefaultIndex(table, fieldsMap, indexOptions);
        } else if (indexOptions.type.isLike()) {
            checkLikeIndex(table, fieldsMap, indexOptions);
        } else if (indexOptions.type.isMatch()) {
            checkMatchIndex(table, fieldsMap, indexOptions);
        }
    }

    private void checkLikeIndex(StoredTable table, ImOrderMap<Field, Boolean> fields, IndexOptions indexOptions) throws SQLException, SQLHandledException {
        String newIndexName = getIndexName(table, syntax, indexOptions.dbName, fields, LIKE.suffix(), false, false);
        if (!indexExists(newIndexName)) {
            //deprecated old index name with _like in the end  (can be removed after checkIndices)
            String oldIndexName = getIndexName(table, syntax, indexOptions.dbName, fields, LIKE.suffix(), true, false);
            if (indexExists(oldIndexName)) {
                renameIndex(oldIndexName, newIndexName);
            } else {
                createLikeIndex(table, fields, indexOptions.dbName, getColumns(fields, indexOptions), logger, true);
            }
        }
    }

    private void checkMatchIndex(StoredTable table, ImOrderMap<Field, Boolean> fields, IndexOptions indexOptions) throws SQLException, SQLHandledException {
        String newIndexName = getIndexName(table, syntax, indexOptions.dbName, fields, MATCH.suffix(), false, false);
        if (!indexExists(newIndexName)) {
            //deprecated old index name with _match in the end  (can be removed after checkIndices)
            String oldIndexName = getIndexName(table, syntax, indexOptions.dbName, fields, MATCH.suffix(), true, false);
            if (indexExists(oldIndexName)) {
                renameIndex(oldIndexName, newIndexName);
            } else {
                createMatchIndex(table, fields, indexOptions.dbName, getColumns(fields, indexOptions), indexOptions, logger, true);
            }
        }
    }

    private void checkDefaultIndex(StoredTable table, ImOrderMap<Field, Boolean> fields, IndexOptions indexOptions) throws SQLException, SQLHandledException {
        String newIndexName = getIndexName(table, syntax, indexOptions.dbName, fields, null, false, false);
        if (!indexExists(newIndexName)) {
            //deprecated old index name with idx in the end (before 2015)  (can be removed after checkIndices)
            String veryOldIndexName = getIndexName(table, syntax, indexOptions.dbName, fields, null, false, true);
            if (indexExists(veryOldIndexName)) {
                renameIndex(veryOldIndexName, newIndexName);
            } else {
                createDefaultIndex(table, fields, indexOptions.dbName, getColumns(fields, indexOptions), logger, true);
            }
        }
    }

    private boolean indexExists(String indexName) throws SQLException, SQLHandledException {
        String queryString = "SELECT indexname FROM pg_indexes WHERE indexname = " + syntax.getStringLiteral(indexName) + " AND schemaname = 'public'";

        ImRevMap<String, String> propertyNames = MapFact.singletonRev("indexname", "indexname");
        ImMap<String, Reader<?>> propertyReaders = MapFact.singleton("indexname", StringClass.instance);

        ImOrderMap<ImMap<String, Object>, ImMap<String, Object>> rs = executeSelect(queryString, OperationOwner.unknown,
                StaticExecuteEnvironmentImpl.EMPTY, MapFact.EMPTY(),0,
                MapFact.EMPTYREV(), MapFact.EMPTY(), propertyNames, propertyReaders);

        for (ImMap<String, ?> rsValue : rs.values()) {
            if (indexName.equals(rsValue.get("indexname"))) {
                return true;
            }
        }
        return false;
    }

    public void addConstraint(StoredTable table) {
        try {
            if (!table.keys.isEmpty())
                executeDDL("DO $$ BEGIN ALTER TABLE " + table.getName() + " ADD " + getConstraintDeclare(table.getName(), table.keys, syntax) +
                        "; EXCEPTION WHEN others THEN /* ignore duplicates */ END; $$;");
        } catch (Exception e) {
            logger.error(e);
        }
    }

    public void addIndex(StoredTable table, ImOrderSet<KeyField> keyFields, ImOrderSet<Field> fields, IndexOptions indexOptions, boolean ifNotExists) throws SQLException {
        addIndex(table, getOrderFields(keyFields, indexOptions, fields), indexOptions, ifNotExists);
    }

    public void addIndex(StoredTable table, ImOrderMap<Field, Boolean> fields, IndexOptions indexOptions, boolean ifNotExists) throws SQLException {
        String columns = getColumns(fields, indexOptions);
        if (indexOptions.type.isDefault()) {
            createDefaultIndex(table, fields, indexOptions.dbName, columns, null, ifNotExists);
        } else if (indexOptions.type.isLike()) {
            checkIndexFieldTypes(fields);
            createLikeIndex(table, fields, indexOptions.dbName, columns, null, ifNotExists);
        } else if (indexOptions.type.isMatch()) {
            checkIndexFieldTypes(fields);
            if (fields.size() == 1 && fields.singleKey().type instanceof TSVectorClass) {
                createMatchIndexForTsVector(table, indexOptions.dbName, fields, columns, indexOptions, null, ifNotExists);
            } else {
                createMatchIndex(table, fields, indexOptions.dbName, columns, indexOptions, null, ifNotExists);
            }
        }
    }
    
    private void checkIndexFieldTypes(ImOrderMap<Field, Boolean> fields) {
        for(Field field : fields.keys()) {
            if(field.type instanceof StringFileBasedClass) {
                throw new UnsupportedOperationException("Indexes for JSON / JSONTEXT / XML properties are not supported");
            }
        }
    }

    private String getColumns(ImOrderMap<Field, Boolean> fields, IndexOptions indexOptions) {
        return fields.toString((key, value) -> {
            assert value || !(key instanceof KeyField);
            return key.getName(syntax) + (indexOptions.type.isDefault() ? (" " + syntax.getOrderDirection(false, value)) : "");
        }, ",");
    }

    private void createLikeIndex(StoredTable table, ImOrderMap<Field, Boolean> fields, String dbName, String columns, Logger logger, boolean ifNotExists) throws SQLException {
        if (DataAdapter.hasTrgmExtension()) {
            createIndex(table, getIndexName(table, syntax, dbName, fields, LIKE.suffix()),
                    " USING GIN (" + columns + " gin_trgm_ops)", logger, ifNotExists);
        }
    }

    private void createMatchIndex(StoredTable table, ImOrderMap<Field, Boolean> fields, String dbName, String columns, IndexOptions indexOptions, Logger logger, boolean ifNotExists) throws SQLException {
        if(DataAdapter.hasTrgmExtension()) {
            createIndex(table, getIndexName(table, syntax, dbName, fields, MATCH.suffix()),
                    " USING GIN (to_tsvector(" + (indexOptions.language != null ? (syntax.getStringLiteral(indexOptions.language) + ", ") : "") + columns + "))", logger, ifNotExists);
        }
    }

    private void createMatchIndexForTsVector(StoredTable table, String dbName, ImOrderMap<Field, Boolean> fields, String columns, IndexOptions indexOptions, Logger logger, boolean ifNotExists) throws SQLException {
        createIndex(table, getIndexName(table, syntax, dbName, fields, MATCH.suffix()),
                " USING GIN (" + columns + ")", logger, ifNotExists);
    }

    private void createDefaultIndex(StoredTable table, ImOrderMap<Field, Boolean> fields, String dbName, String columns, Logger logger, boolean ifNotExists) throws SQLException {
        createIndex(table, getIndexName(table, syntax, dbName, fields, null), " (" + columns + ")", logger, ifNotExists);
    }

    private void createIndex(StoredTable table, String nameIndex, String columnsPostfix, Logger logger, boolean ifNotExists) throws SQLException {
        long start = System.currentTimeMillis();
        if (logger != null) {
            logger.info(String.format("Adding index started: %s", nameIndex));
        }
        executeDDL("CREATE INDEX " + (ifNotExists ? "IF NOT EXISTS " : "") + nameIndex + " ON " + table.getName(syntax) + columnsPostfix);
        if (logger != null) {
            logger.info(String.format("Adding index: %s, %sms", nameIndex, System.currentTimeMillis() - start));
        }
    }

    public void dropIndex(StoredTable table, ImOrderSet<KeyField> keyFields, ImOrderSet<String> fields, IndexOptions indexOptions, boolean ifExists) throws SQLException {
        if (indexOptions.type.isDefault()) {
            dropDefaultIndex(table, keyFields, fields, indexOptions, ifExists);
        } else if (indexOptions.type.isLike()) {
            dropLikeIndex(table, keyFields, fields, indexOptions);
        } else if (indexOptions.type.isMatch()) {
            dropMatchIndex(table, keyFields, fields, indexOptions);
        }
    }

    public void dropLikeIndex(StoredTable table, ImOrderSet<KeyField> keyFields, ImOrderSet<String> fields, IndexOptions indexOptions) throws SQLException {
        if (DataAdapter.hasTrgmExtension()) {
            ImOrderMap<String, Boolean> orderFields = getOrderFields(keyFields, fields, indexOptions);
            //ifExists true for both, because we don't know which of indexes exists
            dropIndex(table, getIndexName(table, orderFields, indexOptions.dbName, LIKE.suffix(), false, false, syntax), true);
            //deprecated old index name with _like in the end (can be removed after checkIndices)
            dropIndex(table, getIndexName(table, orderFields, indexOptions.dbName, LIKE.suffix(), true, false, syntax), true);
        }
    }

    public void dropMatchIndex(StoredTable table, ImOrderSet<KeyField> keyFields, ImOrderSet<String> fields, IndexOptions indexOptions) throws SQLException {
        if (DataAdapter.hasTrgmExtension()) {
            ImOrderMap<String, Boolean> orderFields = getOrderFields(keyFields, fields, indexOptions);
            //ifExists true for both, because we don't know which of indexes exists
            dropIndex(table, getIndexName(table, orderFields, indexOptions.dbName, MATCH.suffix(), false, false, syntax), true);
            //deprecated old index name with _match in the end  (can be removed after checkIndices)
            dropIndex(table, getIndexName(table, orderFields, indexOptions.dbName, MATCH.suffix(), true, false, syntax), true);
        }
    }

    public void dropDefaultIndex(StoredTable table, ImOrderSet<KeyField> keyFields, ImOrderSet<String> fields, IndexOptions indexOptions, boolean ifExists) throws SQLException {
        //ifExists true for both, because we don't know which of indexes exists
        ImOrderMap<String, Boolean> orderFields = getOrderFields(keyFields, fields, indexOptions);
        if (!ifExists)
            dropIndex(table, getIndexName(table, orderFields, indexOptions.dbName, null, false, true, syntax), true);
        //deprecated old index name with idx in the end (before 2015)  (can be removed after checkIndices)
        dropIndex(table, getIndexName(table, orderFields, indexOptions.dbName, null, false, false, syntax), true);
    }

    public void dropIndex(StoredTable table, String indexName, boolean ifExists) throws SQLException {
        executeDDL("DROP INDEX " + (ifExists ? "IF EXISTS " : "") + indexName + (syntax.isIndexNameLocal() ? " ON " + table.getName(syntax) : ""));
    }

    public void renameIndex(StoredTable table, ImOrderSet<KeyField> keyFields, ImOrderSet<String> oldFields, ImOrderSet<String> newFields, IndexOptions oldOptions, IndexOptions newOptions, boolean ifExists) throws SQLException {
        String oldIndexNameSuffix = (oldOptions.type == DEFAULT ? null : oldOptions.type.suffix());
        String newIndexNameSuffix = (newOptions.type == DEFAULT ? null : newOptions.type.suffix());
        String oldIndexName = getIndexName(table, getOrderFields(keyFields, oldFields, oldOptions), oldOptions.dbName, oldIndexNameSuffix, false, false, syntax);
        String newIndexName = getIndexName(table, getOrderFields(keyFields, newFields, newOptions), newOptions.dbName, newIndexNameSuffix, false, false, syntax);
        logger.info("Renaming index from " + oldIndexName + " to " + newIndexName);
        executeDDL("ALTER INDEX " + (ifExists ? "IF EXISTS " : "" ) + oldIndexName + " RENAME TO " + newIndexName);
    }

    public void renameIndex(String oldIndexName, String newIndexName) throws SQLException {
        logger.info("Renaming index from " + oldIndexName + " to " + newIndexName);
        executeDDL("ALTER INDEX " + oldIndexName + " RENAME TO " + newIndexName);
    }

/*    public void addKeyColumns(String table, Map<KeyField, Object> fields, List<KeyField> keys) throws SQLException {
        if(fields.isEmpty())
            return;

        logger.info("Идет добавление ключа " + table + "." + fields + "... ");

        String constraintName = getConstraintName(table);
        String tableName = syntax.getSessionTableName(table);
        String addCommand = ""; String dropDefaultCommand = "";
        for(Map.Entry<KeyField, Object> field : fields.entrySet()) {
            addCommand = addCommand + "ADD COLUMN " + field.getKey().getDeclare(syntax) + " DEFAULT " + field.getKey().type.getString(field.getValue(), syntax) + ",";
            dropDefaultCommand = (dropDefaultCommand.length()==0?"":dropDefaultCommand + ",") + " ALTER COLUMN " + field.getKey().name + " DROP DEFAULT";
        }

        executeDerived("ALTER TABLE " + tableName + " " + addCommand + " ADD " + getConstraintDeclare(table, keys) +
                (keys.size()==fields.size()?"":", DROP CONSTRAINT " + constraintName));
        executeDerived("ALTER TABLE " + tableName + " " + dropDefaultCommand);

        logger.info(" Done");
    }

    public void addTemporaryColumn(String table, PropertyField field) throws SQLException {
        addColumn(table, field);
//        executeDerived("CREATE INDEX " + "idx_" + table + "_" + field.name + " ON " + table + " (" + field.name + ")"); //COLUMN
    }*/

    public void addColumn(StoredTable table, PropertyField field, boolean ifNotExists) throws SQLException {
        MStaticExecuteEnvironment env = StaticExecuteEnvironmentImpl.mEnv();
        executeDDL("ALTER TABLE " + table.getName(syntax) + " ADD " + (ifNotExists ? "IF NOT EXISTS " : "") + field.getDeclare(syntax, env), env.finish()); //COLUMN
    }

    public void dropColumn(String table, String field, boolean ifExists) throws SQLException {
        executeDDL("ALTER TABLE " + (ifExists ? "IF EXISTS " : "" ) + syntax.getTableName(table) + " DROP COLUMN " + (ifExists ? "IF EXISTS " : "" ) + syntax.getFieldName(field));
    }

    public void dropColumns(String table, List<String> fields) throws SQLException {
        executeDDL("ALTER TABLE " + syntax.getTableName(table) + " " + fields.stream().map(
                field -> "DROP COLUMN IF EXISTS " + syntax.getFieldName(field)).collect(Collectors.joining(", ")));
    }

    public void renameColumn(String table, String columnName, String newColumnName) throws SQLException {
        executeDDL(syntax.getRenameColumn(table, columnName, newColumnName));
    }

    public void modifyColumn(StoredTable table, Field field, Type oldType) throws SQLException {
        MStaticExecuteEnvironment env = StaticExecuteEnvironmentImpl.mEnv();
        executeDDL("ALTER TABLE " + table.getName(syntax) + " ALTER COLUMN " + field.getName(syntax) + " " + syntax.getTypeChange(oldType, field.type, field.getName(syntax), env));
    }

    public void modifyColumns(StoredTable table, Map<Field, Type> fieldTypeMap) throws SQLException {
        MStaticExecuteEnvironment env = StaticExecuteEnvironmentImpl.mEnv();
        String ddl = "";
        for(Map.Entry<Field, Type> entry : fieldTypeMap.entrySet()) {
            Field field = entry.getKey();
            Type oldType = entry.getValue();
            ddl += (ddl.isEmpty() ? "" : ",") + " ALTER COLUMN " + field.getName(syntax) + " " + syntax.getTypeChange(oldType, field.type, field.getName(syntax), env);
        }
        executeDDL("ALTER TABLE " + table + " " + ddl);
    }

    public boolean columnExists(StoredTable table, Field field) throws SQLException, SQLHandledException {
        return (Integer) executeSelect("SELECT CASE WHEN EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema = 'public' AND table_name ILIKE " + syntax.getStringLiteral(table.getName(syntax)) + " AND column_name ILIKE " + syntax.getStringLiteral(field.getName(syntax)) + ") THEN 1 ELSE 0 END AS cnt", OperationOwner.unknown, StaticExecuteEnvironmentImpl.EMPTY, MapFact.EMPTY(), 0,
                MapFact.singletonRev("cnt", "cnt"), MapFact.singleton("cnt", IntegerClass.instance),
                MapFact.<String, String>EMPTYREV(), MapFact.EMPTY()).singleKey().singleValue() == 1;
    }

    public void packTable(StoredTable table, OperationOwner owner, TableOwner tableOwner) throws SQLException {
        checkTableOwner(table, tableOwner);
        
        String dropWhere = table.properties.toString(value -> value.getName(syntax) + " IS NULL", " AND ");
        executeDML("DELETE FROM " + table.getName(syntax) + (dropWhere.length() == 0 ? "" : " WHERE " + dropWhere), owner, tableOwner, register(table, tableOwner, TableChange.DELETE));
    }

    private final Map<String, WeakReference<TableOwner>> sessionTablesMap = MapFact.mAddRemoveMap(); // все использования assertLock
    public final Map<String, String> sessionDebugInfo = MapFact.mAddRemoveMap(); // все использования assertLock
    private final Map<String, Long> lastReturnedStamp = MapFact.mAddRemoveMap(); // все использования assertLock

    private int totalSessionTablesCount; // lockRead
    // по большому счету от sessionTablesCount можно отказаться (правда TRUNCATE не возвращает количество записей)
    private final Map<String, Integer> sessionTablesCount = MapFact.mAddRemoveMap(); // lockRead

    public int getSessionTablesCountAll(boolean lockedWrite) throws SQLException { // assertLock
        ServerLoggers.assertLog(!lockedWrite || (!Settings.get().isCheckSessionCount() || calcSessionTablesCountAll() == totalSessionTablesCount), "TABLE COUNT ON SQL AND APP SERVER SHOULD MATCH"); // если не lockedwrite то может отличаться количество, так как может пройти изменение, но не делаться registerChange
        return totalSessionTablesCount;
    }

    private int calcSessionTablesCountAll() throws SQLException {
        int result = 0;
        for(Map.Entry<String, Integer> tableEntry : sessionTablesCount.entrySet()) {
            assert tableEntry.getValue().equals(getSessionCount(tableEntry.getKey(), OperationOwner.unknown));
            result += tableEntry.getValue();
        }
        return result;
    }

    //
//    public static void addUsed(String table, TableOwner owner, Map<String, WeakReference<TableOwner>> sessionTablesMap, Map<String, String> sessionTablesStackGot) {
//        fdfd
//    }
//
//    public static void returnUsed(String table, Map<String, WeakReference<TableOwner>> sessionTablesMap, Map<String, String> sessionTablesStackGot) {
//        fdfd
//    }
//
//    private final Map<String, String> sessionTablesStackGot = MapFact.mAddRemoveMap();
//    private final Map<String, String> sessionTablesStackReturned = MapFact.mAddRemoveMap();
//
    // need to check classes after
    public SessionTable createTemporaryTable(ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, Long count, ImMap<KeyField, Long> distinctKeys, ImMap<PropertyField, PropStat> statProps, FillTemporaryTable fill, Pair<ClassWhere<KeyField>, ImMap<PropertyField, ClassWhere<Field>>> queryClasses, TableOwner owner, OperationOwner opOwner) throws SQLException, SQLHandledException {
        Result<Long> actual = new Result<>();
        String temporaryTable = getTemporaryTable(keys, properties, fill, count, actual, owner, opOwner);
        return new SessionTable(temporaryTable, keys, properties, queryClasses.first, queryClasses.second, actual.result, distinctKeys, statProps).checkClasses(this, null, SessionTable.nonead, opOwner);
    }

    private final Set<String> transactionTables = SetFact.mAddRemoveSet();
    // the same two facts the pool keeps for its slots (PoolTables.parked and retaken), for the tables of the connection's own pool : what this transaction gave back, and what it gave back and
    // then handed on to another owner. Nothing else needs them - a local table needs no parking, its next owner sits on the same connection and sees the emptying as its own - but the rollback
    // restoration below asks the same question of both kinds, and this is where the answer for this kind lives
    private final Set<String> transactionParked = SetFact.mAddRemoveSet();
    private final Set<String> transactionRetaken = SetFact.mAddRemoveSet();
    // what this transaction owes the node pool, in one place because the four move in lockstep : they are cleared together at the end of the outer transaction, and a rollback has to walk all
    // three sets. Kept apart from each other because the give-back asks a different question of each
    private class PoolTables {
        // taken from the free set by this transaction : it was empty in the committed state when it was taken, so everything in it is this transaction's own and a rollback leaves it empty
        private final Set<String> mine = SetFact.mAddRemoveSet();
        // a slot a rollback leaves unusable : this transaction created it, so the create goes with the rollback and there is no table behind the name any more
        private final Set<String> created = SetFact.mAddRemoveSet();
        // parked and then handed out again inside this transaction : a rollback brings back whatever the FIRST owner had in it, so it is no good to the second one either - but unlike a created
        // name there is a table behind it, and it is the first owner's. That is the difference the restoration below reads
        private final Set<String> retaken = SetFact.mAddRemoveSet();
        // given back and not published yet : the pool gets them at the commit
        private final Set<String> parked = SetFact.mAddRemoveSet();
        // where this transaction sits in the pool's order of emptyings, for a snapshot based one : it may only take a slot that was already free when it started
        private Long startStamp;

        private void took(String table, boolean create) {
            (create ? created : mine).add(table);
        }
        private void park(String table) {
            parked.add(table);
        }
        // a name this transaction parked, of that shape, handed out again. It is no longer parked and not simply the new owner's either : its emptiness is this transaction's own DELETE, and a
        // rollback would hand its new owner back whatever the previous one left in it
        private String takeBack(TemporaryTableStruct struct) {
            for(String table : parked)
                if(struct.equals(adapter.tempTablePool.getStruct(table))) { // null for a name the pool no longer owns, which is no shape at all and matches nothing
                    parked.remove(table);
                    retaken.add(table);
                    return table;
                }
            return null;
        }
        // the same, undoing a return rather than serving a new request : the slot goes back to the owner it came from, and that owner WANTS what a rollback restores in it, so this one is not
        // discarded
        // a restoration finding the slot parked again takes it back whole : it may well be in retaken as well - handed on by this transaction and given back by whoever got
        // it - and that hand-on is undone with the transaction, its rows along with it (the rollback restores them). Left in retaken, the slot the owner just got back would
        // be thrown away by discarded, with the owner still holding it. Only a restoration says so : the speculative undo (see rollReturnTemporaryTable) takes the slot back
        // into a transaction that goes on, and the record that it was handed on is exactly what the real rollback of that transaction will need
        private boolean takeBackParked(String table, boolean restoring) {
            if(!parked.remove(table))
                return false;

            if(restoring)
                retaken.remove(table);
            return true;
        }
        // the same for a name this transaction had already handed on to somebody else : the rollback restoration is asking for a slot it parked, and the owner that took it in between is being
        // thrown away by the very rollback that is asking. What the rollback leaves in the table is the FIRST owner's rows - its own emptying and the second owner's writes go together - so
        // giving the name back is not a favour, it is the only reading of the table that will be true. It leaves the transaction's books entirely : the slot is the session's again, exactly as
        // it was before the transaction touched it, so the rollback must neither discard it nor give it to the pool
        private boolean takeBackRetaken(String table) {
            if(!retaken.remove(table))
                return false;

            // the one it was handed to may have given it back again before the rollback, and then the name is in the parked set as well. That return is being undone by the same rollback, so it
            // has to go too : left there it would put the name among what the rollback discards, and the owner this method has just given it to would lose it
            parked.remove(table);
            mine.remove(table);
            return true;
        }
        // what a rollback discards. Not the slots this transaction took from the free set and still holds : those were empty in the committed state when they were taken (see the stamp rule
        // in the pool), so the rollback undoes this transaction's rows and leaves the table exactly as it was handed over - present, empty, and still this owner's. That is what happens to a
        // table of the connection's own pool that was REUSED inside a transaction, since only the ones created there go into transactionTables
        private Set<String> discarded() {
            Set<String> discarded = new HashSet<>(created);
            for(String table : retaken)
                // handed on by this transaction and not taken back by a restoration : with the retaker still holding it the map still names that retaker, and only a discard
                // takes that entry down. Given back by the retaker it is parked, and if it was also taken EMPTY from the pool by this transaction it is empty again after the
                // rollback and nobody's - that one goes back to the pool with the rest of its kind (see released) rather than being burned
                if(!(mine.contains(table) && parked.contains(table)))
                    discarded.add(table);
            for(String table : parked)
                if(!mine.contains(table)) // the rest are empty after the rollback and go back to the pool, see released
                    discarded.add(table);
            return discarded;
        }
        // parked slots this transaction had taken from the free set : the rollback undoes its rows and its emptying alike, and what is left is the empty table it was given. They are the ones
        // a failed transaction would otherwise burn - a slot given back inside one is given back for good, and killing every one of them churns the pool exactly under contention
        private Set<String> released() {
            Set<String> released = new HashSet<>(parked);
            released.retainAll(mine);
            return released;
        }
        // the names the commit hands to the pool, taken and forgotten in one step : anything after the commit can still throw and send the caller through the rollback, which would then
        // discard names another session already holds
        private List<String> publish() {
            List<String> publish = new ArrayList<>(parked);
            clear();
            return publish;
        }
        private void clear() {
            mine.clear();
            created.clear();
            retaken.clear();
            parked.clear();
            startStamp = null;
        }
    }
    private final PoolTables poolTables = new PoolTables();
    private Integer transactionCounter = null;

    // the dead rows a table carries belong to the pool it will go back to : the connection's for a local temporary table, the node's for a pooled one
    private void addDeadRows(String table, long rows) {
        if(GlobalTempTablePool.isPoolName(table))
            adapter.tempTablePool.addDeadRows(table, rows);
        else
            privateConnection.temporary.addDeadRows(table, rows);
    }
    private long getDeadRows(String table) {
        return GlobalTempTablePool.isPoolName(table) ? adapter.tempTablePool.getDeadRows(table) : privateConnection.temporary.getDeadRows(table);
    }
    private void resetStorage(String table) {
        if(GlobalTempTablePool.isPoolName(table))
            adapter.tempTablePool.resetStorage(table);
        else
            privateConnection.temporary.resetStorage(table);
    }
    private long getAnalyzedRows(String table) {
        return GlobalTempTablePool.isPoolName(table) ? adapter.tempTablePool.getAnalyzedRows(table) : privateConnection.temporary.getAnalyzedRows(table);
    }
    private long getAnalyzedDeadRows(String table) {
        return GlobalTempTablePool.isPoolName(table) ? adapter.tempTablePool.getAnalyzedDeadRows(table) : privateConnection.temporary.getAnalyzedDeadRows(table);
    }
    private void setAnalyzedRows(String table, long rows, long dead) {
        if(GlobalTempTablePool.isPoolName(table))
            adapter.tempTablePool.setAnalyzedRows(table, rows, dead);
        else
            privateConnection.temporary.setAnalyzedRows(table, rows, dead);
    }
    // what makes a table interchangeable with another, from whichever pool the name came : null for a name its pool no longer owns, which is what a migration reads as nothing to move
    private TemporaryTableStruct getStruct(String table) {
        return GlobalTempTablePool.isPoolName(table) ? adapter.tempTablePool.getStruct(table) : privateConnection.temporary.getStruct(table);
    }
    private Integer transactionTotalSessionTablesCount = null;
    private final Map<String, Integer> transactionSessionTablesCount = MapFact.mAddRemoveMap();
    private void registerTransactionChange(String table) {
        if(isInTransaction()) {
            if (!transactionSessionTablesCount.containsKey(table))
                transactionSessionTablesCount.put(table, sessionTablesCount.get(table));
            if (transactionTotalSessionTablesCount == null)
                transactionTotalSessionTablesCount = totalSessionTablesCount;
        }
    }
    // what a slot has to leave behind when it goes back to the pool : the emptying registered a DELETE, which subtracts the rows but deliberately keeps a zero entry behind (see
    // registerSessionChange) - and the table is about to belong to another session, whose rows this one would then find in a table it still thinks it accounts for. The entry goes without
    // registering a change, the total was already corrected. And the saved count goes too : anything still to come in this transaction can throw and send the caller through the rollback,
    // which would otherwise restore the accounting of a table this session no longer has
    private void forgetPoolTableCount(String table) {
        sessionTablesCount.remove(table);
        forgetTransactionCount(table);
    }

    // the transaction saved this table's count to put it back on a rollback (see registerTransactionChange); null instead of the value makes that rollback drop the entry, the way it does for
    // a table the transaction itself created, and the saved total is corrected by the same rows
    private void forgetTransactionCount(String table) {
        Integer rollbackCount = transactionSessionTablesCount.put(table, null);
        if(rollbackCount != null)
            transactionTotalSessionTablesCount -= rollbackCount;
    }

    private void endTransactionSessionTablesCount() { // assert lockWrite
        transactionSessionTablesCount.clear();
        transactionTotalSessionTablesCount = null;
    }

    private final List<Runnable> transactionDBChanges = ListFact.mAddRemoveList();
    private void commitTransactionDBTables() {
        for(Runnable transactionDBChange : transactionDBChanges)
            transactionDBChange.run();
    }
    private void endTransactionDBTables() { // assert lockWrite
        transactionDBChanges.clear();
    }

    private void rollbackTransactionSessionTablesCount() { // assert lockWrite
        for(Map.Entry<String, Integer> tableCount : transactionSessionTablesCount.entrySet()) {
            if(tableCount.getValue() == null) {
                sessionTablesCount.remove(tableCount.getKey());
//                fifoTC.add("REMOVE " + getCurrentTimeStamp() + " " + tableCount.getKey() + " " + this + " " + ExecutionStackAspect.getExStackTrace());
            } else {
                sessionTablesCount.put(tableCount.getKey(), tableCount.getValue());
//                fifoTC.add("PUT " + getCurrentTimeStamp() + " " + tableCount.getKey() + " " + tableCount.getValue() + " " + this + " " + ExecutionStackAspect.getExStackTrace());
            }
        }
        if(transactionTotalSessionTablesCount != null)
            totalSessionTablesCount = transactionTotalSessionTablesCount;
    }

    public enum TempTableOperation { CREATE, TRUNCATE, DELETE, VACUUM, DROP, ANALYZE, HIT, MISS }
    private final int[] tempTableOperations = new int[TempTableOperation.values().length]; // what the CURRENT transaction did, see logTempTable
    private int tempTablePeak; // the most tables it held at once
    // latched at the outer start of the transaction : the setting can be switched while one runs, and a summary that counts only the second half of a transaction is worse than none
    private boolean logTempTables;

    // the callers ask before building what they would log : with the setting off this has to cost a field read
    public boolean logTempTables() {
        return isInTransaction() ? logTempTables : Settings.get().isLogTempTables();
    }

    // one line per operation on a session table plus one summary per transaction (Settings.logTempTables). The operations inside a transaction are the ones that cost : on postgres a
    // TRUNCATE, a CREATE and a DROP take a lock that is held until the commit and suppresses the fast path of the lock manager cluster-wide while it is - and how many of them one
    // transaction takes is what no other log shows
    public void logTempTable(TempTableOperation operation, String table, String detail) {
        boolean inTransaction = isInTransaction();
        if(!(inTransaction ? logTempTables : Settings.get().isLogTempTables()))
            return;

        if(inTransaction) {
            tempTableOperations[operation.ordinal()]++;
            tempTablePeak = Math.max(tempTablePeak, sessionTablesMap.size());
        }

        ServerLoggers.tempTableLogger.info(operation + " " + table + (inTransaction ? " IN TRANSACTION" : "") + (detail != null ? " " + detail : "") + " : " + this);
    }

    private void logTempTableTransaction() {
        if(!logTempTables) // nothing was counted either, the counting rides on the same latch
            return;

        StringBuilder summary = new StringBuilder();
        for(TempTableOperation operation : TempTableOperation.values()) {
            int count = tempTableOperations[operation.ordinal()];
            tempTableOperations[operation.ordinal()] = 0;
            if(count > 0)
                summary.append(' ').append(operation).append('=').append(count);
        }

        if(summary.length() > 0) // the duration says whether those locks were held for a moment or for a minute, the peak how many of them at once
            ServerLoggers.tempTableLogger.info("TRANSACTION" + summary + " peak=" + tempTablePeak + " ms=" + (System.currentTimeMillis() - transStartTime) + " : " + this);
        tempTablePeak = 0;
    }

    // this log belongs to the connection's own inventory, and a session holding only slots of the node pool has no connection of its own to write it to
    public void addTTLog(String log, OperationOwner owner) {
        if(privateConnection != null)
            privateConnection.temporary.addLog(log, null, owner);
    }
    public void addTTLog(String log, String table, TableOwner owner, OperationOwner opOwner) {
        if(privateConnection != null)
            privateConnection.temporary.addLog(log + " " + owner, table, opOwner);
    }
    public void addTTDSLog(String log, OperationOwner opOwner) {
//        privateConnection.temporary.addFifo()
    }

    // a slot of the node-wide pool, or null to go on with an ordinary temporary table. What is left here is what the TRANSACTION knows - which of its own returns it may take back, and what a
    // rollback would then owe the pool; the rest is the pool's own and lives there, the way the connection's own pool answers for its own tables
    private String getGlobalPoolTable(TemporaryTableStruct struct, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, TableOwner owner, OperationOwner opOwner) throws SQLException {
        GlobalTempTablePool pool = adapter.tempTablePool;
        if(!Settings.get().isUseGlobalTempTablePool() || !syntax.supportsGlobalSessionTables() || !pool.ensureReady())
            return null; // before the take-back below : a name pulled out of the parked set for a pool that then refuses to serve would be owed to nobody

        // first what this transaction gave back itself : it sees its own emptying, so no stamp applies and nobody else could have taken it
        String takenBack = poolTables.takeBack(struct);

        Result<Boolean> created = new Result<>();
        String table = pool.getTable(this, privateConnection.sql, struct, keys, properties, sessionTablesMap, sessionDebugInfo, takenBack, poolTables.startStamp, created, owner, opOwner);

        // a rollback undoes the create of a minted slot and the emptying of a reused one alike, so the two are told apart : the name can never be handed out again, the table is left empty.
        // A taken back one is in neither set, takeBack having already said what a rollback does with it; and outside a transaction there is nothing to undo and nothing to remember - which
        // would only have the NEXT transaction's rollback act on a slot it never touched
        if(table != null && takenBack == null && isInTransaction())
            poolTables.took(table, created.result);

        return table;
    }

    // the pool creates through the session, as the connection's own pool does : the DDL is the session's business, the table is the pool's
    public void createGlobalSessionTable(String name, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, OperationOwner owner) throws SQLException {
        createTable(name, keys, properties, owner, true);
    }

    public String getTemporaryTable(ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, FillTemporaryTable fill, Long count, Result<Long> actual, TableOwner owner, OperationOwner opOwner) throws SQLException, SQLHandledException {
        lockRead(opOwner);
        String table;
        // the connection has to survive this whole method : a slot of the node pool is no longer a reason to keep it (see tryCommon), and the CREATE below carries NOREADONLY, whose
        // popNoReadOnly ends in lockTryCommon - which would hand the connection back while the fill still needs it
        boolean heldPrivate = false;
        try {
            temporaryTablesLock.lock();
            Result<Boolean> isNew = new Result<>();

            try {
                needPrivate();
                explicitNeedPrivate++;
                heldPrivate = true;

                removeUnusedTemporaryTables(false, opOwner);

                // в зависимости от политики или локальный пул (для сессии) или глобальный пул
                // the shape is worked out by the caller, not by the pool : it is the question "which table will do", and the answer does not belong to any one pool of them
                TemporaryTableStruct struct = new TemporaryTableStruct(keys, properties);
                table = getGlobalPoolTable(struct, keys, properties, owner, opOwner);
                boolean fromGlobalPool = table != null;
                if(!fromGlobalPool)
                    table = privateConnection.temporary.getTable(this, struct, keys, properties, sessionTablesMap, sessionDebugInfo, isNew, owner, opOwner); //, sessionTablesStackGot

                registerSessionChange(table, owner, -1, TableChange.ADD);
                // what a transaction has to remember about a table of the connection's own pool, and the two cases are the whole of it : one it CREATED here, which its rollback drops, and one it
                // was handed from what it had given back, which a rollback restoration may still be owed. The pool records the second of its own slots where it hands them out (PoolTables.takeBack)
                if(isInTransaction() && !fromGlobalPool) {
                    if(isNew.result) { // пометим как transaction
                        if(transactionCounter==null)
                            transactionCounter = privateConnection.temporary.getCounter() - 1;
                        transactionTables.add(table);
                    } else if(transactionParked.remove(table)) // this is the only place that will know this transaction is what put the name in another owner's hands
                        transactionRetaken.add(table);
                }
            } finally {
                temporaryTablesLock.unlock();
            }
            if(isExplainTemporaryTablesEnabled())
                addTTLog("GET", table, owner, opOwner);
            try {
                privateConnection.temporary.fillData(this, fill, count, actual, table, opOwner);
            } catch (Throwable t) {
                returnTemporaryTable(table, owner, opOwner, true, null); // вернем таблицу, если не смогли ее заполнить, truncate при timeoutе потому как в остальных случаях и так должна быть пустая (строго говоря с timeout'ом это тоже перестраховка)
                // "truncate" changed from "t instanceof lsfusion.server.data.sql.exception.SQLTimeoutException || fill.canBeNotEmptyIfFailed()" to "true",
                // because if you run out of disk space for temporary tables, there is a large file lying on the disk, which blocks further work with temporary tables
                try { ServerLoggers.assertLog(problemInTransaction != null || (!Settings.get().isCheckSessionCount() || getSessionCount(table, opOwner) == 0), "TEMPORARY TABLE AFTER FILL NOT EMPTY"); } catch (Throwable i) { ServerLoggers.sqlSuppLog(i); }
                throw ExceptionUtils.propagate(t, SQLException.class, SQLHandledException.class);
            }
        } finally {
            try {
                if(heldPrivate)
                    lockTryCommon(opOwner);
            } finally {
                unlockRead(); // its own bracket : a failure giving the connection back must not leave the session read locked for good
            }
        }

        return table;
    }

    public static String getCurrentTimeStamp() {
        SimpleDateFormat sdfDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");//dd/MM/yyyy
        Date now = new Date();
        return sdfDate.format(now);
    }
    
    // a name left in the pool is handed out again, and rows left in the count make every later check of it disagree with the database - so both have to go
    // the accounting is dropped only when it is still there : the statement registers its change no matter how it ended (afterStatementExecute registers it without looking at the exception),
    // so a failed TRUNCATE has already taken the count entry out, and registering the removal a second time would just assert TABLE WAS REMOVED BEFORE - which under assertions would throw
    // right here, leaving the name in the pool, exactly what this method exists to prevent. The entry does survive the DELETE FROM form of the truncate (see truncate) : that one registers a
    // row change rather than a removal, so the entry stays behind and only the removal here takes it out
    private void forgetTableAccounting(String table, TableOwner tableOwner, boolean vanished) {
        assertLock();

        if(sessionTablesCount.containsKey(table))
            registerSessionChange(table, tableOwner, -1, TableChange.REMOVE);

        // only for a table that is physically gone : any other failure (a timeout, a cancel) keeps the saved count, since the table survives the rollback WITH its rows - and it survives even
        // when the DROP that follows this call went through, since a DROP inside a transaction is rolled back with it
        if(vanished && isInTransaction())
            forgetTransactionCount(table);
    }

    private void removeTemporaryTableFromPool(String table, TableOwner tableOwner, boolean vanished) {
        forgetTableAccounting(table, tableOwner, vanished);

        lastReturnedStamp.remove(table);
        // the caller drops the table itself when there is anything left to drop, exactly as for a table of the connection's own pool
        if(GlobalTempTablePool.isPoolName(table))
            adapter.tempTablePool.kill(table);
        else
            privateConnection.temporary.removeTable(table);
    }

    // the relation the error is ABOUT, from the SERVER's primary message : the exception's own message carries the detail, the hint and the failing query, and those name the live tables too.
    // The identifier is matched by its quotes rather than by the "relation" keyword, because the keyword is translated on a server with a localized lc_messages while the quoted identifier is
    // not - the keyword match made the whole eviction a silent no-op on such an installation
    // but the same 42P01 also reports a table that DOES exist and is merely out of scope ("missing FROM-clause entry for table", "invalid reference to FROM-clause entry") - which the keyword
    // match used to rule out by accident. Those come from one server routine, and the routine name is not translated either
    private String getNotExistingTable(SQLException e) {
        if(!(e instanceof PSQLException))
            return null;

        ServerErrorMessage serverMessage = ((PSQLException) e).getServerErrorMessage();
        if(serverMessage == null || "errorMissingRTE".equals(serverMessage.getRoutine())) // no structured message : there is no locale independent way to tell which relation it is about
            return null;

        String message = serverMessage.getMessage();
        if(message == null)
            return null;

        // postgres quotes the relation the way the statement spelt it, schema and all - so a slot comes back as the very string everything here keys on, and no rebuilding is needed
        Matcher matcher = Pattern.compile("\"(lsfpool\\.n\\d+_t_\\d+|t_\\d+)\"").matcher(message);
        return matcher.find() ? matcher.group(1) : null;
    }
    // the pool believes the name is still there, so it hands it out again - and every reuse fails the same way : inside a transaction the return can not notice, because truncate is a silent
    // no-op while the problem flag is set (see truncate), a reused name never enters transactionTables so the rollback compensation does not free it, and lastReturnedStamp is refreshed on
    // every such return so the periodic cleaner does not either - the error is the only place that knows the table is gone
    // only the POOL side is taken away : the owner keeps its registration and returns the table its usual way (its accounting goes there, as always), it just will not be handed out again
    private void evictNotExistingTable(String table, ExConnection connection) {
        if(GlobalTempTablePool.isPoolName(table)) { // what a missing relation of its own means is the pool's to decide
            adapter.tempTablePool.notExists(table);
            return;
        }

        temporaryTablesLock.lock(); // the lock that serializes the issuing (lockRead -> temporaryTablesLock, as in returnTemporaryTable)
        try {
            // the pool belongs to the CONNECTION the statement ran on, which is not always this session's private one : on a common connection the name would otherwise stay in the pool and
            // travel to the next session with it (returnConnection follows right after this)
            if(connection == null || connection.temporary.getStruct(table) == null) // not that pool's name, or taken out already
                return;

            handLogger.warn("TEMPORARY TABLE " + table + " NO LONGER EXISTS, TAKEN OUT OF THE POOL, DEBUG INFO : " + sessionDebugInfo.get(table));
            connection.temporary.removeTable(table);
        } finally { // no physical drop : the table does not exist, and in an aborted transaction the drop would fail with 25P02 anyway
            temporaryTablesLock.unlock();
        }
    }

    private void removeUnusedTemporaryTables(boolean force, OperationOwner opOwner) throws SQLException {
        if(isInTransaction()) // потому как truncate сможет rollback'ся
            return;

        assertLock();
        for (Iterator<Map.Entry<String, WeakReference<TableOwner>>> iterator = sessionTablesMap.entrySet().iterator(); iterator.hasNext();) {
            Map.Entry<String, WeakReference<TableOwner>> entry = iterator.next();
            TableOwner tableOwner = entry.getValue().get();
            if (force || tableOwner == null) {
                // a slot of the node pool is never reclaimed on the strength of a weak reference : that its owner became unreachable says nothing about whether its statements have finished,
                // and the slot would go to another session rather than back to this connection. It is discarded instead - the name is out of the pool for good and its table is dropped with
                // the other killed ones, so what is lost is the slot, not the storage
                if(GlobalTempTablePool.isPoolName(entry.getKey())) {
                    logger.info("DISCARDING AN UNUSED POOL TABLE : " + entry.getKey() + ", DEBUG INFO : " + sessionDebugInfo.get(entry.getKey()));
                    removeTemporaryTableFromPool(entry.getKey(), tableOwner == null ? TableOwner.none : tableOwner, false);
                    iterator.remove();
                    continue;
                }

//                    dropTemporaryTableFromDB(entry.getKey());
                if(isExplainTemporaryTablesEnabled())
                    addTTLog("RU " + force, entry.getKey(), tableOwner == null ? TableOwner.none : tableOwner, opOwner);
                lastReturnedStamp.put(entry.getKey(), System.currentTimeMillis());
                try {
                    truncateSession(entry.getKey(), opOwner, null, (tableOwner == null ? TableOwner.none : tableOwner));
                    logger.info("REMOVE UNUSED TEMP TABLE : " + entry.getKey() + ", DEBUG INFO : " + sessionDebugInfo.get(entry.getKey())); // потом надо будет больше инфы по owner'у добавить, в основном keysTable из-за pendingCleaners
                } catch (SQLException e) {
                    if(!syntax.isTableDoesNotExist(e))
                        throw e;

                    // the physical table is gone, so there is nothing to clean and nothing to drop - the name has to leave the pool, which is what the truncate failure means everywhere else too (see returnTemporaryTable) :
                    // otherwise this entry fails here forever, and with it EVERY getTemporaryTable, tryCommon and close of this session, since they all come through here
                    ServerLoggers.sqlSuppLog(new SQLException("UNUSED TEMPORARY TABLE " + entry.getKey() + " NO LONGER EXISTS, DROPPED FROM THE POOL", e));
                    removeTemporaryTableFromPool(entry.getKey(), tableOwner == null ? TableOwner.none : tableOwner, true);
                }
                iterator.remove();
            }
        }
    }

//    private final Map<String, String> lastOwner = new HashMap<String, String>();

    public void returnTemporaryTable(final SessionTable table, TableOwner owner, final OperationOwner opOwner, long count) throws SQLException {
        lockedReturnTemporaryTable(table.getName(), owner, opOwner, count);
    }

    public void lockedReturnTemporaryTable(String name, TableOwner owner, OperationOwner opOwner, long count) throws SQLException {
        lockRead(opOwner);

        try {
            returnTemporaryTable(name, owner, opOwner, true, count);
        } finally {
            unlockRead();
        }
    }

    @Override
    public OperationOwner getDefaultCloseOwner() {
        return OperationOwner.unknown;
    }

    public void returnTemporaryTable(final String table, final TableOwner owner, final OperationOwner opOwner, boolean truncate, Long count) throws SQLException {
        temporaryTablesLock.lock();

        try {
            // validation BEFORE any destructive work : a stale / duplicate return (an async close racing the owner, a second drop of the same usage) used to physically truncate a table
            // that could already be reissued to another owner and to remove that owner's registration - silent data corruption; the old owner check ran only AFTER the truncate and only logged
            if(owner != TableOwner.debug) {
                WeakReference<TableOwner> wCurrentOwner = sessionTablesMap.get(table);
                TableOwner currentOwner = wCurrentOwner != null ? wCurrentOwner.get() : null;
                if(wCurrentOwner == null || currentOwner != owner) {
                    handLogger.warn("RETURN OF A NOT OWNED TABLE, SKIPPED : " + table + ", RETURNING : " + owner + ", CURRENT : " + (wCurrentOwner == null ? "NOT REGISTERED" : currentOwner) + ", DEBUG INFO : " + sessionDebugInfo.get(table) + '\n' + ExecutionStackAspect.getExStackTrace());
                    return;
                }
            }

            Result<Throwable> firstException = new Result<>();
            if(isExplainTemporaryTablesEnabled())
                addTTLog("RETURN " + truncate, table, owner, opOwner);
            if(!GlobalTempTablePool.isPoolName(table)) // read only by the idle cleaner, which walks the connection's own tables
                lastReturnedStamp.put(table, System.currentTimeMillis());
            if(truncate) {
                // in an aborted transaction the emptying is a deliberate no-op (see truncate), so the table keeps its rows - and with nothing to keep the name out of the pool it would be
                // handed to the next owner as if it were empty. A slot of the node pool has a moment coming where that is decided properly : the rollback gives back the ones this
                // transaction took from the free set, which it leaves empty, and kills the rest. Only its accounting goes here, as it would for any give-back
                if(problemInTransaction != null)
                    runSuppressed(() -> {
                        if(GlobalTempTablePool.isPoolName(table))
                            forgetTableAccounting(table, owner, false);
                        else
                            removeTemporaryTableFromPool(table, owner, false);
                    }, firstException);
                else
                    runSuppressed(() -> truncateSession(table, opOwner, count, owner), firstException);
                // only a database failure says anything about the table : an assertion (assertLog throws under -ea, and the accounting asserts fire on a perfectly healthy table) or any other
                // throwable from this side would otherwise take a live table out of the pool and physically drop it
                if(firstException.result instanceof SQLException) {
                    boolean vanished = syntax.isTableDoesNotExist((SQLException) firstException.result);
                    runSuppressed(() -> removeTemporaryTableFromPool(table, owner, vanished), firstException);
                    if(!vanished) // there is nothing left to drop, and the DROP carries no IF EXISTS - it would only add a second failure to the first
                        runSuppressed(() -> dropTemporaryTableFromDB(table), firstException);
                }
            }
    
            sessionTablesMap.remove(table); // the registration and its owner were validated at the top, under the same temporaryTablesLock that serializes the issuing

            // inside a transaction the give-back is a fact of the transaction, and both kinds record it with their own keeper : the undo of this return will ask whichever of the two owns the
            // name, in exactly this order. The emptying above is this transaction's own and nobody else sees it, so a slot may not go to the pool until the commit; a table of the connection's
            // own pool has no such wait either way - its next owner sits on THAT connection and sees the emptying as its own - and outside a transaction it has nothing to record at all
            if(isInTransaction()) {
                if(GlobalTempTablePool.isPoolName(table)) {
                    // only a name the pool still owns : undoing a return (takeBackParked) reads membership of this set as proof that the slot is still ours, without asking the pool again
                    if(adapter.tempTablePool.getStruct(table) != null)
                        poolTables.park(table);
                } else
                    transactionParked.add(table);
            } else if(GlobalTempTablePool.isPoolName(table)) { // outside one the emptying is committed as it runs, so the slot goes back at once
                sessionTablesCount.remove(table); // and the entry an emptying with DELETE leaves behind goes with it, as at a commit (see forgetPoolTableCount) - there is no transaction to forget
                adapter.tempTablePool.release(table);
            }

            runSuppressed(() -> tryCommon(opOwner, true), firstException);

            finishExceptions(firstException);
        } finally { 
            temporaryTablesLock.unlock();
        }
    }
    
    public void rollReturnTemporaryTable(SessionTable table, TableOwner owner, OperationOwner opOwner, boolean assertNotExists) throws SQLException {
        lockRead(opOwner);
        try {
            temporaryTablesLock.lock();
            try {
                String tableName = table.getName();

                needPrivate();

                // the roll back is speculative : SessionTableUsage.aspectException rolls the drop of a table that, on most of its paths, was never returned at all (a timeout in modifyRecord,
                // in updateRecordsCount, in checkClasses - nothing gives the table back). Registering the ADD again would then reset its row count to zero WITHOUT taking those rows out of the
                // total (see registerSessionChange), so totalSessionTablesCount drifted up by the table's size on every handled exception - and it drives the connection restart and balance scores
                WeakReference<TableOwner> currentOwner = sessionTablesMap.get(tableName);
                if(currentOwner != null && currentOwner.get() == owner) { // still owned : it never left, there is nothing to roll back
                    if(assertNotExists) // rollData follows an actual drop, so unlike the speculative aspectException this is not expected there
                        ServerLoggers.assertLog(false, "ROLLBACK OF A TABLE THAT NEVER LEFT ITS OWNER : " + tableName + " " + owner);
                    return;
                }

                // the return is undone, so the slot goes back to this owner. Inside a transaction it was only parked, and taking it out of that set is the whole of it - publishing it at the
                // commit would put two owners on one table. Outside a transaction the return published it at once, so it has to be asked for : another session may already have it
                // the owner does not get it back : it must not go on holding a name that is now somebody else's, and failing loudly here is what stands between that and this owner writing
                // into another session's table
                // the name this transaction handed on to somebody else after this owner gave it back. Only a RESTORATION may take it from them (assertNotExists) : it is the rollback of the
                // transaction that made the hand-on, the owner it is taken from is being thrown away by that same rollback, and what the table will hold afterwards is this owner's - its own
                // emptying and the other's writes go together. The speculative undo is a different matter - there the transaction goes on and the second owner is alive and right to hold it,
                // so that one still fails loudly below.
                // The question is the same for both kinds and so is the answer; only where the fact is kept differs, and each kind is asked its own keeper
                boolean takenFromNext = assertNotExists && currentOwner != null
                        && (GlobalTempTablePool.isPoolName(tableName) ? poolTables.takeBackRetaken(tableName) : transactionRetaken.remove(tableName));

                if(GlobalTempTablePool.isPoolName(tableName) && !takenFromNext && !poolTables.takeBackParked(tableName, assertNotExists) && !adapter.tempTablePool.reclaim(tableName)) {
                    tryCommon(opOwner, false); // the connection above was taken for a slot this session is not getting back
                    // which of the two it is decides whether anything can be done about it, and the message is the only place that will say : a name the pool no longer owns was killed while
                    // this owner held it - there may be no table behind it at all - where one it still owns has simply been given to somebody else
                    throw new SQLException("GLOBAL TEMP TABLE POOL : " + tableName + " could not be taken back by " + owner
                            + (adapter.tempTablePool.getStruct(tableName) == null ? ", the pool does not own it any more - it was taken out while this owner held it" : ", it is no longer free - another owner has it"));
                }

                // the rows the one it was taken from put in there go with the rollback, so they go out of the totals here : registering the ADD below would otherwise reset the count for the
                // name without taking them out, and those totals drive the connection restart and balance scores.
                // TableOwner.none when the one it was taken from has been collected : its count entry is still there and still has to come out of the totals, and REMOVE only reads the owner to
                // say whose it was
                if(takenFromNext)
                    forgetTableAccounting(tableName, BaseUtils.nvl(currentOwner.get(), TableOwner.none), false);

                registerSessionChange(tableName, owner, -1, TableChange.ADD);

                WeakReference<TableOwner> value = new WeakReference<>(owner);
                if(isExplainTemporaryTablesEnabled())
                    addTTLog("RGET", tableName, owner, opOwner);
                WeakReference<TableOwner> prevOwner = sessionTablesMap.put(tableName, value);
                sessionDebugInfo.put(tableName, owner.getDebugInfo());

                if(assertNotExists) {
                    // assertion построен на том что между началом транзакции ее rollback'ом, все созданные таблицы в явную drop'ся, соответственно может нарушится если скажем открыта форма и не close'ута, или просто new IntegrationService идет
                    // в принципе он не настолько нужен, но для порядка пусть будет
                    // unless it was taken from the owner this transaction handed it on to, which is the one case where the name is legitimately somebody else's right up to here
                    ServerLoggers.assertLog(prevOwner == null || takenFromNext, "ROLLBACK TABLE SHOULD BE FREE");
                } else
                    ServerLoggers.assertLog(prevOwner == null || prevOwner.get() == owner, "ROLLBACK OWNERS SHOULD MATCH"); // вернул назад

            } finally {
                temporaryTablesLock.unlock();
            }
        } finally {
            unlockRead();
        }
    }

    // напрямую не используется, только через Pool

    private void dropTemporaryTableFromDB(String tableName) throws SQLException {
        Pair<String, StaticExecuteEnvironment> result = getDropDDL(tableName, syntax);
        executeDDL(result.first, result.second);
        logTempTable(TempTableOperation.DROP, tableName, null);
    }
    private static Pair<String, StaticExecuteEnvironment> getDropDDL(String name, SQLSyntax syntax) {
        return new Pair<>(syntax.getDropSessionTable(name), StaticExecuteEnvironmentImpl.NOREADONLY);
    }

    public static ImSet<ImOrderSet<Field>> getTemporaryIndexes(ImOrderSet<KeyField> keys, ImSet<PropertyField> properties) {
        return SetFact.singleton(BaseUtils.immutableCast(keys));
    }

    public void createTemporaryTable(String name, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, OperationOwner owner) throws SQLException {
        createTable(name, keys, properties, owner, false);
    }

    private void createTable(String name, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, OperationOwner owner, boolean global) throws SQLException {
        Pair<String, StaticExecuteEnvironment> result = getCreateDDL(name, keys, properties, syntax, global);
        executeDDL(result.first, result.second, owner);
        if(logTempTables())
            logTempTable(TempTableOperation.CREATE, name, "keys=" + keys.size() + " properties=" + properties.size() + (global ? " global" : ""));
    }

    private static Pair<String, StaticExecuteEnvironment> getCreateDDL(String name, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, SQLSyntax syntax) {
        return getCreateDDL(name, keys, properties, syntax, false);
    }

    private static Pair<String, StaticExecuteEnvironment> getCreateDDL(String name, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, SQLSyntax syntax, boolean global) {
        MStaticExecuteEnvironment mEnv = StaticExecuteEnvironmentImpl.mEnv();

        if(keys.size()==0)
            keys = SetFact.singletonOrder(KeyField.dumb);
        String createString = SetFact.addExclSet(keys.getSet(), properties).toString(SQLSession.getDeclare(syntax, mEnv), ",");
        createString = createString + "," + getConstraintDeclare(name, keys, syntax);
        mEnv.addNoReadOnly();
        String command = global ? syntax.getCreateGlobalSessionTable(name, createString, Settings.get().getGlobalTempTablePoolTablespace()) : syntax.getCreateSessionTable(name, createString);
        StaticExecuteEnvironment env = mEnv.finish();
        return new Pair<>(command, env);
    }

    // the one place the pool's name is resolved for the analysis, the way truncate does it for the emptying. It used to be resolved by one of the two callers and not by the other, and the
    // syntax could not tell the difference - on a syntax whose getSessionTableName is not the identity, the analysis after every fill named a table that does not exist
    private static Pair<String, StaticExecuteEnvironment> getAnalyzeSessionTableDDL(String table, SQLSyntax syntax) {
        return new Pair<>(syntax.getAnalyzeSessionTable(syntax.getSessionTableName(table)), StaticExecuteEnvironmentImpl.NOREADONLY);
    }

    // see SQLTemporaryPool.analyzedRows. Nothing recorded and an empty table analyzed are the same thing to a filled one : the planner has no row count of a filled table to go by. With
    // nothing recorded an empty fill is analyzed too : after a TRUNCATE the planner would take the table for ten pages (PostgreSQL 14+ trusts an ANALYZE of no rows instead), and an
    // ANALYZE of no rows writes no pg_statistic, so it takes no transaction id of its own - outside a transaction no catalog change for a logical decoder
    public void analyzeFilledSessionTable(String table, FillTemporaryTable fill, long rows, OperationOwner owner) throws SQLException, SQLHandledException {
        long last = getAnalyzedRows(table);
        long dead = getDeadRows(table);
        // the planner's estimate : the rows of that ANALYZE per its pages times the pages now, which grow with the rows and the dead ones alike. It never falls under the rows by a step
        // of their statistics - the dead rows only grow until the storage is reset -, so only its growth is checked
        if(Settings.get().isAnalyzeTempTablesOnStatChange() && last > 0 && (rows == 0 || !fill.refreshesStatistics()
                && TemporaryTableStruct.getDBStatistics(rows).equals(TemporaryTableStruct.getDBStatistics(last))
                && (double) last * (dead + rows) / (getAnalyzedDeadRows(table) + last) < (double) rows * Settings.get().getStatDegree()))
            return;

        analyzeSessionTable(table, owner);
        setAnalyzedRows(table, rows, dead);
    }

    public void analyzeSessionTable(String table, OperationOwner owner) throws SQLException, SQLHandledException {
//        (isInTransaction()? "" :"VACUUM ") + по идее не надо так как TRUNCATE делается
        Pair<String, StaticExecuteEnvironment> ddl = getAnalyzeSessionTableDDL(table, syntax);
        try {
            executeDDL(ddl.first, ddl.second, owner);
            logTempTable(TempTableOperation.ANALYZE, table, null);
        } catch (SQLException throwable) {
            handleAndPropagate(throwable, "ANALYZE SESSION TABLE");
        }
    }

    private int noReadOnly = 0;
    private final Object noReadOnlyLock = new Object();
    public void pushNoReadOnly() throws SQLException {
        lockRead(OperationOwner.unknown);

        try {
            lockNeedPrivate(); // released by popNoReadOnly : the connection must stay private, and the same one, between the two

            // getConnection raises explicitNeedPrivate of its own (and on a common connection it keeps temporaryTablesLock), and only returnConnection lets that go - without it the session
            // could never give its private connection back, and every INTERNAL <sql> or migration action left it pinned for good
            ExConnection connection = getConnection();
            try {
                pushNoReadOnly(connection.sql);
            } finally {
                returnConnection(connection, OperationOwner.unknown);
            }
        } finally {
            unlockRead();
        }
    }
    public void pushNoReadOnly(Connection connection) throws SQLException {
        synchronized (noReadOnlyLock) {
            if(inTransaction == 0 && noReadOnly++ == 0) {
                connection.setReadOnly(false);
            }
        }
    }
    public void popNoReadOnly() throws SQLException {
        lockRead(OperationOwner.unknown);
        try {
            ExConnection connection = getConnection();
            try {
                popNoReadOnly(connection.sql);
            } finally {
                returnConnection(connection, OperationOwner.unknown);
            }
        } finally {
            lockTryCommon(OperationOwner.unknown); // the lockNeedPrivate of pushNoReadOnly

            unlockRead();
        }
    }
    public void popNoReadOnly(Connection connection) throws SQLException {
        synchronized (noReadOnlyLock) {
            if(inTransaction == 0 && --noReadOnly == 0) {
                connection.setReadOnly(true);
            }
        }
    }

    private void assertConnectionLock() {
        ServerLoggers.assertLog(connectionLock.isWriteLocked(), "CONNECTION SHOULD BY LOCKED");
    }

    public boolean isDisabledNestLoop;
    public void setEnableNestLoop(ExConnection connection, OperationOwner owner, boolean on) throws SQLException {
        assertConnectionLock();
        assert syntax.supportsDisableNestedLoop();

        if(problemInTransaction != null) { // если возникла проблема в транзакции ругнется
            assert on;
            return;
        }

        isDisabledNestLoop = !on;
        Statement statement = createSingleStatement(connection.sql);
        try {
            statement.execute("SET enable_nestloop=" + (on ? "on" : "off"));
        } catch (SQLException e) {
            logger.error(statement.toString());
            throw e;
        } finally {
            statement.close();
        }
    }

    private boolean useDeadLockPriority;
    private long applyStartTime;
    private Long deadLockPriority;
    public void setDeadLockPriority(ExConnection connection, OperationOwner owner, Long deadLockPriority) throws SQLException {
        assert isInTransaction();
        assert useDeadLockPriority;

        if(problemInTransaction != null) { // если возникла проблема в транзакции ругнется
            assert deadLockPriority == null;
            return;
        }

        this.deadLockPriority = deadLockPriority;
        Statement statement = createSingleStatement(connection.sql);
        try {
            statement.execute(syntax.getDeadlockPriority(deadLockPriority));
        } catch (SQLException e) {
            logger.error(statement.toString());
            throw e;
        } finally {
            statement.close();
        }
    }

    private ThreadLocal<Integer> noQueryLimit = new ThreadLocal<>();

    public void pushNoQueryLimit() {
        Integer prevValue = noQueryLimit.get();
        noQueryLimit.set(prevValue == null ? 1 : prevValue + 1);
    }

    public void popNoQueryLimit() {
        Integer prevValue = noQueryLimit.get();
        noQueryLimit.set(prevValue.equals(1) ? null : prevValue - 1);
    }

    public boolean isNoQueryLimit() {
        return noQueryLimit.get() != null;
    }

    private ThreadLocal<Integer> volatileStats = new ThreadLocal<>();

    public boolean isVolatileStats() {
        return volatileStats.get() != null;
    }

    public void pushVolatileStats(OperationOwner owner) {
        Integer prevValue = volatileStats.get();
        volatileStats.set(prevValue == null ? 1 : prevValue + 1);
    }

    public void popVolatileStats(OperationOwner opOwner) {
        Integer prevValue = volatileStats.get();
        volatileStats.set(prevValue.equals(1) ? null : prevValue - 1);
    }

    private ThreadLocal<Integer> noHandled = new ThreadLocal<>();

    // если вообще нет обработки handled exception'ов
    public void pushNoHandled() {
        Integer prevValue = noHandled.get();
        noHandled.set(prevValue == null ? 1 : prevValue + 1);
    }
    
    public boolean isNoHandled() {
        return noHandled.get() != null;
    }
    
    public void popNoHandled() {
        Integer prevValue = noHandled.get();
        noHandled.set(prevValue.equals(1) ? null : prevValue - 1);
    }

    private ThreadLocal<Integer> noTransactTimeout = new ThreadLocal<>();

    public void pushNoTransactTimeout() {
        Integer prevValue = noTransactTimeout.get();
        noTransactTimeout.set(prevValue == null ? 1 : prevValue + 1);
    }

    public boolean isNoTransactTimeout() {
        return noTransactTimeout.get() != null;
    }

    public void popNoTransactTimeout() {
        Integer prevValue = noTransactTimeout.get();
        noTransactTimeout.set(prevValue.equals(1) ? null : prevValue - 1);
    }

    private Boolean forcedCancel = null; //true: interrupt, false: cancel

    public void setForcedCancel(boolean interrupt) {
        forcedCancel = interrupt;
    }

    public Boolean isForcedCancel() {
        if(forcedCancel != null) {
            boolean interrupt = forcedCancel;
            forcedCancel = null;
            return interrupt;
        }
        return null;
    }

    public void executeDDL(String DDL) throws SQLException {
        executeDDL(DDL, StaticExecuteEnvironmentImpl.EMPTY);
    }

    private void executeDDL(String DDL, OperationOwner owner) throws SQLException {
        executeDDL(DDL, StaticExecuteEnvironmentImpl.EMPTY, owner);
    }

    public void executeDDL(String DDL, StaticExecuteEnvironment env) throws SQLException {
        executeDDL(DDL, env, OperationOwner.unknown);
    }
    
    private void executeDDL(String DDL, StaticExecuteEnvironment env, OperationOwner owner) throws SQLException {
        executeDDL(DDL, env, owner, RegisterChange.VOID);
    }
    private void executeDDL(String DDL, StaticExecuteEnvironment env, OperationOwner owner, RegisterChange change) throws SQLException {
        lockRead(owner);

        Statement statement = null;
        ExConnection connection = null;

        Result<Throwable> firstException = new Result<>();
        try {
            connection = getConnection();

            env.before(this, connection, DDL, owner);

            lockConnection(owner);

            statement = createSingleStatement(connection.sql);

            statement.execute(DDL);

        } catch (Throwable e) {
            handleStatementException(e, statement, firstException);
        }
        
        afterStatementExecute(firstException, DDL, env, connection, statement, owner, change, -1);
    }

    private <OE, S extends DynamicExecEnvSnapshot<OE, S>> int executeDML(SQLExecute<OE, S> execute) throws SQLException, SQLHandledException {
        SQLDebugInfo debugInfo = execute.debugInfo;
        SQLDebugInfo prevDebugInfo = SQLDebugInfo.pushStack(debugInfo);
        try {
            return executeDML(execute.command, execute.owner, execute.tableOwner, execute.params, execute.queryExecEnv, execute.outerEnv, execute.pureTime, execute.transactTimeout, execute.registerChange);
        } finally {
            SQLDebugInfo.popStack(debugInfo, prevDebugInfo);
        }
    }

    private static Map<Long, Boolean> explainUserMode = MapFact.getGlobalConcurrentHashMap();
    private static Map<Long, Boolean> loggerDebugEnabled = MapFact.getGlobalConcurrentHashMap();
    private static Map<Long, Boolean> explainTemporaryTablesEnabled = MapFact.getGlobalConcurrentHashMap();
    private static Map<Long, Boolean> userVolatileStats = MapFact.getGlobalConcurrentHashMap();

    public static void setExplainAnalyzeMode(Long user, Boolean mode) {
        explainUserMode.put(user, mode != null && mode);
    }

    public static void setLoggerDebugEnabled(Long user, Boolean enabled) {
        loggerDebugEnabled.put(user, enabled != null && enabled);
    }
    
    public static void setExplainTemporaryTablesEnabled(Long user, Boolean enabled) {
        explainTemporaryTablesEnabled.put(user, enabled != null && enabled);
    }
    
    public static void setVolatileStats(Long user, Boolean enabled, OperationOwner owner) {
        userVolatileStats.put(user, enabled != null && enabled);
    }

    public boolean explainAnalyze() {
        Long currentUser = contextProvider.getCurrentUser();
        if(currentUser == null)
            return false;
        Boolean eam = explainUserMode.get(currentUser);
        return eam != null && eam;
    }

    public boolean isLoggerDebugEnabled() {
        Long currentUser = contextProvider.getCurrentUser();
        if(currentUser == null)
            return false;
        Boolean lde = loggerDebugEnabled.get(currentUser);
        return lde != null && lde;
    }
    
    public boolean isExplainTemporaryTablesEnabled() {
        Long currentUser = contextProvider.getCurrentUser();
        if(currentUser == null)
            return false;
        Boolean ett = explainTemporaryTablesEnabled.get(currentUser);
        return ett != null && ett;
    }
    
    public boolean getVolatileStats(Long user) {
        Boolean vs = userVolatileStats.get(user);
        return vs != null && vs;
    }

    private static long safeValueOf(String s) {
        long result = Long.MAX_VALUE;
        try {
            result = Long.valueOf(s);
        } catch (NumberFormatException e) {
        }
        return result;
    }
    
    // причины медленных запросов:
    // Postgres (но могут быть и другие)
    // 1. Неравномерная статистика:
    // а) разная статистика в зависимости от значений поля - например несколько огромных приходных инвойсов и много расходныех
    // б) большое количество NULL значений (скажем 0,999975) - например признак своей компании в множестве юрлиц, тогда становится очень большая дисперсия (то есть тогда либо не компания, и результат 0, или компания и результат большой 100к, при этом когда применяется selectivity он ессно round'ся и 0-100к превращается в 10, что неправильно в общем случае)  
    // Лечится только разнесением в разные таблицы / по разным классам (когда это возможно)
    // Postgres - иногда может быть большое время планирования, но пока проблема была локальная на других базах не повторялась
    public int executeExplain(PreparedStatement statement, boolean noAnalyze, boolean dml, Provider<String> fullText) throws SQLException {
        return executeExplain(statement, noAnalyze, dml, fullText, null, null);
    }

    // When capture is non-null the output lines are stored there instead of being logged immediately.
    // When compileCapture is non-null the compile debug info lines are stored there instead of being logged immediately.
    public int executeExplain(PreparedStatement statement, boolean noAnalyze, boolean dml, Provider<String> fullText, List<String> capture, List<String> compileCapture) throws SQLException {
        long l = System.currentTimeMillis();
        int minSpaces = Integer.MAX_VALUE;
        Integer rows = null;
        try (ResultSet result = statement.executeQuery()) {
            long actualTime = System.currentTimeMillis() - l;
            int thr = Settings.get().getExplainThreshold();
            int i = 0;
            String row = null;
            String prevRow = null;
            List<String> out = new ArrayList<>();
            while (result.next()) {
                prevRow = row;
                row = (String) result.getObject("QUERY PLAN");

                Pattern pt = Pattern.compile(" rows=((\\d)+)[ .]");
                Matcher matcher = pt.matcher(row);
                long est = 0;
                long act = -1;
                int m = 0;
                while (matcher.find()) {
                    if (m == 0)
                        est = safeValueOf(matcher.group(1));
                    if (m == 1) { // 2-е соответствие
                        act = safeValueOf(matcher.group(1));
                        break;
                    }
                    m++;
                }

                if (!noAnalyze && dml && i > 0 && act >= 0) { // первая запись почему-то всегда 0, минимальная табуляция (как правило первый или второго 
                    int sp=0; char ch;
                    for(;sp<row.length() && ((ch = row.charAt(sp))==' ' || ch=='\t');sp++);
                    if(sp < minSpaces && row.startsWith("->", sp)) {
                        rows = (int) act;
                        minSpaces = sp;
                    }
                }
                i++;

                Pattern tpt = Pattern.compile("actual time=(((\\d)+)[.]((\\d)+))[.][.](((\\d)+)[.]((\\d)+))");
                matcher = tpt.matcher(row);
                double rtime = 0.0; // never executed
                if (matcher.find()) {
                    rtime = Double.valueOf(matcher.group(6));
                }

                String mark = "";
                double diff = ((double) act) / ((double) est);
                if (act > 500) {
                    if (diff > 4)
                        mark += "G";
                    else if (diff < 0.25)
                        mark += "L";
                    if (rtime > thr * 10)
                        mark += "T";
                } else if (rtime > thr)
                    mark += "t";
                out.add(BaseUtils.padr(mark, 2) + row);
            }

            if (row != null) {
                Double rtime = getTime("Total runtime: (((\\d)+)[.]((\\d)+))", row);
                Double ptime = null;
                if (rtime == null) { // >= 9.4
                    rtime = getTime("Execution time: (((\\d)+)[.]((\\d)+))", row);
                    if (prevRow != null)
                        ptime = getTime("Planning time: (((\\d)+)[.]((\\d)+))", prevRow);
                }
                double ttime = BaseUtils.nullAdd(rtime, ptime);
                if (noAnalyze || thr == 0 || ttime >= thr) {
                    String statementInfo = statement.toString() + " timeout : " + getQueryTimeout() + " actual time : " + actualTime +
                                    '\n' + "LSF stack:" + BaseUtils.tab('\n' + ExecutionStackAspect.getStackString());
                    statementInfo += '\n' + "Params debug info: " + BaseUtils.tab('\n' + SQLDebugInfo.getSqlDebugInfo(this));
                    if (Settings.get().isExplainJavaStack())
                        statementInfo += '\n' + "Java stack: " + BaseUtils.tab('\n' + ExceptionUtils.getStackTrace());
                    if (capture != null) {
                        capture.add(statementInfo);
                        for (String outRow : out)
                            capture.add(outRow);
                        if (Settings.get().isExplainCompile())
                            SQLDebugInfo.outCompileDebugInfo("Full text : " + fullText.get() + '\n' + statementInfo, compileCapture);
                    } else {
                        explainLogger.info(statementInfo);
                        for (String outRow : out)
                            explainLogger.info(outRow); // output time so you can see which query is running (for very large queries)
                        if(Settings.get().isExplainCompile())
                            SQLDebugInfo.outCompileDebugInfo("Full text : " + fullText.get() + '\n' + statementInfo, null);
                    }
                } //else {
                //  explainLogger.info(rtime);
                //}
            }
        }

        if(rows==null)
            return 0;
//        if(rows==0) // INSERT'ы и UPDATE'ы почему-то всегда 0 лепят (хотя не всегда почему-то)
//            return 100;
        return rows;
    }

    private Double getTime(String ptString, String ptRow) {
        Pattern pt = Pattern.compile(ptString, Pattern.CASE_INSENSITIVE);
        Matcher matcher = pt.matcher(ptRow);
        Double rtime = null;
        if(matcher.find()) {
            rtime = Double.valueOf(matcher.group(1));
        }
        return rtime;
    }

    private enum Problem {
        EXCEPTION, CLOSED
    }
    private Problem problemInTransaction = null;

    private Throwable handle(Throwable t, String message, boolean isTransactTimeout, ExConnection connection, boolean errorPrivate, boolean forcedCancel, ThrowableWithStack interrupt) {
        if(!(t instanceof SQLException))
            return t;

        SQLException e = (SQLException)t;
        if(message == null)
            message = "PREPARING STATEMENT";

        if(isExplainTemporaryTablesEnabled()) {
            if(syntax.isTableDoesNotExist(e) && privateConnection != null) {
                Pattern pattern = Pattern.compile("relation\\s+\"([^\"]+)\"");
                Matcher matcher = pattern.matcher(e.getMessage());

                if (matcher.find())
                    privateConnection.temporary.outLog(matcher.group(1));
            }

            addTTLog("E", null);
        }

        boolean inTransaction = isInTransaction();
        if(inTransaction && syntax.hasTransactionSavepointProblem())
            problemInTransaction = Problem.EXCEPTION;

        SQLHandledException handled = null;
        boolean deadLock = false;
        if(syntax.isUpdateConflict(e) || (deadLock = syntax.isDeadLock(e))) {
            handled = new SQLConflictException(!deadLock);
            sqlConflictLogger.info((inTransaction ? "TRANSACTION " : "") + " " + handled.toString() + " " + message + (Settings.get().isLogConflictStack() ? ExecutionStackAspect.getExStackTrace() : ""));
        }

        // duplicate keys валится при :
        // ПОЛЬЗОВАТЕЛЬСКИЕ
        // неправильном неявном приведении типов (от широкого к узкому, DataClass.containsAll), проблемах с округлениями,
        //      в частности проблема с AS если есть GROUP BY f(a) широкий тип AS узкий тип, то тип выведется узкий, а в вычислении SQL округления не будет и при UNION / GROUP BY можно получить дублмкаты
        // недетерминированные ORDER функции (GROUP LAST и т.п.)
        // нецелостной базой (значения классов в базе не правильные)
        //      также при нарушении GROUP AGGR может возникать, так как GROUP AGGR тоже не детерминирован
        // неправильный вывод классов в таблицах (см. SessionTable.assertCheckClasses),
        // !!! также при нарушении checkSessionCount (тестится fifo.add логом)
        //еще может быть ситуация при материализации подзапросов, если она выполняется не в транзакции (скорее всего в длинных запросах)
        //      что одни и те же ключи появляются в двух подзапросах и при объединении дублируются
        if(syntax.isUniqueViolation(e))
            handled = new SQLUniqueViolationException(false);

        String reason = syntax.getRetryWithReason(e);
        if(reason != null)
            handled = new SQLRetryException(reason);

        if(syntax.isTimeout(e)) {
            if (forcedCancel && interrupt != null)
                return ThreadUtils.getThreadInterrupt(interrupt);

            handled = new lsfusion.server.data.sql.exception.SQLTimeoutException(isTransactTimeout, forcedCancel);
        }

        if(syntax.isConnectionClosed(e)) {
            handled = new SQLClosedException(connection.sql, inTransaction, e, errorPrivate);
            if(inTransaction) // just like EXCEPTION above : outside a transaction nothing resets the problem (the reset points are the level-1 rollback and the outer transaction end), so it would stay set forever, turning truncate() into a permanent silent no-op - every returned table would go back to the pool dirty, including on a NEW healthy connection acquired later
                problemInTransaction = Problem.CLOSED;
        }

        if(handled != null) {
            handLogger.info((inTransaction ? "TRANSACTION " : "") + " " + handled + message + (handled instanceof SQLUniqueViolationException ? " " + ExceptionUtils.getStackTrace() : ""));
            return handled;
        }

        if(!suppressErrorLogging)
            logger.error(message + " " + e.getMessage());
        return e;
    }

    // SQLAnalyzeAspect
    @StackMessage("{message.sql.execute}")
    public <H> void executeCommand(@ParamMessage (profile = false) final SQLCommand<H> command, final DynamicExecEnvSnapshot snapEnv, final OperationOwner owner, ImMap<String, ParseInterface> paramObjects, H handler) throws SQLException, SQLHandledException {
        lockRead(owner);

        long runTime = 0;
        final Result<ReturnStatement> returnStatement = new Result<>();
        PreparedStatement statement = null;
        ExConnection connection = null;

        final String string = command.getString();

        Result<Throwable> firstException = new Result<>();
        StaticExecuteEnvironment env = command.env;

        Savepoint savepoint = null;
        ExecutingStatement executingStatement = null;
        try {
            snapEnv.beforeConnection(this, owner);

            connection = getConnection();

            env.before(this, connection, string, owner);

            lockConnection(snapEnv.needConnectionLock(), owner);

            snapEnv.beforeStatement(this, connection, string, owner);

            if(useDeadLockPriority && command.isDML()) {
                assert isInTransaction();

                // время со старта транзакции + половину времени предыдущих попыток
                // 1-е чтобы у старых транзакций был больший приоритет, 2-е чтобы скажем в postgres deadlock timeout постепенно увеличивался, так как по его истечении больше проверок на deadlock не происходит, и жертвой будет опять таки старая транзнакция (этот же подход позволяет увеличивать у всех участников deadlock постепенно timeout пока одна из транзакций не пройдет)
                long millisScore = System.currentTimeMillis() - transStartTime;
                if(syntax.useFailedTimeInDeadlockPriority())
                    millisScore += (transStartTime - applyStartTime) / 2;

                long secondsScore = millisScore / 1000;
                if(secondsScore > 0) {
                    long currentPriority = Math.round(Math.log(secondsScore) / Math.log(2.0));
                    if (deadLockPriority == null || deadLockPriority < currentPriority) // оптимизация
                        setDeadLockPriority(connection, owner, currentPriority); // предполагается, что deadLockPriority очистит endTransaction
                }
            }

            if(snapEnv.isUseSavePoint())
                savepoint = connection.sql.setSavepoint();

            Result<Integer> length = new Result<>();
            statement = getStatement(command, paramObjects, connection, syntax, snapEnv, returnStatement, length);
            snapEnv.beforeExec(statement, this);

            long started = System.currentTimeMillis();
            executingStatement = new ExecutingStatement(statement);

            String checkStatementSubstring = Settings.get().getCheckStatementSubstring();
            if(checkStatementSubstring != null && !checkStatementSubstring.isEmpty() && statement.toString().contains(checkStatementSubstring)) {
                String checkExcludeStatementSubstring = Settings.get().getCheckExcludeStatementSubstring();
                if(checkExcludeStatementSubstring == null || !statement.toString().contains(checkExcludeStatementSubstring))
                    ServerLoggers.handledExLog("FOUND STATEMENT : " + statement);
            }

            try {
                try {
                    this.executingStatement = executingStatement;

                    ThreadUtils.checkThreadInterrupted();

                    command.execute(statement, handler, this);
                } finally {
                    this.executingStatement = null;
                }
            } finally {
                runTime = System.currentTimeMillis() - started;

                connection.registerExecute(length.result, runTime);
            }
        } catch (Throwable t) { // по хорошему тоже надо через runSuppressed, но будут проблемы с final'ами
            t = handle(t, statement != null ? statement.toString() : "PREPARING STATEMENT", snapEnv.isTransactTimeout(), connection, privateConnection != null, executingStatement != null && executingStatement.forcedCancel, executingStatement != null ? executingStatement.interrupt : null);
            firstException.set(t);

            if(savepoint != null && t instanceof SQLHandledException && ((SQLHandledException)t).repeatCommand()) {
                assert problemInTransaction == Problem.EXCEPTION;
                final ExConnection fConnection = connection; final Savepoint fSavepoint = savepoint;
                runSuppressed(() -> {
                    fConnection.sql.rollback(fSavepoint);
                    problemInTransaction = null;
                }, firstException);
                unregisterUseSavePoint();
                savepoint = null;
            }
        } finally {
            if(savepoint != null) {
                if(problemInTransaction == null) { // if there was an exception in transaction, releaseSavepoint will fail anyway
                    final ExConnection fConnection = connection;
                    final Savepoint fSavepoint = savepoint;
                    runSuppressed(() -> fConnection.sql.releaseSavepoint(fSavepoint), firstException);
                }
                unregisterUseSavePoint();
            }
        }

        afterExStatementExecute(owner, env, snapEnv, connection, runTime, returnStatement, statement, string, command, handler, firstException);
    }

    public boolean suppressErrorLogging;

    private void lockConnection(boolean needLock, OperationOwner owner) {
        if(syntax.hasJDBCTimeoutMultiThreadProblem() && owner != OperationOwner.debug) { // в debug'е нет смысла lock'ать
            if(needLock)
                connectionLock.writeLock().lock();
            else
                connectionLock.readLock().lock();
        }
    }
    private void unlockConnection(boolean needLock, OperationOwner owner) {
        if(syntax.hasJDBCTimeoutMultiThreadProblem() && owner != OperationOwner.debug) {
            if(needLock)
                connectionLock.writeLock().unlock();
            else
                connectionLock.readLock().unlock();
        }
    }
    // когда в принципе используются statement'ы, чтобы им случайно не повесился timeout
    private void lockConnection(OperationOwner owner) {
        lockConnection(false, owner);
    }
    private void unlockConnection(OperationOwner owner) {
        unlockConnection(false, owner);
    }

    private void afterStatementExecute(Result<Throwable> firstException, final String command, final StaticExecuteEnvironment env, final ExConnection connection, final Statement statement, final OperationOwner owner, final RegisterChange registerChange, final int rowsChange) throws SQLException {
        if(connection != null) {
            if (statement != null)
                runSuppressed(statement::close, firstException);

            runSuppressed(() -> unlockConnection(owner), firstException);

            // after the connection lock (see handleNotExistingTable), but before the connection is given back : returnConnection hands the connection - and its pool - over to the next session,
            // and the vanished name would travel with it
            runSuppressed(() -> handleNotExistingTable(firstException.result, connection), firstException);

            if(env != null)
                runSuppressed(() -> env.after(SQLSession.this, connection, command, owner), firstException);

            runSuppressed(() -> returnConnection(connection, owner), firstException);
        }

        runSuppressed(() -> {
            if(registerChange != null)
                registerChange.register(SQLSession.this, rowsChange);
        }, firstException);

        unlockRead();

        finishExceptions(firstException);
    }

    // lockRead exists, plus assert that it is synchronized within a single table
    private void registerSessionChange(String table, TableOwner tableOwner, int rows, TableChange tableChange) {
        if(tableChange == TableChange.UPDATE)
            return;

        if(tableOwner == TableOwner.debug)
            return;

        if(Settings.get().isDisableRegisterChanges())
            return;

        temporaryTablesLock.lock();
        try {
            registerTransactionChange(table);
            int delta;
            if(tableChange == TableChange.ADD) {
                assert rows == -1;
                delta = 0;
                sessionTablesCount.put(table, 0);
//                fifoTC.add("ADD " + getCurrentTimeStamp() + " " + table + " " + 0 + " " + this + " " + ExecutionStackAspect.getExStackTrace());
            } else
            if(tableChange == TableChange.REMOVE) {
                assert rows == -1;
                Integer removeCount = sessionTablesCount.remove(table);
                if(removeCount == null) {
                    ServerLoggers.assertLog(false, "TABLE WAS REMOVED BEFORE"); // по идее всегда связано с транзакцией, когда таблица была получена в транзакции, но не возвращена по той или иной причине (например см. pendingCleaners и проверку createdInTransaction)
                    removeCount = 0;
                }
                delta = -removeCount;
//                fifoTC.add("REMOVE " + getCurrentTimeStamp() + " " + table + " " + this + " " + ExecutionStackAspect.getExStackTrace());
            } else {
                delta = (tableChange == TableChange.INSERT ? rows : -rows);
                sessionTablesCount.put(table, sessionTablesCount.get(table) + delta);
//                fifoTC.add("INSERT " + getCurrentTimeStamp() + " " + table + " ADD " + delta + " " + this + " " + ExecutionStackAspect.getExStackTrace());
            }
            totalSessionTablesCount += delta;
            if(privateConnection != null) { // the scores this feeds are the connection's, and a session holding only slots of the node pool has no connection of its own
                if (totalSessionTablesCount > privateConnection.maxTotalSessionTablesCount)
                    privateConnection.maxTotalSessionTablesCount = totalSessionTablesCount;
                privateConnection.lastTempTablesActivity = System.currentTimeMillis();
            }
        } finally {
            temporaryTablesLock.unlock();
        }
    }
    // lockRead exists, plus assert that it is synchronized within a single table
    private void registerDBChange(DBTable table, int rows, TableChange tableChange) {
        assert tableChange != TableChange.ADD;

        if(!(table instanceof ImplementTable))
            return;

        if(Settings.get().isDisableRegisterChanges())
            return;

        ImplementTable impTable = (ImplementTable) table;

        Runnable registerDBChange = () -> {
            if(tableChange == TableChange.REMOVE) {
                assert rows == -1;
                impTable.statChange.set(0);
            } else if (tableChange == TableChange.UPDATE) {
//                impTable.statUpdate.addAndGet(rows);
            } else {
                impTable.statChange.addAndGet(tableChange == TableChange.INSERT ? rows : -rows);
            }
        };
        if(isInTransaction())
            transactionDBChanges.add(registerDBChange);
        else
            registerDBChange.run();
    }

    public static RegisterChange register(StoredTable table, TableOwner tableOwner, TableChange tableChange) {
        if(table instanceof SessionTable)
            return registerSession(table.getName(), tableOwner, tableChange);
        else {
            assert tableOwner == TableOwner.global;
            return registerDB((DBTable) table, tableChange);
        }
    }

    public static RegisterChange registerSession(final String table, final TableOwner tableOwner, final TableChange tableChange) {
        return (sql, result) -> sql.registerSessionChange(table, tableOwner, result, tableChange);
    }
    public static RegisterChange registerDB(final DBTable table, final TableChange tableChange) {
        return (sql, result) -> sql.registerDBChange(table, result, tableChange);
    }

    @StackMessage("{message.sql.execute}")
    private int executeDML(@ParamMessage (profile = false) String command, OperationOwner owner, TableOwner tableOwner, RegisterChange registerChange) throws SQLException {
        lockRead(owner);
        Statement statement = null;
        ExConnection connection = null;
        int result = 0;

        Result<Throwable> firstException = new Result<>();
        try {
            connection = getConnection();

            lockConnection(owner);

            statement = createSingleStatement(connection.sql);

            result = statement.executeUpdate(command);
        } catch (Throwable e) {
            handleStatementException(e, statement, firstException);
        }

        afterStatementExecute(firstException, command, null, connection, statement, owner, registerChange, result);

        return result;
    }

    public boolean outStatement = false;
    
    private static long getMemoryLimit() {
        return Runtime.getRuntime().maxMemory() / Settings.get().getQueryRowCountOptDivider(); // 0.05
    }
    
    public void debugExecute(String select) throws SQLException {
        ExConnection connection = getConnection();
        try (Statement statement = connection.sql.createStatement()) {
            statement.execute(select);
        } finally { // on a common connection getConnection leaves temporaryTablesLock held for returnConnection to release, so without this the whole session stops
            returnConnection(connection, OperationOwner.unknown);
        }
    }

    public <K,V> void executeSelect(String select, OperationOwner owner, StaticExecuteEnvironment env, ImRevMap<K, String> keyNames, final ImMap<String, ? extends Reader> keyReaders, ImRevMap<V, String> propertyNames, ImMap<String, ? extends Reader> propertyReaders, ResultHandler<K, V> handler) throws SQLException, SQLHandledException {
        executeSelect(select, owner, env, MapFact.EMPTY(), 0, keyNames, keyReaders, propertyNames, propertyReaders, false, handler);
    }
    public <K,V> ImOrderMap<ImMap<K, Object>, ImMap<V, Object>> executeSelect(String select, OperationOwner owner, StaticExecuteEnvironment env, ImMap<String, ParseInterface> paramObjects, int transactTimeout, ImRevMap<K, String> keyNames, final ImMap<String, ? extends Reader> keyReaders, ImRevMap<V, String> propertyNames, ImMap<String, ? extends Reader> propertyReaders) throws SQLException, SQLHandledException {
        return executeSelect(select, owner, env, paramObjects, transactTimeout, keyNames, keyReaders, propertyNames, propertyReaders, false);
    }
    public <K,V> ImOrderMap<ImMap<K, Object>, ImMap<V, Object>> executeSelect(String select, OperationOwner owner, StaticExecuteEnvironment env, ImMap<String, ParseInterface> paramObjects, int transactTimeout, ImRevMap<K, String> keyNames, final ImMap<String, ? extends Reader> keyReaders, ImRevMap<V, String> propertyNames, ImMap<String, ? extends Reader> propertyReaders, boolean disableNestLoop) throws SQLException, SQLHandledException {
        ReadAllResultHandler<K, V> result = new ReadAllResultHandler<>();
        executeSelect(select, owner, env, paramObjects, transactTimeout, keyNames, keyReaders, propertyNames, propertyReaders, disableNestLoop, result);
        return result.terminate();
    }
    public <K,V> void executeSelect(String select, OperationOwner owner, StaticExecuteEnvironment env, ImMap<String, ParseInterface> paramObjects, int transactTimeout, ImRevMap<K, String> keyNames, final ImMap<String, ? extends Reader> keyReaders, ImRevMap<V, String> propertyNames, ImMap<String, ? extends Reader> propertyReaders, boolean disableNestLoop, ResultHandler<K, V> handler) throws SQLException, SQLHandledException {
        executeSelect(new SQLQuery(select, Cost.MIN, false, MapFact.EMPTY(), env,keyReaders, propertyReaders, false, false), disableNestLoop ? DynamicExecuteEnvironment.DISABLENESTLOOP : DynamicExecuteEnvironment.DEFAULT, owner, paramObjects, transactTimeout, keyNames, propertyNames, handler);
    }

    public <K,V> void executeSelect(SQLQuery query, DynamicExecuteEnvironment queryExecEnv, OperationOwner owner, ImMap<String, ParseInterface> paramObjects, int transactTimeout, ImRevMap<K, String> keyNames, ImRevMap<V, String> propertyNames, ResultHandler<K, V> handler) throws SQLException, SQLHandledException {
        executeSelect(query, queryExecEnv, null, owner, paramObjects, transactTimeout, new MapResultHandler<>(handler, keyNames, propertyNames));
    }

    public <OE, S extends DynamicExecEnvSnapshot> void executeSelect(SQLQuery query, DynamicExecuteEnvironment queryExecEnv, OE outerEnv, OperationOwner owner, ImMap<String, ParseInterface> paramObjects, int transactTimeout, ResultHandler<String, String> handler) throws SQLException, SQLHandledException {
        executeCommand(query.fixConcSelect(syntax), queryExecEnv, owner, paramObjects, transactTimeout, handler, DynamicExecuteEnvironment.<OE, S>create(outerEnv), PureTime.VOID, true);
    }

    public <OE, S extends DynamicExecEnvSnapshot<OE, S>> int executeDML(@ParamMessage (profile = false) SQLDML command, OperationOwner owner, TableOwner tableOwner, ImMap<String, ParseInterface> paramObjects, DynamicExecuteEnvironment<OE, S> queryExecEnv, OE outerEnv, PureTimeInterface pureTime, int transactTimeout, final RegisterChange registerChange) throws SQLException, SQLHandledException { // public для аспекта
        final Result<Integer> count = new Result<>(0);
        SQLDML.Handler handler = new SQLDML.Handler() {
            public void proceed(Integer result) {
                count.set(result);
            }

            public void afterProceed() { // lockRead
                registerChange.register(SQLSession.this, count.result); // не в proceed чтобы lock'и внутри не ставить
            }
        };
        executeCommand(command, queryExecEnv, owner, paramObjects, transactTimeout, handler, DynamicExecuteEnvironment.create(outerEnv), pureTime, true);
        return count.result;
    }

    // можно было бы сделать аспектом, но во-первых вся логика before / after аспектная и реализована в явную, плюс непонятно как соотносить snapshot с mutable объектом (env)
    public <H, OE, S extends DynamicExecEnvSnapshot<OE, S>> void executeCommand(@ParamMessage (profile = false) final SQLCommand<H> command, final DynamicExecuteEnvironment<OE, S> queryExecEnv, final OperationOwner owner, ImMap<String, ParseInterface> paramObjects, int transactTimeout, H handler, DynamicExecEnvOuter<OE, S> outerEnv, PureTimeInterface pureTime, boolean setRepeatDate) throws SQLException, SQLHandledException {
        if(command.getLength() > Settings.get().getQueryLengthLimit()) {
            String fullCommand = command.getFullText();
            int length = fullCommand.length();
            throw new SQLTooLongQueryException(length, fullCommand.substring(0, Math.min(10000, length)));
        }

        S snapEnv = queryExecEnv.getSnapshot(command, transactTimeout, outerEnv);
        try {
            snapEnv.beforeOuter(command, this, paramObjects, owner, pureTime);

            SQLHandledException t;
            try {
                long timeStarted = System.currentTimeMillis();

                executeCommand(command, snapEnv, owner, paramObjects, handler);

                long runTime = System.currentTimeMillis() - timeStarted;
                pureTime.add(runTime); // тут теоретически вопрос с AnalyzeAspect'ом мог бы быть, но так как DML сразу выполняется не проблема
                queryExecEnv.succeeded(command, snapEnv, runTime, outerEnv);

                return;
            } catch (SQLClosedException e) {
                t = e;
                if (e.isInTransaction())
                    throw e;
            } catch (SQLHandledException e) {
                t = e;
                if (!e.repeatCommand())
                    throw e; // update conflict'ы, deadlock'и, transactTimeout'ы

                queryExecEnv.failed(command, snapEnv);

                if (problemInTransaction != null) { // транзакция все равно прервана
                    assert isInTransaction();
                    throw e;
                }
            }

            // повторяем
            try {
                synchronized (attemptCountMap) {
                    incAttemptCount(attemptCountMap, t.getDescription(false));
                }
                if(setRepeatDate)
                    startTransaction = Calendar.getInstance().getTime().getTime();
                executeCommand(command, queryExecEnv, owner, paramObjects, transactTimeout, handler, snapEnv, pureTime, false);
            } finally {
                if(setRepeatDate)
                    startTransaction = null;
                synchronized (attemptCountMap) {
                    decAttemptCount(attemptCountMap, t.getDescription(false));
                }
            }
        } finally {
            snapEnv.afterOuter(this, owner);
        }
    }

    public static Map<String, Integer> incAttemptCount(Map<String, Integer> attemptCountMap, String description) {
        Integer count = attemptCountMap.get(description);
        attemptCountMap.put(description, count == null ? 1 : (count + 1));
        return attemptCountMap;
    }

    public static Map<String, Integer> decAttemptCount(Map<String, Integer> attemptCountMap, String description) {
        Integer count = attemptCountMap.get(description);
        if (count != null) {
            if (count <= 1)
                attemptCountMap.remove(description);
            else
                attemptCountMap.put(description, count - 1);
        }
        return attemptCountMap;
    }

    public String getAttemptCountMap() {
        String result = "";
        if (attemptCountMap != null)
            for (Map.Entry<String, Integer> entry : attemptCountMap.entrySet()) {
                result += entry.getValue() + "(" + entry.getKey() + ") ";
            }
        return result.isEmpty() ? "0" : result.trim();
    }


    public static int getAttemptCountSum(Map<String, Integer> attemptCountMap) {
        int result = 0;
        for(Map.Entry<String, Integer> entry : attemptCountMap.entrySet()) {
            result += entry.getValue();
        }
        return result;
    }

    public void saveToDbForDebug(DynamicExecEnvSnapshot<?, ?> snapEnv, ImMap<String, ParseInterface> paramObjects) throws ClassNotFoundException, SQLException, SQLHandledException, InstantiationException, IllegalAccessException {
        ImSet<SessionTable> materializedTables = snapEnv.getMaterializedQueries().values().mapColSetValues(value -> new SessionTable(value.tableName, value.keyFields, value.propFields));
        ImSet<SessionTable> paramTables = paramObjects.values().filterCol(element -> element.getSessionTable() != null).mapMergeSetValues(ParseInterface::getSessionTable);

        SessionTable.saveToDBForDebug(SetFact.addExclSet(materializedTables, paramTables), this);
    }

    public static class ExecutingStatement {

        public final PreparedStatement statement;
        public boolean forcedCancel;
        public ThrowableWithStack interrupt;

        public ExecutingStatement(PreparedStatement statement) {
            this.statement = statement;
        }
    }

    private <H> void afterExStatementExecute(final OperationOwner owner, final StaticExecuteEnvironment env, final DynamicExecEnvSnapshot execInfo, final ExConnection connection, final long runTime, final Result<ReturnStatement> returnStatement, final PreparedStatement statement, final String string, final SQLCommand<H> command, final H handler, Result<Throwable> firstException) throws SQLException, SQLHandledException {
        if(connection != null) {
            runSuppressed(() -> execInfo.afterStatement(SQLSession.this, connection, string, owner), firstException);

            runSuppressed(() -> env.after(SQLSession.this, connection, string, owner), firstException);

            if (statement != null)
                runSuppressed(() -> returnStatement.result.proceed(statement, runTime), firstException);

            runSuppressed(() -> unlockConnection(execInfo.needConnectionLock(), owner), firstException);

            // after the connection lock (see handleNotExistingTable), but before the connection is given back : returnConnection hands the connection - and its pool - over to the next session,
            // and the vanished name would travel with it. handle leaves a 42P01 as it is (it classifies none of its branches), so what got here is still the original SQLException
            runSuppressed(() -> handleNotExistingTable(firstException.result, connection), firstException);

            runSuppressed(() -> returnConnection(connection, owner), firstException);
        }

        runSuppressed(() -> execInfo.afterConnection(SQLSession.this, owner), firstException);

        runSuppressed(() -> command.afterExecute(handler)
                , firstException);

        unlockRead();

        finishHandledExceptions(firstException);
    }

    private static final Parser<Object, Object> dataParser = new Parser<Object, Object>() {

        public ParseInterface getParse(Object key, Field field, SQLSyntax syntax) {
            return new TypeObject(key, field.type, syntax, true);
        }

        public ParseInterface getKeyParse(Object key, KeyField field, SQLSyntax syntax) {
            return getParse(key, field, syntax);
        }

        public ParseInterface getPropParse(Object prop, PropertyField field, SQLSyntax syntax) {
            if(prop == null)
                return AbstractParseInterface.NULL(field.type);
            else
                return getParse(prop, field, syntax);
        }
    };
            
    public void insertBatchRecords(DBTable table, ImMap<ImMap<KeyField, Object>, ImMap<PropertyField, Object>> rows, OperationOwner opOwner) throws SQLException {
        insertBatchRecords(table.getName(syntax), table.keys, rows, dataParser, opOwner, register(table, TableOwner.global, TableChange.INSERT));
    }

    private static final Parser<DataObject, ObjectValue> sessionParser = new Parser<DataObject, ObjectValue>() {
        public ParseInterface getKeyParse(DataObject key, KeyField field, SQLSyntax syntax) {
            return key.getParse(field, syntax);
        }

        public ParseInterface getPropParse(ObjectValue prop, PropertyField field, SQLSyntax syntax) {
            return prop.getParse(field, syntax);
        }
    };

    public void insertSessionBatchRecords(String table, ImOrderSet<KeyField> keys, ImMap<ImMap<KeyField, DataObject>, ImMap<PropertyField, ObjectValue>> rows, OperationOwner opOwner, TableOwner tableOwner) throws SQLException {
        checkTableOwner(table, tableOwner);

        insertBatchRecords(syntax.getSessionTableName(table), keys, rows, sessionParser, opOwner, registerSession(table, tableOwner, TableChange.INSERT));
    }
    
    private interface Parser<K, V> {
        ParseInterface getKeyParse(K key, KeyField field, SQLSyntax syntax);
        ParseInterface getPropParse(V prop, PropertyField field, SQLSyntax syntax);
    } 

    public void executeAction(SQLConsumer<ExConnection> action, OperationOwner opOwner) throws SQLException {
        lockRead(opOwner);

        ExConnection connection = null;

        Result<Throwable> firstException = new Result<>();
        try {
            connection = getConnection();

            lockConnection(opOwner);

            action.accept(connection);
        } catch (Throwable e) {
            firstException.set(e);
        }

        afterStatementExecute(firstException, null, null, connection, null, opOwner, null, 0);
    }

    private <K, V> void insertBatchRecords(String table, ImOrderSet<KeyField> keys, ImMap<ImMap<KeyField, K>, ImMap<PropertyField, V>> rows, Parser<K, V> parser, OperationOwner opOwner, RegisterChange registerChange) throws SQLException {
        if(rows.isEmpty())
            return;

        ImOrderSet<PropertyField> properties = rows.getValue(0).keys().toOrderSet();

        Pair<String, StaticExecuteEnvironment> command = getInsertDML(table, keys, properties, syntax);

        PreparedStatement statement = null;
        ExConnection connection = null;

        lockRead(opOwner);

        Result<Throwable> firstException = new Result<>();
        int result = 0;
        try {
            connection = getConnection();

            command.second.before(this, connection, command.first, opOwner);

            lockConnection(opOwner);

            statement = connection.sql.prepareStatement(command.first);
            insertBatch(statement, keys, rows, parser, properties, syntax);

            result = rows.size();

        } catch (Throwable e) {
            while(e instanceof BatchUpdateException) {
                logger.error(statement == null ? "PREPARING STATEMENT" : statement.toString() + " BATCH UPDATE : " + e.getMessage());
                SQLException next = ((BatchUpdateException) e).getNextException();
                if(next == null)
                    break;
                else
                    e = next;
            }
            handleStatementException(e, statement, firstException);
        }

        afterStatementExecute(firstException, command.first, command.second, connection, statement, opOwner, registerChange, result);
    }

    private static Pair<String, StaticExecuteEnvironment> getInsertDML(String table, ImOrderSet<KeyField> keys, ImOrderSet<PropertyField> properties, final SQLSyntax syntax) {
        ImOrderSet<Field> fields = SetFact.addOrderExcl(keys, properties);

        final MStaticExecuteEnvironment mEnv = StaticExecuteEnvironmentImpl.mEnv();
        String insertString = fields.toString(Field.nameGetter(syntax), ",");
        String valueString = fields.toString(value -> value.type.writeDeconc(syntax, mEnv), ",");

        if(insertString.length()==0) {
            assert valueString.length()==0;
            insertString = "dumb";
            valueString = "0";
        }

        return new Pair<>("INSERT INTO " + table + " (" + insertString + ") VALUES (" + valueString + ")", mEnv.finish());
    }

    private static <K, V> void insertBatch(PreparedStatement statement, ImOrderSet<KeyField> keys, ImMap<ImMap<KeyField, K>, ImMap<PropertyField, V>> rows, Parser<K, V> parser, ImOrderSet<PropertyField> properties, SQLSyntax syntax) throws SQLException {

        for(int i=0,size=rows.size();i<size;i++) {
            ParamNum paramNum = new ParamNum();
            ImMap<KeyField, K> rowKey = rows.getKey(i);
            for(KeyField key : keys) // чтобы сохранить порядок
                parser.getKeyParse(rowKey.get(key), key, syntax).writeParam(statement, paramNum, syntax);
            ImMap<PropertyField, V> rowValue = rows.getValue(i);
            for(PropertyField property : properties) // чтобы сохранить порядок
                parser.getPropParse(rowValue.get(property), property, syntax).writeParam(statement, paramNum, syntax);
            statement.addBatch();
        }

        statement.executeBatch();
    }

    public void insertRecord(StoredTable table, ImMap<KeyField, DataObject> keyFields, ImMap<PropertyField, ObjectValue> propFields, TableOwner owner, OperationOwner opOwner) throws SQLException, SQLHandledException {
        modifyRecords(table, MapFact.addExcl(keyFields, propFields), new ModifyRecord() {
            private StringBuilder insertString;
            private StringBuilder valueString;

            public void proceed(String fieldName, String valueName) {
                if(insertString == null) {
                    insertString = new StringBuilder();
                    valueString = new StringBuilder();
                } else {
                    insertString.append(',');
                    valueString.append(',');
                }
                insertString.append(fieldName);
                valueString.append(valueName);
            }

            public String finish(String tableName) {
                return "INSERT INTO " + tableName + " (" + insertString + ") VALUES (" + valueString + ")";
            }
        }, TableChange.INSERT, owner, opOwner);
    }

    private int modifyRecords(StoredTable table, ImMap<? extends Field, ? extends ObjectValue> fields, ModifyRecord command, TableChange tableChange, TableOwner owner, OperationOwner opOwner) throws SQLException, SQLHandledException {
        checkTableOwner(table, owner);

        MExclMap<String, ParseInterface> mParams = MapFact.mExclMapMax(fields.size());
        for (int i = 0, size = fields.size(); i<size; i++) {
            Field field = fields.getKey(i);
            ObjectValue value = fields.getValue(i);

            String stringValue;
            if (value.isSafeString(syntax))
                stringValue = value.getString(syntax);
            else {
                stringValue = SQLSession.getParamName("mr" + i);
                mParams.exclAdd(stringValue, new TypeObject((DataObject) value, field, syntax));
            }
            command.proceed(field.getName(syntax), stringValue);
        }
        ImMap<String, ParseInterface> params = mParams.immutable();
        if(fields.isEmpty())
            command.proceed("dumb", "0");

        String stringCommand = command.finish(table.getName(syntax));

        if(!params.isEmpty())
            return executeDML(new SQLDML(stringCommand, Cost.MIN, MapFact.EMPTY(), StaticExecuteEnvironmentImpl.EMPTY, false), opOwner, owner, params, DynamicExecuteEnvironment.DEFAULT, null, PureTime.VOID, 0, register(table, owner, tableChange));
        else
            return executeDML(stringCommand, opOwner, owner, register(table, owner, tableChange));
    }

    public <X> int deleteKeyRecords(StoredTable table, ImMap<KeyField, DataObject> keys, OperationOwner owner, TableOwner tableOwner) throws SQLException, SQLHandledException {
        return modifyRecords(table, keys, new ModifyRecord() {
            private StringBuilder deleteString;

            public void proceed(String fieldName, String valueName) {
                if(deleteString == null)
                    deleteString = new StringBuilder();
                else
                    deleteString.append(" AND ");
                deleteString.append(fieldName).append("=").append(valueName);
            }

            public String finish(String tableName) {
                return "DELETE FROM " + tableName + " WHERE " + deleteString;
            }
        }, TableChange.DELETE, tableOwner, owner);
    }

    public boolean isRecord(StoredTable table, ImMap<KeyField, DataObject> keyFields, OperationOwner owner) throws SQLException, SQLHandledException {

        // по сути пустое кол-во ключей
        return new Query<KeyField, String>(MapFact.EMPTYREV(),
                table.join(DataObject.getMapExprs(keyFields)).getWhere()).execute(this, owner).size() > 0;
    }

    public void ensureRecord(StoredTable table, ImMap<KeyField, DataObject> keyFields, ImMap<PropertyField, ObjectValue> propFields, TableOwner tableOwner, OperationOwner owner) throws SQLException, SQLHandledException {
        if (!isRecord(table, keyFields, owner))
            insertRecord(table, keyFields, propFields, tableOwner, owner);
    }

    public void updateRecords(StoredTable table, ImMap<KeyField, DataObject> keyFields, ImMap<PropertyField, ObjectValue> propFields, OperationOwner owner, TableOwner tableOwner) throws SQLException, SQLHandledException {
        updateRecords(table, false, keyFields, propFields, owner, tableOwner);
    }

    public int updateRecordsCount(StoredTable table, ImMap<KeyField, DataObject> keyFields, ImMap<PropertyField, ObjectValue> propFields, OperationOwner owner, TableOwner tableOwner) throws SQLException, SQLHandledException {
        return updateRecords(table, true, keyFields, propFields, owner, tableOwner);
    }

    private int updateRecords(StoredTable table, boolean count, ImMap<KeyField, DataObject> keyFields, ImMap<PropertyField, ObjectValue> propFields, OperationOwner owner, TableOwner tableOwner) throws SQLException, SQLHandledException {
        if(!propFields.isEmpty()) // есть запись нужно Update лупить
            return updateRecords(new ModifyQuery(table, new Query<>(table.getMapKeys(), Where.TRUE(), keyFields, ObjectValue.getMapExprs(propFields)), owner, tableOwner));
        if(count)
            return isRecord(table, keyFields, owner) ? 1 : 0;
        return 0;

    }

    public boolean insertRecord(StoredTable table, ImMap<KeyField, DataObject> keyFields, ImMap<PropertyField, ObjectValue> propFields, boolean update, TableOwner tableOwner, OperationOwner owner) throws SQLException, SQLHandledException {
        if(update && isRecord(table, keyFields, owner)) {
            updateRecords(table, keyFields, propFields, owner, tableOwner);
            return false;
        } else {
            insertRecord(table, keyFields, propFields, tableOwner, owner);
            return true;
        }
    }

    public Object readRecord(StoredTable table, ImMap<KeyField, DataObject> keyFields, PropertyField field, OperationOwner owner) throws SQLException, SQLHandledException {
        // по сути пустое кол-во ключей
        return new Query<>(MapFact.<KeyField, KeyExpr>EMPTYREV(),
                table.join(DataObject.getMapExprs(keyFields)).getExpr(field), "result", Where.TRUE()).
                execute(this, owner).singleValue().get("result");
    }

    public void truncate(DBTable table, OperationOwner owner) throws SQLException {
        if(problemInTransaction == null)
            executeDDL("TRUNCATE TABLE " + table.getName(syntax), StaticExecuteEnvironmentImpl.NOREADONLY, owner, register(table, TableOwner.global, TableChange.REMOVE));
    }
    
    public void truncateSession(String table, OperationOwner owner, Long count, TableOwner tableOwner) throws SQLException {
        checkTableOwner(table, tableOwner);

//        lastOwner.put(table, tableOwner instanceof SessionTableUsage ? ((SessionTableUsage) tableOwner).stack + '\n' + ExceptionUtils.getStackTrace(): null);
        // inside a transaction TRUNCATE is the expensive form (see the setting), so its threshold is its own - and the rows the earlier emptyings left dead count towards it, since
        // nothing reclaims them there until the storage is reset (see SQLTemporaryPool.deadRows). Outside one the VACUUM that follows a DELETE reclaims them once they add up (see
        // vacuumTempTablesDeadRowsThreshold), so there only the rows of this emptying count : counted as well, they would turn a run of small emptyings into a TRUNCATE before that VACUUM
        int threshold = isInTransaction() ? Settings.get().getDeleteFromInsteadOfTruncateForTempTablesInTransactionThreshold() : Settings.get().getDeleteFromInsteadOfTruncateForTempTablesThreshold();
        // a table of the node's pool is emptied inside a transaction only with DELETE, whatever its size : the whole point of the pool is that nothing there takes a lock held until the
        // commit (its debt is settled on its release, see GlobalTempTablePool.release). Outside one it is emptied as a temporary table is, by the same settings - its debt is the node's
        long dead = isInTransaction() ? getDeadRows(table) : 0;
        boolean useDeleteForm = GlobalTempTablePool.isPoolName(table) && isInTransaction()
                || dead < threshold // the debt alone rules the DELETE form out, whether or not this count is known
                    && (count == null ? Settings.get().isDeleteFromInsteadOfTruncateForTempTablesUnknown() : count < threshold - dead);
        truncateSession(table, owner, tableOwner, useDeleteForm, registerSession(table, tableOwner,  useDeleteForm ? TableChange.DELETE : TableChange.REMOVE));
    }

    private void truncateSession(String table, OperationOwner owner, TableOwner tableOwner, boolean useDeleteFrom, RegisterChange registerChange) throws SQLException {
//        executeDML("TRUNCATE " + syntax.getSessionTableName(table));
        if(problemInTransaction == null) {
            String tableName = syntax.getSessionTableName(table);
            if(useDeleteFrom) {
                int deleted = executeDML("DELETE FROM " + tableName, owner, tableOwner, registerChange);
                if(logTempTables())
                    logTempTable(TempTableOperation.DELETE, table, "rows=" + deleted);
                // a rollback can leave this count stale in either direction - a rolled back DELETE did not really leave those rows dead, a rolled back TRUNCATE did not really reset the
                // storage. Both errors are bounded and correct themselves at the next crossing of the threshold, which is why the count is not made transaction aware for it.
                // Inside a transaction the VACUUM below can not run, so what this emptying leaves dead stays dead until the storage is reset. Outside one it is put off too, until the
                // debt is worth it : the emptyings are mostly of a row or two, and a VACUUM writes the table's statistics into pg_class - a cache invalidation every backend reads -
                // and, unless it keeps the file's pages (see vacuumTempTablesKeepPages), cuts the emptied file down under an exclusive lock. A table of the node's pool is vacuumed
                // all the same : what a TRUNCATE would cost instead is just what this is put off for. Being a permanent relation, the rows that died after the oldest snapshot on its
                // server began (a long report, say) are not removed - the debt starts anew all the same, so they go at the first VACUUM after that snapshot ends
                long dead = getDeadRows(table) + deleted;
                if(isInTransaction() || dead < Settings.get().getVacuumTempTablesDeadRowsThreshold())
                    addDeadRows(table, deleted);
                else {
                    // the pages are kept, unless the VACUUM reclaims as many rows as a TRUNCATE is chosen for : the ones emptyings inside a transaction left, say, which outside one
                    // nothing else would ever cut down
                    boolean keepPages = Settings.get().isVacuumTempTablesKeepPages() && dead < Settings.get().getDeleteFromInsteadOfTruncateForTempTablesThreshold();
                    executeDML(syntax.getVacuumSessionTable(tableName, getServerMajorVersion(table), keepPages), owner, tableOwner, registerChange);
                    logTempTable(TempTableOperation.VACUUM, table, null);
                    resetStorage(table);
                }
            } else {
                executeDDL("TRUNCATE TABLE " + tableName, StaticExecuteEnvironmentImpl.NOREADONLY, owner, registerChange); // нельзя использовать из-за : в транзакции в режиме "только чтение" нельзя выполнить TRUNCATE TABLE
                logTempTable(TempTableOperation.TRUNCATE, table, null);
                resetStorage(table);
            }
        }
    }

    // the driver parses it out of the startup packet, so this is a field read rather than a round trip - and it is the version of the server this session is actually on, which a global
    // would not be : a master and its slaves can differ. A session that holds only tables of the node's pool has no connection of its own : its statements go to the server of the table
    // (see poolNeedServer), which knows its own version
    private int getServerMajorVersion(String table) throws SQLException {
        if(privateConnection != null)
            return privateConnection.sql.getMetaData().getDatabaseMajorVersion();
        DataAdapter.Server server = GlobalTempTablePool.isPoolName(table) ? adapter.tempTablePool.getServer(table) : null;
        return server != null ? server.majorVersion : 0;
    }

    public int getSessionCount(String table, OperationOwner opOwner) throws SQLException {
        return getCount(syntax.getSessionTableName(table), opOwner);
    }

    public int getCount(StoredTable table, OperationOwner opOwner) throws SQLException {
        return getCount(table.getName(syntax), opOwner);
    }

    public int getCount(String table, OperationOwner opOwner) throws SQLException {
//        executeDML("TRUNCATE " + syntax.getSessionTableName(table));
        try {
            return ((Number)executeSelect("SELECT COUNT(*) AS cnt FROM " + table, opOwner, StaticExecuteEnvironmentImpl.EMPTY, MapFact.EMPTY(), 0, MapFact.singletonRev("cnt", "cnt"), MapFact.singleton("cnt", ValueExpr.COUNTCLASS), MapFact.<String, String>EMPTYREV(), MapFact.EMPTY()).singleKey().singleValue()).intValue(); // the count reads as a long
        } catch (SQLHandledException e) {
            throw Throwables.propagate(e);
        }
    }

    private interface ModifyRecord {
        void proceed(String fieldName, String valueName);

        String finish(String tableName);
    }

    private static int readInt(Object value) {
        return ((Number)value).intValue();
    }

    public static Statement createSingleStatement(Connection connection) throws SQLException {
        Statement statement = connection.createStatement();
        statement.setEscapeProcessing(false); // для preparedStatement'ов эту операцию не имеет смысл делать
        return statement;
    }

    private static String getCntDist(String name) {
        return "cnd_" + name + "_cnd";
    }

    private static String getCnt(String name) {
        return "cnt_" + name + "_cnt";
    }

    // в явную без query так как часто выполняется
    public void readSingleValues(SessionTable table, Result<ImMap<KeyField, Object>> keyValues, Result<ImMap<PropertyField, Object>> propValues, Result<ImMap<KeyField, Long>> statKeys, Result<ImMap<PropertyField, PropStat>> statProps, OperationOwner opOwner) throws SQLException {
        ImSet<KeyField> tableKeys = table.getTableKeys();
        MStaticExecuteEnvironment env = StaticExecuteEnvironmentImpl.mEnv();

        MExclMap<String, String> mReadKeys = MapFact.mExclMap();
        mReadKeys.exclAdd(getCnt(""), syntax.getCount("*"));
        if(tableKeys.size() > 1)
            for(KeyField field : tableKeys) {
                String fieldName = field.getName(syntax);
                mReadKeys.exclAdd(getCntDist(field.getName()), syntax.getCountDistinct(fieldName));
                field.type.readDeconc(syntax.getAnyValueFunc() + "(" + fieldName + ")", field.getName(), mReadKeys, syntax, env);
            }
        else {
            statKeys.set(tableKeys.isEmpty() ? MapFact.EMPTY() : MapFact.singleton(tableKeys.single(), table.count));
            if (table.properties.isEmpty()) {
                keyValues.set(MapFact.EMPTY());
                propValues.set(MapFact.EMPTY());
                statProps.set(MapFact.EMPTY());
                return;
            }
        }
        ImMap<String, String> readKeys = mReadKeys.immutable();

        MExclMap<String, String> mReadProps = MapFact.mExclMap();
        for(PropertyField field : table.properties) {
            String fieldName = field.getName(syntax);
            mReadProps.exclAdd(getCntDist(field.getName()), syntax.getCountDistinct(fieldName));
            mReadProps.exclAdd(getCnt(field.getName()), syntax.getCount(fieldName));
            field.type.readDeconc(syntax.getAnyValueFunc() + "(" + fieldName + ")", field.getName(), mReadProps, syntax, env);
        }
        ImMap<String, String> readProps = mReadProps.immutable();

        String select = "SELECT " + SQLSession.stringExpr(readKeys, readProps) + " FROM " + table.getName(syntax);

        lockRead(opOwner);

        ExConnection connection = null;
        Statement statement = null;

        Result<Throwable> firstException = new Result<>();
        try {
            connection = getConnection();

            lockConnection(opOwner);

            statement = createSingleStatement(connection.sql);

            try (ResultSet result = statement.executeQuery(select)) {
                boolean next = result.next();
                assert next;

                int totalCnt = readInt(result.getObject(getCnt("")));
                if (tableKeys.size() > 1) {
                    ImFilterValueMap<KeyField, Object> mKeyValues = tableKeys.mapFilterValues();
                    ImFilterValueMap<KeyField, Long> mStatKeys = tableKeys.mapFilterValues();
                    for (int i = 0, size = tableKeys.size(); i < size; i++) {
                        KeyField tableKey = tableKeys.get(i);
                        String fieldName = tableKey.getName();
                        long cnt = readInt(result.getObject(getCntDist(fieldName)));
                        if (cnt == 1)
                            mKeyValues.mapValue(i, tableKey.type.read(result, syntax, fieldName));
                        mStatKeys.mapValue(i, cnt);
                    }
                    keyValues.set(mKeyValues.immutableValue());
                    statKeys.set(mStatKeys.immutableValue());
                } else
                    keyValues.set(MapFact.EMPTY());

                ImFilterValueMap<PropertyField, Object> mvPropValues = table.properties.mapFilterValues();
                ImFilterValueMap<PropertyField, PropStat> mvStatProps = table.properties.mapFilterValues();
                for (int i = 0, size = table.properties.size(); i < size; i++) {
                    PropertyField tableProperty = table.properties.get(i);
                    String fieldName = tableProperty.getName();
                    int cntDistinct = readInt(result.getObject(getCntDist(fieldName)));
                    if (cntDistinct == 0)
                        mvPropValues.mapValue(i, null);
                    if (cntDistinct == 1 && totalCnt == readInt(result.getObject(getCnt(fieldName))))
                        mvPropValues.mapValue(i, tableProperty.type.read(result, syntax, fieldName));
                    mvStatProps.mapValue(i, new PropStat(new Stat(cntDistinct)));
                }
                propValues.set(mvPropValues.immutableValue());
                statProps.set(mvStatProps.immutableValue());

                assert !result.next();
            }
        } catch (Throwable e) {
            handleStatementException(e, statement, firstException);
        }

        afterStatementExecute(firstException, select, null, connection, statement, opOwner, null, -1);
    }
    
    private void checkTableOwner(String table, TableOwner owner) {
        WeakReference<TableOwner> wCurrentOwner = sessionTablesMap.get(table); // не синхронизирована ???
        TableOwner currentOwner;
        if(owner == TableOwner.debug)
            return;
        
        if(wCurrentOwner == null || (currentOwner = wCurrentOwner.get()) == null) {
            if(owner != TableOwner.none)
                ServerLoggers.assertLog(false, "UPDATED RETURNED TABLE : " + table + " " + owner + ", DEBUG INFO : " + sessionDebugInfo.get(table));
        } else {
            if(currentOwner != owner)
                ServerLoggers.assertLog(false, "UPDATED FOREIGN TABLE : " + table + " " + currentOwner + " " + owner + ", DEBUG INFO : " + sessionDebugInfo.get(table));
        }
    }
    private void checkTableOwner(StoredTable table, TableOwner owner) {
        if(table instanceof SessionTable)
            checkTableOwner(table.getName(), owner);
        else
            ServerLoggers.assertLog(owner == TableOwner.global || owner == TableOwner.debug, "THERE SHOULD BE NO OWNER FOR GLOBAL TABLE " + table + " " + owner);
    }
    private void checkTableOwner(ModifyQuery modify) {
        checkTableOwner(modify.table, modify.owner);
    }

    public int deleteRecords(ModifyQuery modify) throws SQLException, SQLHandledException {
        checkTableOwner(modify);
        
        if(modify.isEmpty()) // иначе exception кидает
            return 0;

        return executeDML(modify.getDelete(syntax, contextProvider));
    }

    public int updateRecords(ModifyQuery modify) throws SQLException, SQLHandledException {
        checkTableOwner(modify);
        return executeDML(modify.getUpdate(syntax, contextProvider));
    }

    public int insertSelect(ModifyQuery modify) throws SQLException, SQLHandledException {
        checkTableOwner(modify);
        return executeDML(modify.getInsertSelect(syntax, contextProvider));
    }
    public long insertSessionSelect(SQLExecute execute, final ERunnable out) throws SQLException, SQLHandledException {
        // out.run();

        try {
            return executeDML(execute);
        } catch(Throwable t) {
            Result<Throwable> firstException = new Result<>();
            firstException.set(t);

            if(!isInTransaction() && t instanceof SQLUniqueViolationException)
                runSuppressed(() -> {
                    try {
                        out.run();
                    } catch (Exception e) {
                        throw ExceptionUtils.propagate(e, SQLException.class, SQLHandledException.class);
                    }
                }, firstException);

            finishHandledExceptions(firstException);
            throw new UnsupportedOperationException();
        }

    }

    public long insertSessionSelect(String name, final IQuery<KeyField, PropertyField> query, final QueryEnvironment env, final TableOwner owner) throws SQLException, SQLHandledException {
        return insertSessionSelect(name, query, env, owner, MapFact.EMPTYORDER(), LimitOffset.NOLIMIT);
    }

    public long insertSessionSelect(String name, final IQuery<KeyField, PropertyField> query, final QueryEnvironment env, final TableOwner owner, ImOrderMap<PropertyField, Boolean> ordersTop, LimitOffset limitOffset) throws SQLException, SQLHandledException {
        checkTableOwner(name, owner);
        return insertSessionSelect(ModifyQuery.getInsertSelect(syntax.getSessionTableName(name), query, env, owner, syntax, contextProvider, null, registerSession(name, owner, TableChange.INSERT), ordersTop, limitOffset), () -> query.outSelect(SQLSession.this, env, true));
    }

    public int insertLeftSelect(ModifyQuery modify, boolean updateProps, boolean insertOnlyNotNull) throws SQLException, SQLHandledException {
        checkTableOwner(modify);
//        modify.getInsertLeftQuery(updateProps, insertOnlyNotNull).outSelect(this, modify.env);
        return executeDML(modify.getInsertLeftKeys(syntax, contextProvider, updateProps, insertOnlyNotNull));
    }

    public int modifyRecords(ModifyQuery modify) throws SQLException, SQLHandledException {
        try {
            return modifyRecords(modify, new Result<>());
        } catch (SQLUniqueViolationException e) {
            throw e.raceCondition();
        }
    }

    public int modifyRecords(ModifyQuery modify, Result<Integer> proceeded) throws SQLException, SQLHandledException {
        return modifyRecords(modify, proceeded, false);
    }

    // сначала делает InsertSelect, затем UpdateRecords
    public int modifyRecords(ModifyQuery modify, Result<Integer> proceeded, boolean insertOnlyNotNull) throws SQLException, SQLHandledException {
        if (modify.isEmpty()) { // оптимизация
            proceeded.set(0);
            return 0;
        }

        int result = 0;
        if (modify.table.isSingle()) {
            if (!isRecord(modify.table, MapFact.EMPTY(), modify.getOwner()))
                result = insertSelect(modify);
        } else
            result = insertLeftSelect(modify, false, insertOnlyNotNull);
        int updated = updateRecords(modify);
        proceeded.set(result + updated);
        return result;
    }
    
    @Override
    protected void onClose(OperationOwner owner) throws SQLException {
        lockWrite(owner);
        temporaryTablesLock.lock();

        try {
            sqlSessionMap.remove(this);

            try {
                // unconditionally, because a session holding only slots of the node pool has no connection of its own and its tables would otherwise never be cleaned up
                removeUnusedTemporaryTables(true, owner);
            } finally {
            if(privateConnection !=null) {
                // the pool takes the connection back with its temp tables in it, and hands them to the next session as free and empty. That holds only when the cleanup above went through :
                // it truncates the leftovers one by one and stops at the first failure it can not recover from, and then nothing says those tables are empty. A cancel is enough for that -
                // the close time truncate is registered as the executing statement, so the timeout killer can land right on it, on a perfectly live connection
                // such a connection is discarded instead : its tables go with it, which is what the next session would have assumed anyway
                connectionPool.returnConnection(this, privateConnection, !sessionTablesMap.isEmpty()); // discarded when they are not empty, see above
                privateConnection = null;

                ServerLoggers.assertLog(sessionTablesMap.isEmpty(), "AT CLOSE USED TABLES SHOULD NOT EXIST " + this); // after the connection is dealt with : the assertion throws under -ea
            }
            }
            ServerLoggers.exinfoLog("SQL SESSION CLOSE " + this);
        } finally {
            temporaryTablesLock.unlock();
            unlockWrite();
        }
        
    }

    private static final LRUWSVSMap<Connection, PreParsedStatement, ParsedStatement> statementPool = new LRUWSVSMap<>(LRUUtil.G1);

    public interface ReturnStatement {
        void proceed(PreparedStatement statement, long runTime) throws SQLException;
    }

    private final static ReturnStatement keepStatement = (statement, runTime) -> {
    };

    private final static ReturnStatement closeStatement = (statement, runTime) -> statement.close();

    public static class ParamNum {
        private int paramNum = 1;

        public int get() {
            return paramNum++;
        }
    }
    
    private void checkSessionTables(ImMap<String, ParseInterface> paramObjects) {
        for(ParseInterface paramObject : paramObjects.valueIt()) {
            SessionTable sessionTable = paramObject.getSessionTable();
            if(sessionTable != null)
                checkSessionTable(sessionTable);
        }
    }

    public void checkSessionTables(ImSet<Value> values) {
        for(Value paramObject : values)
            if(paramObject instanceof SessionTable) {
                checkSessionTable((SessionTable) paramObject);
            }
    }

    public void checkSessionTable(SessionTable table) {
        WeakReference<TableOwner> sessionTable = sessionTablesMap.get(table.getName());
        if(!(sessionTable != null && sessionTable.get() != null)) { // одна из возможных причин - DataSession.updateSessionNotChangedEvents
            if(isExplainTemporaryTablesEnabled() && privateConnection != null)
                privateConnection.temporary.outLog(table.getName());
            ServerLoggers.assertLog(false, "USED RETURNED TABLE : " + table.getName() + ", DEBUG INFO : " + sessionDebugInfo.get(table.getName()));
            wasSessionTableAssertion.set(true);
        }
    }
    
    private final static ThreadLocal<Boolean> wasSessionTableAssertion = new ThreadLocal<>();
    public static void checkSessionTableAssertion(Modifier modifier) throws SQLException, SQLHandledException {
        if(wasSessionTableAssertion.get() != null) {
            outModifier("ASSERT", modifier);            
            wasSessionTableAssertion.remove();
        }
    }
    
    public static void outModifier(String info, Modifier modifier) throws SQLException, SQLHandledException {
        ServerLoggers.exInfoLogger.info(info + (modifier instanceof SessionModifier ? ((SessionModifier) modifier).out() : "\nDEFAULT") + "\npropertychanges : " + modifier.getPropertyChanges());
    }

    private PreparedStatement getStatement(SQLCommand command, ImMap<String, ParseInterface> paramObjects, final ExConnection connection, SQLSyntax syntax, DynamicExecEnvSnapshot snapEnv, Result<ReturnStatement> returnStatement, Result<Integer> length) throws SQLException {

        StaticExecuteEnvironment env = command.env;
        boolean poolPrepared = !env.isNoPrepare() && !Settings.get().isDisablePoolPreparedStatements() && command.getString().length() > Settings.get().getQueryPrepareLength();

        checkSessionTables(paramObjects);

        final PreParsedStatement parse = command.preparseStatement(poolPrepared, paramObjects, syntax, isVolatileStats(), snapEnv.getMaterializedQueries(), env.hasRecursion());

        ParsedStatement parsed = null;
        if(poolPrepared)
            parsed = statementPool.get(connection.sql, parse);
        if(parsed==null) {
            parsed = parse.parseStatement(connection.sql, syntax);
            if(poolPrepared) {
                final ParsedStatement fParsed = parsed;
                returnStatement.set((statement, runTime) -> {
                    if(runTime > Settings.get().getQueryPrepareRunTime())
                        statementPool.put(connection.sql, parse, fParsed);
                    else
                        statement.close();
                });
            } else
                returnStatement.set(closeStatement);
        } else
            returnStatement.set(keepStatement);

        try {
            ParamNum paramNum = new ParamNum();
            for (String param : parsed.preparedParams)
                paramObjects.get(param).writeParam(parsed.statement, paramNum, syntax);
        } catch (SQLException e) {
            returnStatement.result.proceed(parsed.statement, 0);
            throw e;
        }

        length.set(parsed.length);
        return parsed.statement;
    }

    private final static BiFunction<String, String, String> addFieldAliases = (key, value) -> value + " AS " + key;
    // вспомогательные методы

    public static String getSelect(SQLSyntax syntax, String fromSelect, ImMap<String, String> keySelect, ImMap<String, String> propertySelect, ImCol<String> whereSelect, int top, int offset) {
        return syntax.getSelect(fromSelect, stringExpr(keySelect, propertySelect), whereSelect.toString(" AND "), "", top > 0 ? String.valueOf(top) : "", offset > 0 ? String.valueOf(offset) : "", false);
    }
    public static String getSelect(SQLSyntax syntax, String fromSelect, ImMap<String, String> keySelect, ImMap<String, String> propertySelect, ImCol<String> whereSelect) {
        return getSelect(syntax, fromSelect, keySelect, propertySelect, whereSelect, MapFact.EMPTYORDER(), "", "");
    }
    public static String getSelect(SQLSyntax syntax, String fromSelect, ImMap<String, String> keySelect, ImMap<String, String> propertySelect, ImCol<String> whereSelect, ImOrderMap<String, CompileOrder> orders, String limit, String offset) {
        return getSelect(syntax, fromSelect, keySelect.toOrderMap(), propertySelect.toOrderMap(), whereSelect, orders, limit, offset);
    }
    public static String getSelect(SQLSyntax syntax, String fromSelect, ImOrderMap<String, String> keySelect, ImOrderMap<String, String> propertySelect, ImCol<String> whereSelect) {
        return getSelect(syntax, fromSelect, keySelect, propertySelect, whereSelect, MapFact.EMPTYORDER(), "", "");
    }
    public static String getSelect(SQLSyntax syntax, String fromSelect, ImOrderMap<String, String> keySelect, ImOrderMap<String, String> propertySelect, ImCol<String> whereSelect, ImOrderMap<String, CompileOrder> orders, String limit, String offset) {
        return syntax.getSelect(fromSelect, stringExpr(keySelect, propertySelect), whereSelect.toString(" AND "), Query.stringOrder(orders, syntax), limit, offset, false);
    }
    public static String stringExpr(ImMap<String, String> keySelect, ImMap<String, String> propertySelect) {
        return stringExpr(keySelect.toOrderMap(), propertySelect.toOrderMap());
    }
    public static String stringExpr(ImOrderMap<String, String> keySelect, ImOrderMap<String, String> propertySelect) {
        
        String expressionString = keySelect.addOrderExcl(propertySelect).toString(addFieldAliases, ",");
        if (expressionString.length() == 0)
            expressionString = "0";
        return expressionString;
    }

/*    public static <T> OrderedMap<String, String> mapNames(Map<T, String> exprs, Map<T, String> names, Result<ImList<T>> order) {
        OrderedMap<String, String> result = new OrderedMap<String, String>();
        if (order.isEmpty())
            for (Map.Entry<T, String> name : names.entrySet()) {
                result.put(name.getValue(), exprs.get(name.getKey()));
                order.add(name.getKey());
            }
        else // для union all
            for (T expr : order)
                result.put(names.get(expr), exprs.get(expr));
        return result;
    }
  */
    public static <T> ImOrderMap<String, String> mapNames(ImMap<T, String> exprs, ImRevMap<T, String> names, Result<ImOrderSet<T>> order) {
        return MapFact.orderMap(exprs, names, order);
    }

    public static ImOrderMap<String, String> mapNames(ImMap<String, String> exprs, Result<ImOrderSet<String>> order) {
        return mapNames(exprs, exprs.keys().toRevMap(), order);
    }

    private final Object activeThreadLock = new Object();
    private WeakLinkedHashSet<Thread> activeThreads = new WeakLinkedHashSet<>(); // set для перестарта соединения и других async системных процессов
    private WeakReference<Thread> lastActiveSyncThread; // чтобы не терялся поток, так как activeThread не синхронизирован

    public Thread getActiveThread() {
        synchronized (activeThreadLock) {
            Thread activeThread = activeThreads.first();
            if(activeThread != null)
                return activeThread;

            return lastActiveSyncThread == null ? null : lastActiveSyncThread.get();
        }
    }

    // on a rejection the acquisition is released here, and only it : unlockRead / unlockWrite would also drop this registration (activeThreads is a set, not a counter, and it is what
    // statement cancellation and the connection restart go through) and the write owner - and both belong to the transaction that is still running on this thread
    private void setActiveThread(OperationOwner owner, Lock acquired) {
        synchronized (activeThreadLock) {
            activeThreads.add(Thread.currentThread()); // не excl, потому как сначала lockWrite берет поток, а потом lockRead
        }

        if(owner != OperationOwner.unknown) {
            try {
                owner.checkThreadSafeAccess(writeOwner);
            } catch (Throwable t) {
                acquired.unlock();
                throw t;
            }
        }
    }

    // the main usage - canceling sql statement of a particular thread
    // the problem is that statement.cancel can cancel the statement of another thread, since this method implementation is not synchronized for connection
    // so we have to guarantee that statement canceling is done for the specific thread
    private void runSyncActiveThread(Thread thread, SQLRunnable runnable) throws SQLException, SQLHandledException {
        synchronized (activeThreadLock) {
            if (activeThreads.contains(thread))
                runnable.run();
        }
    }

    private void dropActiveThread(boolean async) {
        synchronized (activeThreadLock) {
            Thread currentThread = Thread.currentThread();
            activeThreads.remove(currentThread);
            if(!async)
                lastActiveSyncThread = new WeakReference<>(currentThread);
        }
    }

    private void runLockReadOperation(SQLRunnable run) throws SQLException, SQLHandledException {
        if (isClosed())
            return;

        boolean locked = tryLockRead(OperationOwner.unknown);
        if(!locked)
            return;

        try {
            locked = temporaryTablesLock.tryLock();
            if(!locked)
                return;

            try {
                if (isClosed())
                    return;

                if (privateConnection != null) {
                    ServerLoggers.assertLog(!isInTransaction(), "SHOULD NOT BE IN TRANSACTION"); // иначе lockRead не получился бы
                    run.run();
                }
            } finally {
                temporaryTablesLock.unlock();
            }
        } finally {
            unlockRead(true);
        }
    }

    private long getTimeStamp(String table) {
        Long timeStamp = lastReturnedStamp.get(table);
        if(timeStamp == null)
            return 0;
        return timeStamp;
    }

    // the adapter is passed in rather than looked up : the pool whose leftovers this drops belongs to a database, and it still owes them at a moment when no session of that database is live
    public static void cleanTemporaryTables(DataAdapter adapter) throws SQLException, SQLHandledException {

        adapter.tempTablePool.dropPending(); // the node's own leftovers, on a connection of their own : this is the periodic cleaner, and a drop that waits out its lock timeout waits here

        List<TableUsage> notUsedTables = new ArrayList<>();
        Result<Integer> recentlyUsedTables = new Result<>(0);
        long beforeTime = System.currentTimeMillis() - Settings.get().getTempTablesTimeThreshold() * 1000;

        Map<SQLSession, Integer> sessions = new IdentityHashMap<>(sqlSessionMap);

        for(SQLSession sqlSession : sessions.keySet()) {
            sqlSession.readNotUsedTables(notUsedTables, recentlyUsedTables, beforeTime);
        }

        int max = Settings.get().getTempTablesCountThreshold() * sessions.size();
        int tempTablesKeep = max - recentlyUsedTables.result;

        // вырезаем все таблицы кроме "последних" tempTablesKeep
        if(tempTablesKeep < 0)
            tempTablesKeep = 0;

        int size = notUsedTables.size();
        int removeFirst = size - tempTablesKeep;
        if(removeFirst < 0)
            removeFirst = 0;

        ServerLoggers.exInfoLogger.info("CLEAN TEMP TABLES : not used - " + size + ", drop - " + removeFirst + ", max  - " + max + ", used / recently used - " + recentlyUsedTables.result);

        if(removeFirst == 0)
            return;

        Collections.sort(notUsedTables); // least first

        for(int i=0;i<removeFirst;i++) {
            TableUsage usage = notUsedTables.get(i);
            usage.sql.cleanNotUsedTable(usage.table, usage.timeStamp);
        }
    }

    private static class TableUsage implements Comparable<TableUsage> {
        private final SQLSession sql;
        private final String table;
        private final long timeStamp;

        public TableUsage(SQLSession sql, String table, long timeStamp) {
            this.sql = sql;
            this.table = table;
            this.timeStamp = timeStamp;
        }

        @Override
        public int compareTo(TableUsage o) {
            return Long.compare(timeStamp, o.timeStamp);
        }
    }

    // так как нет обращений к базе, собираем таблицы группой, drop'аем таблицы по отдельности


    private void readNotUsedTables(final List<TableUsage> notUsedTables, final Result<Integer> recentlyUsedTables, final long beforeTime) throws SQLException, SQLHandledException {
        runLockReadOperation(() -> {
            if(privateConnection == null) // the session holds nothing of this connection's own - it may hold slots of the node pool, which are not this cleaner's business
                return;
            for(String table : privateConnection.temporary.getTables()) {
                long timeStamp;
                if (!sessionTablesMap.containsKey(table) && (timeStamp = getTimeStamp(table)) < beforeTime)
                    notUsedTables.add(new TableUsage(SQLSession.this, table, timeStamp));
                else
                    recentlyUsedTables.set(recentlyUsedTables.result + 1);
            }
        });
    }

    private void cleanNotUsedTable(final String table, final long timeStamp) throws SQLException, SQLHandledException {
        runLockReadOperation(() -> {
            if(!sessionTablesMap.containsKey(table) && timeStamp == getTimeStamp(table)) { // double check, not used and the same time stamp
                if(privateConnection.temporary.getTables().contains(table)) { // тут теоретически raceCondition'ов может быть очень много
                    // with a working database the only failure here is 42P01 : this runs outside any transaction (a transaction holds the write lock, and the cleaner gives up when it can not
                    // take the read one), and nobody but this session can touch its own temp table. That one used to abort the whole pass and leave the other idle tables to the next run -
                    // now it means what it says, the table is already gone and only its name still has to go
                    // the drop also goes first, so that the name is not forgotten before the table behind it really is - a failure for any other reason (that is, a broken connection) then
                    // leaves both where they were
                    try {
                        dropTemporaryTableFromDB(table);
                    } catch (SQLException e) {
                        if(!syntax.isTableDoesNotExist(e))
                            throw e;
                    }

                    lastReturnedStamp.remove(table);
                    privateConnection.temporary.removeTable(table);
                }
            }
        });
    }

    public static void balanceConnections() {
        try {
            Map<SQLSession, Integer> sessions = new IdentityHashMap<>(sqlSessionMap);

            int connectionsRestart = Math.max((int) Math.round(Settings.get().getPercentBalanceConnections() * sessions.size() / 100), 1);

            ServerLoggers.sqlConnectionLogger.info("Global connections balancing : count - " + sessions.size() + ", balancing : " + connectionsRestart);

            List<ConnectionUsage> usedSQLConnections = new ArrayList<>();

            for(SQLSession session : sessions.keySet()) {
                session.readBalanceConnection(usedSQLConnections);
            }

            Collections.sort(usedSQLConnections); // least first
            // maybe makes sense to check min and max load

            int succeeded = 0;
            for (ConnectionUsage usage : usedSQLConnections) {
                if (usage.sql.balanceConnection(DataAdapter.NeedServer.BEST, false))
                    succeeded++;
                if (succeeded >= connectionsRestart)
                    break;
            }
        } catch (Throwable t) { // временно так, чтобы не останавливался restartConnections никогда
            logger.error("GLOBAL BALANCE CONNECTIONS ERROR", t);
        }
    }

    public static void restartConnections(Result<Double> prevStart) {
        try {
            Double leftFromPrevStart = prevStart.result;

            Map<SQLSession, Integer> sessions = new IdentityHashMap<>(sqlSessionMap);

            double connectionsRestart = Settings.get().getPercentRestartConnections() * sessions.size() / 100;
            connectionsRestart += leftFromPrevStart;
            int removeFirst = (int) Math.round(connectionsRestart);
            leftFromPrevStart = connectionsRestart - removeFirst;

            prevStart.set(leftFromPrevStart);

            ServerLoggers.sqlConnectionLogger.info("Global restart connections : count - " + sessions.size() + ", remove first : " + removeFirst);

            if(removeFirst == 0)
                return;

            List<ConnectionUsage> usedSQLConnections = new ArrayList<>();

            for(SQLSession session : sessions.keySet()) {
                session.readRestartConnection(usedSQLConnections);
            }

            Collections.sort(usedSQLConnections); // least first

            int succeeded = 0;
            for (ConnectionUsage usage : usedSQLConnections) {
                if (usage.sql.restartConnection(usage.score))
                    succeeded++;
                if (succeeded >= removeFirst)
                    break;
            }
        } catch (Throwable t) { // временно так, чтобы не останавливался restartConnections никогда
            logger.error("GLOBAL RESTART CONNECTIONS ERROR", t);
        }
    }

    private static class ConnectionUsage implements Comparable<ConnectionUsage> {
        private final SQLSession sql;
        private final double score;

        public ConnectionUsage(SQLSession sql, double score) {
            this.sql = sql;
            this.score = score;
        }

        @Override
        public int compareTo(ConnectionUsage o) {
            return Double.compare(o.score, score);
        }
    }

    private void readRestartConnection(final List<ConnectionUsage> usedConnections) throws SQLException, SQLHandledException {
        runLockReadOperation(() -> {
            usedConnections.add(new ConnectionUsage(SQLSession.this, getRestartScore(null, false)));
        });
    }

    private void readBalanceConnection(final List<ConnectionUsage> usedConnections) throws SQLException, SQLHandledException {
        runLockReadOperation(() -> {
            usedConnections.add(new ConnectionUsage(SQLSession.this, getBalanceScore()));
        });
    }

    private double getRestartScore(Result<String> description, boolean lockedWrite) throws SQLException {
        Settings settings = Settings.get();

        int usedTablesSize = getSessionTablesCountAll(lockedWrite);

        long currentTime = System.currentTimeMillis();
        long timeStarted = (currentTime - privateConnection.timeStarted);
        long lastTempTablesActivity = (currentTime - privateConnection.lastTempTablesActivity);

        long maxUsedTables = privateConnection.maxTotalSessionTablesCount;

        double timeScore = privateConnection.timeScore;
        double lengthScore = privateConnection.lengthScore;

        double timeStartedAverageMax = settings.getTimeStartedAverageMaxCoeff() * settings.getPeriodRestartConnections() * 1000 * 100.0 / settings.getPercentRestartConnections();

        double usedAntiScore = Math.pow((double) usedTablesSize / (double) settings.getUsedTempRowsAverageMax(), settings.getUsedTempRowsDegree()) -
                Math.pow((double) lastTempTablesActivity / Settings.get().getLastTempTablesActivityAverageMax(), settings.getTimeStartedDegree()); // если не было активности долгое время перестартовываем

        double score = timeScore + lengthScore
                - BaseUtils.max(usedAntiScore, 0.0) +
                Math.pow((double)timeStarted/timeStartedAverageMax, settings.getTimeStartedDegree()) +
                Math.pow((double)maxUsedTables/(double)settings.getMaxUsedTempRowsAverageMax(), settings.getMaxUsedTempRowsDegree());

        if(description != null) {
            int backend = ((PGConnection)privateConnection.sql).getBackendPID();
            description.set("Backend : " + backend + ", Info : (" + contextProvider.getLogInfo()+ "), SCORE : " + score + "(used temp table rows : " + usedTablesSize + ", time started : " + timeStarted + ", max used temp table rows : " + maxUsedTables + ", last temp tables activity : " + lastTempTablesActivity + ", time score : " + timeScore + ", length score : " + lengthScore + ")");
        }

        return score;
    }
    private double getBalanceScore() throws SQLException {
        Settings settings = Settings.get();

        int usedTablesSize = getSessionTablesCountAll(false);

        double usedAntiScore = Math.pow((double) usedTablesSize / (double) settings.getUsedTempRowsAverageMax(), settings.getUsedTempRowsDegree());

        // max load, min temp tables count
        return connectionPool.getLoad(DataAdapter.getServer(privateConnection.sql)) * 1000 - usedAntiScore;
    }

    private boolean balanceConnection(DataAdapter.NeedServer needServer, boolean alreadyLocked) throws SQLException, SQLHandledException {

        // a connection is opened only to move the session to another server : one already on the server asked for has nothing to move - with a single database server that is every session,
        // and the balancing round would open and close a connection for each of them every few seconds. Without the lock (the connection is opened outside it, since that takes a while)
        // the session's connection is read as a hint - it can change or go meanwhile -, and the lock below asks again
        DataAdapter.NeedServer fNeedServer = needServer;
        needServer = (adapter, lsn) -> {
            ExConnection current = privateConnection;
            DataAdapter.Server currentServer = current != null ? DataAdapter.getServer(current.sql) : null;
            if(currentServer == null) // no connection, or one its owner closed since : nothing to move
                return null;
            DataAdapter.Server server = fNeedServer.getServer(adapter, lsn);
            return currentServer.equals(server) ? null : server;
        };

        Connection newConnection = connectionPool.getBalanceConnection(needServer, lsnProvider);
        if(newConnection != null) { // if we are already on that server - return
            boolean locked = alreadyLocked || tryLockWrite(OperationOwner.unknown);
            if(locked) {
                try {
                    // the scheduler scored this session under a read lock that saw a private connection (see runLockReadOperation), and gave that lock up before coming here : a session
                    // holding nothing but slots gives its connection back after any statement in between, so it is asked again under the write lock - the way the periodic restart double
                    // checks. With nothing to move from there is nothing to do, and the connection taken for the move goes back below
                    Connection prevConnection = privateConnection != null ? privateConnection.sql : null;
                    if (prevConnection != null && (alreadyLocked || !DataAdapter.getServer(newConnection).equals(DataAdapter.getServer(prevConnection)))) {
                        EConsumer<Connection, SQLException> cleaner;
                        try {
                            cleaner = restartConnection(newConnection);
                        } catch (Throwable t) { // the move did not happen, so this connection is nobody's - and the session is still on the one it had
                            connectionPool.returnBalanceConnection(newConnection, cn -> {});
                            throw t;
                        }

                        connectionPool.returnBalanceConnection(prevConnection, cleaner);
                        return true;
                    }
                } finally {
                    if(!alreadyLocked)
                        unlockWrite(true);
                }
            }
            connectionPool.returnBalanceConnection(newConnection, cn -> {});
        }
        return false;
    }

    public boolean isRestarting;

    private boolean restartConnection(double score) throws SQLException {
        if(isClosed())
            return false;

        Connection newConnection = connectionPool.newRestartConnection(lsnProvider); // за пределами lockWrite чтобы не задерживать connection

        Boolean newConnectionError = true; // true - error, false - not used but no error, null - used
        try {
            boolean locked = tryLockWrite(OperationOwner.unknown);
            try {
                if(locked)
                    isRestarting = true;
                    
                Result<String> description = new Result<>();
                if(!locked || isClosed() || privateConnection == null || score > getRestartScore(description, true)) { // double check - score упал
                    newConnectionError = false;
                    return false;
                }

                Connection prevConnection = privateConnection.sql;

                long timeRestartStarted = System.currentTimeMillis();

                EConsumer<Connection, SQLException> cleaner;
                try {
                    cleaner = restartConnection(newConnection);
                } catch (Throwable t) {
                    logger.error("RESTART CONNECTION ERROR : " + description.result, t);
                    return false;
                }

                newConnectionError = null;
                // the cleaner drops what the old connection is not taking with it : its temporary tables die with it anyway, but a slot that just moved to another server does not, and the
                // one left behind would be an orphan holding this session's rows
                connectionPool.closeRestartConnection(prevConnection, cleaner); // we want to close the connection, that's the whole idea of restart connection

                privateConnection.timeScore = 0;
                privateConnection.lengthScore = 0;
                long currentTime = System.currentTimeMillis();
                privateConnection.timeStarted = currentTime;
                privateConnection.lastTempTablesActivity = currentTime;
                privateConnection.maxTotalSessionTablesCount = totalSessionTablesCount;

                int newBackend = ((PGConnection)newConnection).getBackendPID();
                ServerLoggers.sqlConnectionLogger.info("RESTART CONNECTION : Time : " + (System.currentTimeMillis() - timeRestartStarted) + ", New : " + newBackend + ", " + description.result);
            } finally {
                if(locked) {
                    isRestarting = false;
                    unlockWrite(true);
                }
            }
        } finally {
            if(newConnectionError != null)
                connectionPool.closeRestartConnection(newConnection, newConnectionError ? null : cn -> {}); // error it's better to close the connection
        }
        return true;
    }

    private boolean hasLocalTables() {
        for(String table : sessionTablesMap.keySet())
            if(!GlobalTempTablePool.isPoolName(table))
                return true;
        return false;
    }

    private EConsumer<Connection, SQLException> restartConnection(Connection newConnection) throws SQLException, SQLHandledException {
        DataAdapter.Server newServer = DataAdapter.getServer(newConnection);
        Connection prevConnection = privateConnection.sql;
        Set<String> movedPoolTables = new HashSet<>();
        Set<String> created = new HashSet<>(); // what the move has put on the new connection so far : a move that does not go through takes it off again
        // a slot of the node pool moves with its session exactly as a table of the connection's own pool does : the same name is created on the new connection and the rows are copied. It has
        // to, because an unlogged relation belongs to ONE server. The move is therefore ONE shape for both kinds - what to copy, copy it, then clean up the side being left - and the whole of
        // the difference is that a slot has something to say that a temporary table does not. Where its record lives is what decides that : a temporary table's is the inventory of this same
        // ExConnection, which comes along with it, so there is nothing to announce and its dead rows are reset here and now; a slot's is the node pool's, which stays where it is, so its
        // server and its debt are told to the pool below - after the switch, and only for what was actually copied
        //
        // the rows are read with this session's ordinary statements, and an ordinary statement ends in tryCommon - which gives the private connection back when the session holds nothing but
        // slots. That is the very connection being copied from, so it is held for the length of the move the way lockNeedPrivate holds it
        explicitNeedPrivate++;
        try {
            for(final String table : sessionTablesMap.keySet()) {
                // both questions are asked of both kinds. A name whose table no longer exists has nothing to migrate, and its owner returns it as usual (see evictNotExistingTable); and a name
                // the new connection already reads needs no copy - which for a slot means the same server, since it is permanent and server wide, and for a temporary table is never, since it
                // belongs to the backend being left. isOn answers exactly that for both : a name the node pool does not own is on no server of its
                TemporaryTableStruct struct = getStruct(table);
                if(struct == null || adapter.tempTablePool.isOn(table, newServer))
                    continue;

                // nothing is dropped on the way in. The name may already be on the new server - a hand, or another node's take-over of this one's number, may have left it there - and then the
                // create fails and the whole move is off, with every table still where it was. That is deliberately all it does : the alternative, dropping whatever carries that name first,
                // would be silent loss of the very table being moved the day two Server objects turn out to address one database
                uploadTableToConnection(table, struct, newConnection, created, OperationOwner.unknown);

                if(GlobalTempTablePool.isPoolName(table))
                    // where the two genuinely part company : a slot has a RECORD of which server it is on, and a copy left behind on the old one, and neither is this connection's to carry.
                    // Both are dealt with below, once the session is actually there - where a temporary table has nothing to say, its own inventory having come along with the ExConnection
                    movedPoolTables.add(table);
                else
                    privateConnection.temporary.resetStorage(table); // it is a brand new relation on the new connection
            }
            // on the new connection while the session is still on the old one : it is the last thing here that can fail, and nothing is switched over until it has not
            privateConnection.updateContext(true, contextProvider, syntax, newConnection);
        } catch (Throwable t) {
            // the move is off, and physically so : what it had already created on the new connection comes off again. Left there, a slot's copy sits under a name the pool records on the old
            // server, and every later move of that slot here fails on it - a temporary table's sits on a backend that goes back to the pool with an inventory that does not know it
            dropPoolCopies(newConnection, created);
            throw t;
        } finally {
            explicitNeedPrivate--;
        }

        Set<String> tables = new HashSet<>(privateConnection.temporary.getTables());
        for(String table : tables)
            if(!sessionTablesMap.containsKey(table)) { // not used
                lastReturnedStamp.remove(table);
                privateConnection.temporary.removeTable(table);
            }
        // nothing below can throw, so the session, the pool and the database say the same thing from here on : the session is on the new server, the slot is recorded there, and that is
        // where its table is
        privateConnection.sql = newConnection;
        for(String table : movedPoolTables) {
            adapter.tempTablePool.moved(table, newServer);
            adapter.tempTablePool.resetStorage(table); // it is a brand new relation on the new server
        }

        // the copy the session is leaving behind, dropped right here on the connection being left rather than by its cleaner : the pool runs a cleaner only for a connection it keeps, and a
        // connection it closes instead takes its temporary tables with it - but not a slot's copy, which is a permanent relation, and would stay on that server under a name the pool now
        // records on this one
        dropPoolCopies(prevConnection, movedPoolTables);

        return getCleaner(tables, syntax);
    }

    // tables a move has no further use for on that connection - copies of slots that are accounted for on another server, or what a move that did not go through had put down - so the only
    // thing to do with them is to get rid of them. Allowed to fail without stopping anything : what a failed drop leaves is an orphan of the kind the next start of the node sweeps
    private void dropPoolCopies(Connection connection, Set<String> tables) {
        for(String table : tables)
            try {
                dropTemporaryTableFromDB(connection, syntax, table, OperationOwner.unknown);
            } catch (Throwable t) {
                ServerLoggers.serviceLogger.info("GLOBAL TEMP TABLE POOL : left a copy of " + table + " behind : " + t.getMessage());
            }
    }

    public static EConsumer<Connection, SQLException> getCleaner(Set<String> tables, SQLSyntax syntax) {
        return connection -> {
            for(String table : tables)
                dropTemporaryTableFromDB(connection, syntax, table, OperationOwner.unknown);
        };
    }

    // чисто для миграции таблиц, небольшой copy paste, но из-за error-handling'а и locking'а делать рефакторинг себе дороже
    private void createTable(Connection connection, String table, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, boolean global, OperationOwner owner) throws SQLException {
        Pair<String, StaticExecuteEnvironment> result = getCreateDDL(table, keys, properties, syntax, global);
        executeDDL(result, connection, typePool, owner);
    }
    private static void createTemporaryTable(Connection connection, TypePool typePool, SQLSyntax syntax, String table, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, OperationOwner owner) throws SQLException {
        Pair<String, StaticExecuteEnvironment> result = getCreateDDL(table, keys, properties, syntax);
        executeDDL(result, connection, typePool, owner);
    }
    public static void dropTemporaryTableFromDB(Connection connection, SQLSyntax syntax, String table, OperationOwner owner) throws SQLException {
        Pair<String, StaticExecuteEnvironment> result = getDropDDL(table, syntax);
        executeDDL(result, connection, NOTYPES, owner);
    }
    private void analyzeSessionTable(Connection connection, String table, OperationOwner owner) throws SQLException {
        analyzeSessionTable(table, connection, typePool, syntax, owner);
    }
    private static void analyzeSessionTable(String table, Connection connection, TypePool typePool, SQLSyntax syntax, OperationOwner owner) throws SQLException {
        Pair<String, StaticExecuteEnvironment> ddl = getAnalyzeSessionTableDDL(table, syntax);
        executeDDL(ddl, connection, typePool, owner);
    }

    private static void executeDDL(Pair<String, StaticExecuteEnvironment> result, Connection connection, TypePool typePool, OperationOwner owner) throws SQLException {
        String command = result.first;
        StaticExecuteEnvironment env = result.second;

        Statement statement = null;

        Result<Throwable> firstException = new Result<>();
        Object prevEnvState = null;
        try {
            prevEnvState = env.before(connection, typePool, command, owner);

            statement = createSingleStatement(connection);

            statement.execute(command);

        } catch (Throwable e) {
            logger.error(statement == null ? "PREPARING STATEMENT" : statement.toString() + " " + e.getMessage());
            firstException.set(e);
        }

        afterStatementExecute(connection, typePool, owner, result, statement, firstException, prevEnvState);
    }
    public void insertSessionBatchRecords(Connection connection, String table, ImMap<ImMap<KeyField, Object>, ImMap<PropertyField, Object>> rows, OperationOwner opOwner) throws SQLException {
        insertBatchRecords(connection, typePool, syntax, table, rows, opOwner);
    }
    private static void insertBatchRecords(final Connection connection, final TypePool typePool, SQLSyntax syntax, String table, ImMap<ImMap<KeyField, Object>, ImMap<PropertyField, Object>> rows, final OperationOwner opOwner) throws SQLException {
        if(rows.isEmpty())
            return;

        table = syntax.getSessionTableName(table);
        Parser<Object, Object> parser = dataParser;
                
        ImOrderSet<KeyField> keys = rows.getKey(0).keys().toOrderSet();
        ImOrderSet<PropertyField> properties = rows.getValue(0).keys().toOrderSet();

        final Pair<String, StaticExecuteEnvironment> dml = getInsertDML(table, keys, properties, syntax);

        PreparedStatement statement = null;

        Result<Throwable> firstException = new Result<>();
        Object prevEnvState = null;
        try {
            prevEnvState = dml.second.before(connection, typePool, dml.first, opOwner);

            statement = connection.prepareStatement(dml.first);
            insertBatch(statement, keys, rows, parser, properties, syntax);

        } catch (Throwable e) {
            logger.error(statement == null ? "PREPARING STATEMENT" : statement.toString() + " " + e.getMessage());
            firstException.set(e);
        }

        afterStatementExecute(connection, typePool, opOwner, dml, statement, firstException, prevEnvState);
    }

    private static void afterStatementExecute(final Connection connection, final TypePool typePool, final OperationOwner opOwner, final Pair<String, StaticExecuteEnvironment> dml, final Statement statement, Result<Throwable> firstException, final Object prevEnvState) throws SQLException {
        if (statement != null) {
            runSuppressed(statement::close, firstException);
        }

        runSuppressed(() -> dml.second.after(connection, typePool, dml.first, opOwner, prevEnvState), firstException);

        finishExceptions(firstException);
    }

    // created is told the name as soon as the table is there, before a row is copied : a copy that fails half way has still created it, and the caller cleans up by that set
    private void uploadTableToConnection(final String table, TemporaryTableStruct fieldStruct, final Connection sqlTo, Set<String> created, final OperationOwner owner) throws SQLException, SQLHandledException {
        uploadTableToConnection(table, fieldStruct.keys, fieldStruct.properties, sqlTo, created, owner);
    }

    // which kind to create is the name's to say, not the caller's : it is the same answer isPoolName gives everywhere else
    private void uploadTableToConnection(final String table, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, final Connection sqlTo, Set<String> created, final OperationOwner owner) throws SQLException, SQLHandledException {
        createTable(sqlTo, table, keys, properties, GlobalTempTablePool.isPoolName(table), owner);
        created.add(table);

        final Result<Integer> proceeded = new Result<>(0);
        ResultHandler<KeyField, PropertyField> reader = new ReadBatchResultHandler<KeyField, PropertyField>(10000) {
            public void start() {
            }

            public void proceedBatch(ImOrderMap<ImMap<KeyField, Object>, ImMap<PropertyField, Object>> batch) throws SQLException {
                try {
                    insertSessionBatchRecords(sqlTo, table, batch.getMap(), owner);
                } catch (SQLException e) {
                    // a failure of the OTHER connection, thrown from inside a statement of this one. Left as it is, handle() reads its state as this session's own connection having closed,
                    // and outside a transaction executeCommand answers that by running the statement again - which reads the table again and fails on the same dead connection again, without
                    // end. Stripped of its state it is what it is, a failure of the copy, and the move is off
                    throw new SQLException("copying " + table + " to the new connection failed", e);
                }
                proceeded.set(proceeded.result + batch.size());
            }
        };

        readData(table, keys, properties, reader, owner);

        analyzeSessionTable(sqlTo, table, owner);
    }

    private static TypePool NOTYPES = new TypePool() {
        public void ensureRecursion(Object types) {
            throw new UnsupportedOperationException();
        }
        public void ensureConcType(ConcatenateType concType) {
            throw new UnsupportedOperationException();
        }
        public void ensureSafeCast(Pair<Type, Integer> type) {
            throw new UnsupportedOperationException();
        }
        public void ensureGroupAggOrder(Pair<GroupType, ImList<Type>> groupAggOrder) {
            throw new UnsupportedOperationException();
        }
        public void ensureTypeFunc(Pair<TypeFunc, Type> tf) {
            throw new UnsupportedOperationException();
        }
        public void ensureArrayClass(ArrayClass arrayClass) {
            throw new UnsupportedOperationException();
        }
    };
    public static void uploadTableToConnection(final String table, SQLSyntax syntax, final JDBCTable tableData, final Connection sqlTo, final OperationOwner owner) throws SQLException {
        final KeyField keyCount = new KeyField("row", ValueExpr.COUNTCLASS);
        final ImRevMap<String, PropertyField> properties = tableData.fields.getSet().mapRevValues((String value) -> {
            if (!syntax.isFieldName(value))
                throw new RuntimeException("Column name of a table file is not an SQL column name: " + value);
            return new PropertyField(value, tableData.fieldTypes.get(value));
        });
        
        TypePool typePool = NOTYPES; 
        
        createTemporaryTable(sqlTo, typePool, syntax,  table, SetFact.singletonOrder(keyCount), properties.valuesSet(), owner);

        insertBatchRecords(sqlTo, typePool, syntax, table, tableData.set.toIndexedMap().mapKeyValues(value -> MapFact.singleton(keyCount, value), properties::crossJoin), owner);

        analyzeSessionTable(table, sqlTo, typePool, syntax, owner);
    }

    private void readData(String table, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, ResultHandler<KeyField, PropertyField> reader, OperationOwner owner) throws SQLException, SQLHandledException {
        ImRevMap<KeyField, String> keyNames = keys.getSet().mapRevValues(Field.nameGetter());
        ImRevMap<PropertyField, String> propNames = properties.mapRevValues(Field.nameGetter());

        ImRevMap<String, KeyField> revKeyNames = keyNames.reverse();
        ImRevMap<String, PropertyField> revPropNames = propNames.reverse();
        String select = "SELECT " + SQLSession.stringExpr(revKeyNames.mapValues(Field.nameGetter(syntax)),
                revPropNames.mapValues(Field.nameGetter(syntax))) + " FROM " + syntax.getSessionTableName(table);

        executeSelect(select, owner, StaticExecuteEnvironmentImpl.EMPTY, keyNames, revKeyNames.mapValues(Field.fnTypeGetter()), propNames, revPropNames.mapValues(Field.fnTypeGetter()), reader);
    }

    @Override
    public void close() throws SQLException {
        explicitClose();
    }

    public Integer getTransactTimeouts() {
        return attemptCountMap.get(SQLTimeoutException.ADJUSTTRANSTIMEOUT);
    }

    public void registerNeedSavePoint() {
        connectionPool.registerNeedSavePoint();
    }

    public void unregisterNeedSavePoint() {
        connectionPool.unregisterNeedSavePoint();
    }

    public boolean registerUseSavePoint() {
        return connectionPool.registerUseSavePoint();
    }

    public void unregisterUseSavePoint() {
        connectionPool.unregisterUseSavePoint();
    }
}
