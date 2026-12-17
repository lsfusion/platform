package lsfusion.server.data.sql.table;

import lsfusion.base.BaseUtils;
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
import lsfusion.server.data.stat.Stat;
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
public class SQLTemporaryPool {
    private final Map<FieldStruct, Set<String>> tables = MapFact.mAddRemoveMap();
    // the rows the emptyings of a table with DELETE left dead since its storage was last reset (a TRUNCATE, a VACUUM, a new relation) : see SQLSession.truncateSession.
    // Concurrent : the fill reads it (see analyzedRows), and holds no temporaryTables.lock
    private final Map<String, Long> deadRows = MapFact.getGlobalConcurrentHashMap();
    // the rows a table had at its last ANALYZE since its storage was last reset, and the rows its emptyings had left dead by then (analyzedDeadRows) : with
    // Settings.analyzeTempTablesOnStatChange on, once there is one, an empty fill is not analyzed, and a filled one only when the statistics of its row count (getDBStatistics, what
    // SessionTable.updateStatistics compares) differ from the ones at that ANALYZE, or the planner's estimate of its rows has grown to statDegree times them, or the fill is made to give
    // the table new statistics (FillTemporaryTable.refreshesStatistics) - see fillData. A DELETE leaves pg_class alone, TRUNCATE and VACUUM reset this record. The planner scales the row
    // count of that ANALYZE by the pages the table has now, and the dead rows add pages - inside a transaction, where nothing reclaims them, and after it until the VACUUM -, so with
    // them left out a table of a couple of hundred rows refilled inside one long transaction, or right after it, would be taken for tens of thousands. Counted, they give that estimate -
    // the row count of the ANALYZE times the growth of the rows with the dead ones since -, kept under about statDegree times the rows for rows of a similar width - counted by rows,
    // while the planner counts pages. What goes stale - the distribution of another owner's values, the tables being shared by shape, the row count within its statistics, the rows of
    // another width, the pages of a table of a page or two, the pages an owner's own updates add, the statistics a rollback takes back - costs an estimate, not a result. Concurrent :
    // the fill holds no temporaryTables.lock, and a session's fills can run at once under its read lock
    private final Map<String, Long> analyzedRows = MapFact.getGlobalConcurrentHashMap();
    private final Map<String, Long> analyzedDeadRows = MapFact.getGlobalConcurrentHashMap();
    private final Map<String, FieldStruct> structs = MapFact.mAddRemoveMap(); // чтобы удалять таблицы, не имея структры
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

    public void setCounter(int counter) {
        this.counter = counter;
    }

    public boolean isEmpty() {
        return tables.isEmpty();
    }
    
    public void checkAliveTables(SQLSession session, Map<String, WeakReference<TableOwner>> used) {
        try {
            System.out.println("START " + SQLSession.getCurrentTimeStamp() + " " + session);
            for(Map.Entry<FieldStruct, Set<String>> table : tables.entrySet())
                for(String tab : table.getValue()) {
//                    if(!used.containsKey(tab)) {
                        System.out.println("CHECK "  + SQLSession.getCurrentTimeStamp() + " " + tab + " " + session);
                        session.debugExecute("INSERT INTO " + session.syntax.getSessionTableName(tab) + " SELECT * FROM " + session.syntax.getSessionTableName(tab) + " WHERE 1 > 2");
                    }
            System.out.println("FINISHED " + SQLSession.getCurrentTimeStamp() + " " + session);
        } catch (SQLException e) {
            e = e;
        }
    }

    // SQLSession.assertLock : temporaryTables.lock + read
    @AssertSynchronized
    public String getTable(SQLSession session, ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, Integer count, Map<String, WeakReference<TableOwner>> used, Map<String, String> debugInfo, Result<Boolean> isNew, TableOwner owner, OperationOwner opOwner) throws SQLException { //, Map<String, String> usedStacks
        FieldStruct fieldStruct = new FieldStruct(keys, properties, count);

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
                return matchTable;
            }

        // если нет, "создаем" таблицу
        CacheStats.incrementMissed(CacheStats.CacheType.TEMP_TABLE);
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
    public FieldStruct getStruct(String table) {
        return structs.get(table);
    }

    // lockRead, нет temporaryTables.lock
    public void fillData(SQLSession session, FillTemporaryTable data, Integer count, Result<Integer> resultActual, String table, OperationOwner owner) throws SQLException, SQLHandledException {

        Integer actual = data.fill(table); // заполняем
        assert (actual!=null)==(count==null);
        if(session.syntax.supportsAnalyzeSessionTable()) {
            if (!Settings.get().isAnalyzeTempTablesOnStatChange() && Settings.get().isAutoAnalyzeTempStats())
                session.analyzeSessionTable(table, owner);
            else { // autoAnalyzeTempStats off means this rule as well : its own branch was never finished
                // see analyzedRows. Nothing recorded and an empty table analyzed are the same thing to a filled one : the planner has no row count of a filled table to go by. With
                // nothing recorded an empty fill is analyzed too : after a TRUNCATE the planner would take the table for ten pages (PostgreSQL 14+ trusts an ANALYZE of no rows
                // instead), and an ANALYZE of no rows writes no pg_statistic, so it takes no transaction id of its own. Nothing is recorded while the rule is off : once it is on, the
                // first fill of a table is analyzed
                Integer rows = count != null ? count : actual; // null only where the assertion above does not hold : the fill is then analyzed
                long last = analyzedRows.getOrDefault(table, 0L);
                long dead = getDeadRows(table);
                // the planner's estimate : the rows of that ANALYZE per its pages times the pages now, which grow with the rows and the dead ones alike. It never falls under the rows by
                // a step of their statistics - the dead rows only grow until the storage is reset -, so only its growth is checked
                if(!(rows != null && last > 0 && (rows == 0 || !data.refreshesStatistics() && getDBStatistics(rows).equals(getDBStatistics((int) last))
                        && (double) last * (dead + rows) / (analyzedDeadRows.getOrDefault(table, 0L) + last) < (double) rows * Settings.get().getStatDegree()))) {
                    session.analyzeSessionTable(table, owner);
                    setAnalyzedRows(table, rows != null ? rows : 0, dead);
                }
            }
        }
        if(count==null)
            resultActual.set(actual);
        else
            resultActual.set(count);
    }

    public void addDeadRows(String table, long rows) {
        deadRows.merge(table, rows, Long::sum);
    }
    public long getDeadRows(String table) {
        return deadRows.getOrDefault(table, 0L);
    }
    private void setAnalyzedRows(String table, long rows, long dead) {
        if(rows > 0) {
            analyzedRows.put(table, rows);
            analyzedDeadRows.put(table, dead);
        } else { // nothing recorded, the same as an empty table analyzed
            analyzedRows.remove(table);
            analyzedDeadRows.remove(table);
        }
    }
    // a TRUNCATE, a VACUUM or a new relation : what the emptyings left dead is gone, and what an ANALYZE wrote into pg_class with it
    public void resetStorage(String table) {
        deadRows.remove(table);
        analyzedRows.remove(table);
        analyzedDeadRows.remove(table);
    }

    @AssertSynchronized
    public void removeTable(String table) { // SQLSession.assertLock - либо temporaryTables.lock() + lockRead либо lockWrite
        resetStorage(table);
        FieldStruct fieldStruct = structs.remove(table);
        Set<String> structTables = tables.get(fieldStruct);
        structTables.remove(table);
        if(structTables.isEmpty())
            tables.remove(fieldStruct);
    }

    public static class FieldStruct {

        public final ImOrderSet<KeyField> keys;
        public final ImSet<PropertyField> properties;

        private final Object statistics;

        public FieldStruct(ImOrderSet<KeyField> keys, ImSet<PropertyField> properties, Integer count) {
            this.keys = keys;
            this.properties = properties;

            if(Settings.get().isAutoAnalyzeTempStats() || count==null)
                this.statistics = null;
            else
                this.statistics = getDBStatistics(count);
        }

        @Override
        public boolean equals(Object o) {
            return this == o || o instanceof FieldStruct && keys.equals(((FieldStruct) o).keys) && properties.equals(((FieldStruct) o).properties) && BaseUtils.nullEquals(statistics, ((FieldStruct) o).statistics);

        }

        @Override
        public int hashCode() {
            return 31 * (31 * keys.hashCode() + properties.hashCode()) + BaseUtils.nullHash(statistics);
        }
    }

    public static Object getDBStatistics(int count) {
        return new Stat(count);
    }
}
