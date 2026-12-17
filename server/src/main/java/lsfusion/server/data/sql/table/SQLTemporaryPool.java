package lsfusion.server.data.sql.table;

import lsfusion.base.Pair;
import lsfusion.base.Result;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.heavy.concurrent.weak.ConcurrentIdentityWeakHashSet;
import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.server.base.caches.CacheStats;
import lsfusion.server.base.controller.stack.ExecutionStackAspect;
import lsfusion.server.base.controller.thread.AssertSynchronized;
import lsfusion.server.data.OperationOwner;
import lsfusion.server.data.sql.SQLSession;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.table.FillTemporaryTable;
import lsfusion.server.data.table.KeyField;
import lsfusion.server.data.table.PropertyField;
import lsfusion.server.data.table.TableOwner;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.log.ServerLoggers;
import org.apache.commons.collections.Buffer;
import org.apache.commons.collections.BufferUtils;
import org.apache.commons.collections.buffer.CircularFifoBuffer;

import java.lang.ref.WeakReference;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;

// выделяется в отдельный объект так как синхронизироваться должен
// an inventory of what this connection created, by shape : whether one of them is free is answered elsewhere, by the calling session's sessionTablesMap
public class SQLTemporaryPool {
    private final Map<TemporaryTableStruct, Set<String>> tables = MapFact.mAddRemoveMap();
    private final Map<String, TemporaryTableStruct> structs = MapFact.mAddRemoveMap(); // чтобы удалять таблицы, не имея структры
    // the rows the emptyings of that table left dead since its storage was last reset - what one owner hands over to the next, not what an owner does to the table while it holds it.
    // Inside a transaction the VACUUM that would reclaim them can not run, and autovacuum does not reach another backend's temporary relations, so a table that is only ever emptied
    // with a DELETE would grow for the whole life of the connection, heap and primary key alike. Past a threshold the emptying goes back to TRUNCATE, which resets the storage :
    // one strong lock once in a while instead of unbounded growth.
    // Concurrent : the fill reads it (see analyzedRows), and holds no temporaryTables.lock
    private final Map<String, Long> deadRows = MapFact.getGlobalConcurrentHashMap();
    // the rows that table had at its last ANALYZE since its storage was last reset, and the rows its emptyings had left dead by then (analyzedDeadRows) : with
    // Settings.analyzeTempTablesOnStatChange on, once there is one, an empty fill is not analyzed, and a filled one only when the statistics of its row count
    // (TemporaryTableStruct.getDBStatistics, what SessionTable.updateStatistics compares) differ from the ones at that ANALYZE, or the planner's estimate of its rows has grown to
    // statDegree times them, or the fill is made to give the table new statistics (FillTemporaryTable.refreshesStatistics) - see SQLSession.analyzeFilledSessionTable, and
    // GlobalTempTablePool.Slot for a table of the node's pool.
    // On postgres an ANALYZE rewrites the table's rows of pg_statistic - outside a transaction a catalog change of its own for a logical decoder -, while the row count it writes into
    // pg_class stays put until the storage is reset : DELETE leaves pg_class alone, TRUNCATE and VACUUM reset this record. The planner scales that row count by the pages the table has
    // now, and the dead rows add pages - inside a transaction, where nothing reclaims them, and after it until the VACUUM -, so with them left out a table of a couple of hundred rows
    // refilled inside one long transaction, or right after it, would be taken for tens of thousands. Counted, they give that estimate - the row count of the ANALYZE times the growth of
    // the rows with the dead ones since -, kept under about statDegree times the rows for rows of a similar width - counted by rows, while the planner counts pages; the two statistics
    // compared apart would let their errors multiply. What goes stale - the distribution of another owner's values, the tables being shared by shape, the row count within its
    // statistics, the rows of another width, the pages of a table of a page or two, the pages an owner's own updates add, the storage a rollback brings back, an empty table taken for a
    // filled one - costs an estimate, not a result.
    // Concurrent : the fill holds no temporaryTables.lock, and a session's fills can run at once under its read lock
    private final Map<String, Long> analyzedRows = MapFact.getGlobalConcurrentHashMap();
    private final Map<String, Long> analyzedDeadRows = MapFact.getGlobalConcurrentHashMap();
    private int counter = 0;

    public SQLTemporaryPool() {
        log = BufferUtils.synchronizedBuffer(new CircularFifoBuffer(Settings.get().getExplainTemporaryTablesLogSize()));
        allLogs.add(log);
    }
    public final Buffer log;
    private static final ConcurrentIdentityWeakHashSet<Buffer> allLogs = new ConcurrentIdentityWeakHashSet<>();
    public static void removeAllLogs() {
        for(Buffer log : allLogs)
            log.clear();
    }
    public void addLog(String log, String table, OperationOwner owner) {
        this.log.add(new Pair<>(table, SQLSession.getCurrentTimeStamp() + " " + log + " " + owner + " " + ExecutionStackAspect.getExStackTrace()));
    }
    public void outLog(String table) {
        ServerLoggers.sqlHandLogger.info("TABLE DUMP: " + table);
        for (Object ff : log) {
            Pair<String, String> pff = (Pair<String, String>) ff;
            if(pff.first == null || pff.first.equals(table))
                ServerLoggers.sqlHandLogger.info(pff.second);
        }
    }

    public int getCounter() {
        return counter;
    }

    // SQLSession.assertLock, or the fill
    public long getDeadRows(String table) {
        return deadRows.getOrDefault(table, 0L);
    }
    // SQLSession.assertLock
    public void addDeadRows(String table, long rows) {
        deadRows.merge(table, rows, Long::sum);
    }
    // the fill : see analyzedRows
    public long getAnalyzedRows(String table) {
        return analyzedRows.getOrDefault(table, 0L);
    }
    public long getAnalyzedDeadRows(String table) {
        return analyzedDeadRows.getOrDefault(table, 0L);
    }
    public void setAnalyzedRows(String table, long rows, long dead) {
        if(rows > 0) {
            analyzedRows.put(table, rows);
            analyzedDeadRows.put(table, dead);
        } else { // nothing recorded, the same as an empty table analyzed
            analyzedRows.remove(table);
            analyzedDeadRows.remove(table);
        }
    }
    // SQLSession.assertLock : a TRUNCATE, a VACUUM or a new relation - what the emptyings left dead is gone, and what an ANALYZE wrote into pg_class with it
    public void resetStorage(String table) {
        deadRows.remove(table);
        analyzedRows.remove(table);
        analyzedDeadRows.remove(table);
    }

    public void setCounter(int counter) {
        this.counter = counter;
    }

    public boolean isEmpty() {
        return tables.isEmpty();
    }
    
    public void checkAliveTables(SQLSession session, Map<String, WeakReference<TableOwner>> used) {
        try {
            ServerLoggers.sqlLogger.info("START " + SQLSession.getCurrentTimeStamp() + " " + session);
            for(Map.Entry<TemporaryTableStruct, Set<String>> table : tables.entrySet())
                for(String tab : table.getValue()) {
//                    if(!used.containsKey(tab)) {
                        ServerLoggers.sqlLogger.info("CHECK "  + SQLSession.getCurrentTimeStamp() + " " + tab + " " + session);
                        session.debugExecute("INSERT INTO " + session.syntax.getSessionTableName(tab) + " SELECT * FROM " + session.syntax.getSessionTableName(tab) + " WHERE 1 > 2");
                    }
            ServerLoggers.sqlLogger.info("FINISHED " + SQLSession.getCurrentTimeStamp() + " " + session);
        } catch (SQLException e) {
            e = e;
        }
    }

    // SQLSession.assertLock : temporaryTables.lock + read
    @AssertSynchronized
    public String getTable(SQLSession session, TemporaryTableStruct fieldStruct, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, Map<String, WeakReference<TableOwner>> used, Map<String, String> debugInfo, Result<Boolean> isNew, TableOwner owner, OperationOwner opOwner) throws SQLException { //, Map<String, String> usedStacks
        Set<String> matchTables = tables.get(fieldStruct);
        if(matchTables==null) {
            matchTables = SetFact.mAddRemoveSet();
            tables.put(fieldStruct, matchTables);
        }

        for(String matchTable : matchTables) // ищем нужную таблицу
            if(!used.containsKey(matchTable)) { // если не используется
                assert !used.containsKey(matchTable);
                used.put(matchTable, new WeakReference<>(owner));
                debugInfo.put(matchTable, owner.getDebugInfo());
//                session.truncate(matchTable); // удаляем старые данные
//                if(session.getCount(matchTable, opOwner) != 0) {
//                    ServerLoggers.assertLog(false, "TEMPORARY TABLE NOT EMPTY");
//                    session.truncateSession(matchTable, opOwner, TableOwner.none);
//                }
                // падает, когда происходит, создание таблицы за пределами транзакции, затем внутри делается drop, и не делается rollDrop - зависли хинты (си. clearHints), или асинхронно кто-то влазит в транзакцию
                ServerLoggers.assertLog(!Settings.get().isCheckSessionCount() || session.getSessionCount(matchTable, opOwner) == 0, "SESSION TABLE SHOULD BE EMPTY AT CACHE"); // !!! после used потому как выполняет sql, и например может выполнится tryCommon который вернет privateConnection
//                SQLSession.addUsed(matchTable, owner, used, usedStacks);
                isNew.set(false);
                CacheStats.incrementHit(CacheStats.CacheType.TEMP_TABLE);
                session.logTempTable(SQLSession.TempTableOperation.HIT, matchTable, null);
                return matchTable;
            }

        // если нет, "создаем" таблицу
        CacheStats.incrementMissed(CacheStats.CacheType.TEMP_TABLE);
        String missReason = session.logTempTables() ? (matchTables.isEmpty() ? "reason=no table of that shape" : "reason=all " + matchTables.size() + " of that shape are owned") : null;
        String table = getTableName(counter);
        assert !used.containsKey(table);
        used.put(table, new WeakReference<>(owner)); // до всех sql, см. выше
        debugInfo.put(table, owner.getDebugInfo());
        session.createTemporaryTable(table, keys, properties, opOwner);
        counter++;
        //        SQLSession.addUsed(table, owner, used, usedStacks);
        matchTables.add(table);
        isNew.set(true);
        structs.put(table, fieldStruct);
        session.logTempTable(SQLSession.TempTableOperation.MISS, table, missReason);
        return table;
    }

    public String getTableName(int count) {
        return "t_" + count;
    }

    // assert synchronized
    public Set<String> getTables() {
        return structs.keySet();
    }

    // assert synchronized
    public TemporaryTableStruct getStruct(String table) {
        return structs.get(table);
    }

    // lockRead, нет temporaryTables.lock
    public void fillData(SQLSession session, FillTemporaryTable data, Long count, Result<Long> resultActual, String table, OperationOwner owner) throws SQLException, SQLHandledException {

        Long actual = data.fill(table); // заполняем
        assert (actual!=null)==(count==null);
        long rows = count == null ? actual : count;
        if(session.syntax.supportsAnalyzeSessionTable())
            session.analyzeFilledSessionTable(table, data, rows, owner);
        resultActual.set(rows);
    }

    @AssertSynchronized
    public void removeTable(String table) { // SQLSession.assertLock - либо temporaryTables.lock() + lockRead либо lockWrite
        resetStorage(table);
        TemporaryTableStruct fieldStruct = structs.remove(table);
        if(fieldStruct == null) // idempotent : the name can be removed twice - the failure branch of the return drops it from the pool without touching transactionTables, and then the rollback compensation repeats it (see SQLSession.rollbackTransaction)
            return;

        Set<String> structTables = tables.get(fieldStruct);
        structTables.remove(table);
        if(structTables.isEmpty())
            tables.remove(fieldStruct);
    }
}
