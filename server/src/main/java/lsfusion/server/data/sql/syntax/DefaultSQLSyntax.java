package lsfusion.server.data.sql.syntax;

import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.interop.form.property.ExtInt;
import lsfusion.server.data.expr.formula.SQLSyntaxType;
import lsfusion.server.data.query.exec.MStaticExecuteEnvironment;
import lsfusion.server.data.table.SessionTable;
import lsfusion.server.data.type.ConcatenateType;
import lsfusion.server.data.type.FunctionType;
import lsfusion.server.data.type.Type;
import lsfusion.server.data.type.exec.EnsureTypeEnvironment;
import lsfusion.server.data.type.exec.TypeEnvironment;
import lsfusion.server.logics.classes.data.ArrayClass;

import java.sql.*;

public abstract class DefaultSQLSyntax implements SQLSyntax {

    
    private static SQLSyntax[] syntaxes = null;
    private static SQLSyntax[] getSyntaxes() {
        if(syntaxes == null) 
            syntaxes = new SQLSyntax[] {OracleSQLSyntax.instance, MSSQLSQLSyntax.instance, MySQLSQLSyntax.instance,
                    PostgreSQLSyntax.instance, InformixSQLSyntax.instance, FirebirdSQLSyntax.instance};
        return syntaxes;
    }

    public static SQLSyntax getSyntax(String url) throws SQLException {
        String driverName = DriverManager.getDriver(url).getClass().getCanonicalName();
        for(SQLSyntax syntax : getSyntaxes())
            if(syntax.getClassName().equals(driverName))
                return syntax;
        return UnknownSQLSyntax.instance;
    }
    
    protected static String genTypePostfix(ImList<Type> types) {
        return genTypePostfix(types, new boolean[types.size()]);
    }

    public static String genTypePostfix(ImList<Type> types, boolean[] desc) {
        String result = "";
        for(int i=0,size=types.size();i<size;i++)
            result = (result.length()==0?"":result + "_") + types.get(i).getSID() + (desc[i]?"_D":"");
        return result;
    }

    public static String genSafeCastName(Type type, Integer sourceType) {
        boolean isInt = sourceType == 0;
        boolean isStr = sourceType == 1;
        return "scast_" + type.getSID() + (isInt ? "_int" : isStr ? "_str": "");
    }

    public String getBPTextType() {
        throw new UnsupportedOperationException();
    }

    public int getBPTextSQL() {
        throw new UnsupportedOperationException();
    }

    public String getStringType(int length) {
        return "char(" + length + ")";
    }

    public int getStringSQL() {
        return Types.CHAR;
    }

    @Override
    public String getVarStringType(int length) {
        return "varchar(" + length + ")";
    }

    @Override
    public String getAnalyze() {
        throw new UnsupportedOperationException();
    }

    @Override
    public String getVacuumDB() {
        throw new UnsupportedOperationException();
    }

    @Override
    public int getVarStringSQL() {
        return Types.VARCHAR;
    }

    public String getNumericType(ExtInt precision, ExtInt scale) {
        return precision.isUnlimited() ? "numeric" : ("numeric(" + precision + "," + scale + ")");
    }

    public int getNumericSQL() {
        return Types.NUMERIC;
    }

    public String getIntegerType() {
        return "integer";
    }

    public int getIntegerSQL() {
        return Types.INTEGER;
    }

    public String getDateType() {
        return "date";
    }

    public int getDateSQL() {
        return Types.DATE;
    }

    public String getDateTimeType(ExtInt millisLength) {
        return getMillisLimitedDateTimeType("timestamp", millisLength);
    }

    public String getZDateTimeType(ExtInt millisLength) {
        return getMillisLimitedDateTimeType("timestamptz", millisLength);
    }

    public int getDateTimeSQL() {
        return Types.TIMESTAMP;
    }

    public int getZDateTimeSQL() {
        return Types.TIMESTAMP_WITH_TIMEZONE;
    }

    public String getTimeType(ExtInt millisLength) {
        return getMillisLimitedDateTimeType("time", millisLength);
    }

    private String getMillisLimitedDateTimeType(String name, ExtInt millisLength) {
        return name + (millisLength.isUnlimited() ? "" : ("(" + millisLength.value + ")"));
    }

    public int getTimeSQL() {
        return Types.TIME;
    }


    @Override
    public int getIntervalSQL() {
        return Types.NUMERIC;
    }

    public String getLongType() {
        return "long";
    }

    public int getLongSQL() {
        return Types.BIGINT;
    }

    public String getDoubleType() {
        return "double precision";
    }

    public int getDoubleSQL() {
        return Types.DOUBLE;
    }

    public int getBitSQL() {
        return Types.INTEGER;
    }

    public String getTextType() {
        return "text";
    }

    public int getTextSQL() {
        return Types.VARCHAR;
    }

    public boolean hasDriverCompositeProblem() {
        return false;
    }

    public int getCompositeSQL() {
        return Types.BINARY;
    }

    public String getByteArrayType() {
        return "longvarbinary";
    }

    public int getByteArraySQL() {
        return Types.LONGVARBINARY;
    }

    public String getJSON() {
        return "jsonb";
    }

    public String getJSONText() {
        return "json";
    }

    @Override
    public String getJSONObject(ImList<String> names, ImList<String> values) {
        // RETURNING text : when it is jsonb, PostgreSQL leaves out the null of JSON too
        return "NULLIF(json_object(" + names.toString((i, name) -> getStringLiteral(name) + " VALUE " + values.get(i), ",") + " ABSENT ON NULL RETURNING text),'{}')";
    }

    public String getXML() {
        return "xml";
    }

    public String getTSVector() {
        return "tsvector";
    }

    public String getTSQuery() {
        return "tsquery";
    }

    public int getColorSQL() {
        return Types.INTEGER;
    }

    public String getBitString(Boolean value) {
        return (value ? "1" : "0");
    }

    @Override
    public String getBitCastFromObject(String value) {
        return "CASE WHEN " + value + " IS NOT NULL THEN 1 ELSE NULL END";
    }

    public int updateModel() {
        return 0;
    }

    // по умолчанию
    public String getClustered() {
        return "CLUSTERED ";
    }

    // у SQL сервера что-то гдючит ISNULL (а значит скорее всего и COALESCE) когда в подзапросе просто число указывается
    public boolean isNullSafe() {
        return true;
    }

    public String getCommandEnd() {
        return "";
    }

    public String getCreateSessionTable(String tableName, String declareString) {
        return "CREATE TEMPORARY TABLE " + tableName + " (" + declareString + ")";
    }

    public String getSessionTableName(String tableName) {
        return tableName;
    }

    public String getQueryName(String tableName, SessionTable.TypeStruct type, StringBuilder envString, boolean usedRecursion, EnsureTypeEnvironment typeEnv) {
        return getSessionTableName(tableName);
    }

    public boolean isGreatest() {
        return true;
    }

    public boolean useFJ() {
        return false;
    }

    public boolean orderUnion() {
        return false;
    }

    public String getDropSessionTable(String tableName) {
        return "DROP TABLE " + getSessionTableName(tableName);
    }

    public String getOrderDirection(boolean descending, boolean notNull) {
        return descending ? "DESC" : "ASC";
    }

    public boolean nullUnionTrouble() {
        return false;
    }

    public boolean inlineTrouble() {
        return false;
    }

    public boolean inlineSelfJoinTrouble() {
        return false;
    }

    public String getHour() {
        return "EXTRACT(HOUR FROM CURRENT_TIME)";
    }

    public String getMinute() {
        return "EXTRACT(MINUTE FROM CURRENT_TIME)";
    }

    public String getEpoch() {
        return "EXTRACT(EPOCH FROM LOCALTIMESTAMP)";
    }

    public String getDateTimeMillis() {
        return "DATE_TRUNC('milliseconds', LOCALTIMESTAMP)";
    }
    
    public String getDateTime() {
        return "DATE_TRUNC('second', LOCALTIMESTAMP)";
    }

    public String getTypeChange(Type oldType, Type type, String name, MStaticExecuteEnvironment env) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String getPrefixSearchQuery(boolean exact) {
        return exact ? "prefixSearchExact" : "prefixSearch";
    }

    public String getPrefixSearchLikeQuery() {
        return "prefixSearchLike";
    }

    public String getInsensitiveLike() {
        return "LIKE";
    }

    public boolean supportGroupNumbers() {
        return false;
    }

    public String getCountDistinct(String field) {
        return "COUNT(DISTINCT " + field + ")";
    }

    public String getCount(String field) {
        return "COUNT(" + field + ")";
    }

    public boolean noMaxImplicitCast() {
        return false;
    }

    public boolean noDynamicSampling() {
        return false;
    }

    public void setLogLevel(int level) {
    }

    public boolean orderTopProblem() {
        throw new RuntimeException("unknown");
    }

    public String getConcTypeName(ConcatenateType type) {
        return "T" + genTypePostfix(type.getTypes(), type.getDesc());
    }

    public String getIIF(String ifWhere, String trueExpr, String falseExpr) {
        return "CASE WHEN " + ifWhere + " THEN " + trueExpr + " ELSE " + falseExpr + " END";
    }

    public String getAndExpr(String where, String expr, Type type, TypeEnvironment typeEnv) {
        return getIIF(where, expr, SQLSyntax.NULL);
    }

    public String getTableTypeName(SessionTable.TypeStruct tableType) {
        throw new UnsupportedOperationException();
    }

    public boolean noDynamicSQL() {
        throw new UnsupportedOperationException();
    }

    public boolean enabledCTE() {
        throw new UnsupportedOperationException();
    }

    public String getSafeCastNameFnc(Type type, Integer sourceType) {
        return genSafeCastName(type, sourceType);
    }

    public boolean isDeadLock(SQLException e) {
        throw new UnsupportedOperationException();
    }

    public boolean isUpdateConflict(SQLException e) {
        throw new UnsupportedOperationException();
    }

    public boolean isUniqueViolation(SQLException e) {
        throw new UnsupportedOperationException();
    }

    public boolean isTableDoesNotExist(SQLException e) {
        return false;
    }

    public boolean isTimeout(SQLException e) {
        return false;
    }

    public String getRetryWithReason(SQLException e) {
        return null;
    }

    public String getRandom() {
        return "random()";
    }

    public boolean isTransactionCanceled(SQLException e) {
        throw new UnsupportedOperationException();
    }

    public boolean isConnectionClosed(SQLException e) {
        return false;
    }

    public boolean hasJDBCTimeoutMultiThreadProblem() {
        throw new UnsupportedOperationException();
    }

    public void setACID(Statement statement, boolean acid) throws SQLException {
    }

    public void setQueryTimeout(Statement statement, long setTimeout) throws SQLException {
        throw new UnsupportedOperationException();
    }

    public String getMetaName(String name) {
        return name;
    }

    public String getFieldName(String name) {
        return name;
    }

    // letters, digits, underscores and dollars, not starting with a digit or a dollar, any non-ASCII character counting
    // as a letter
    public boolean isFieldName(String name) {
        if (name.isEmpty())
            return false;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (!(c >= 0x80 || c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c == '_' || i > 0 && (c >= '0' && c <= '9' || c == '$')))
                return false;
        }
        return true;
    }

    protected String escapeID(String ID) {
        return '"' + ID + '"';
    }

    public String getTableName(String name) {
        return name;
    }

    public String getGlobalTableName(String name) {
        return name;
    }

    public String getConstraintName(String name) {
        return name;
    }

    public String getIndexName(String name) {
        return name;
    }

    public boolean hasSelectivityProblem() {
        return false;
    }

    public String getAdjustSelectivityPredicate() {
        throw new UnsupportedOperationException();
    }

    public String getStringConcatenate() {
        return "+";
    }

    public String getArrayConcatenate(ArrayClass arrayClass, String prm1, String prm2, TypeEnvironment env) {
        throw new UnsupportedOperationException();
    }

    public boolean supportGroupSingleValue() {
        return true;
    }

    public String getAnyValueFunc() {
        throw new UnsupportedOperationException();
    }

    public String getStringCFunc() {
        throw new UnsupportedOperationException();
    }

    public String getLastFunc() {
        throw new UnsupportedOperationException();
    }

    public String getNotSafeConcatenateSource(ConcatenateType type, ImList<String> exprs, TypeEnvironment typeEnv) {
        throw new UnsupportedOperationException();
    }

    public boolean isIndexNameLocal() {
        throw new UnsupportedOperationException();
    }

    public String getParamUsage(int num) {
        throw new UnsupportedOperationException();
    }

    public String getRecursion(ImList<FunctionType> types, String recName, String initialSelect, String stepSelect, String stepSmallSelect, int smallLimit, String fieldDeclare, String outerParams, TypeEnvironment typeEnv) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String getStringLiteral(String string) {
        return "'" + string.replace("'", "''") + "'";
    }

    @Override
    public String wrapSubQueryRecursion(String string) {
        return string;
    }

    public String getArrayConstructor(String source, ArrayClass rowType, TypeEnvironment env) {
        throw new UnsupportedOperationException();
    }

    public String getArrayType(ArrayClass arrayClass, TypeEnvironment typeEnv) {
        throw new UnsupportedOperationException();
    }

    public String getInArray(String element, String array) {
        throw new UnsupportedOperationException();
    }

    public boolean doesNotTrimWhenCastToVarChar() {
        throw new UnsupportedOperationException();
    }

    public boolean doesNotTrimWhenSumStrings() {
        throw new UnsupportedOperationException();
    }

    public boolean hasGroupByConstantProblem() {
        return false;
    }

    public String getRenameColumn(String table, String columnName, String newColumnName) {
        return "ALTER TABLE " + table + " RENAME " + columnName + " TO " + newColumnName;
    }

    public String getMaxMin(boolean max, String expr1, String expr2, Type type, TypeEnvironment typeEnv) {
        throw new UnsupportedOperationException();
    }

    // должно быть синхронизировано с StaticClass.isZero
    public String getNotZero(String expr, Type type, TypeEnvironment typeEnv) {
        throw new UnsupportedOperationException();
    }

    public boolean supportsAnalyzeSessionTable() {
        return false;
    }

    public boolean supportsDisableNestedLoop() {
        return false;
    }

    public boolean supportsDeadLockPriority() {
        return true;
    }

    public boolean supportsNoCount() {
        return false;
    }

    public String getVolatileStats(boolean on) {
        throw new UnsupportedOperationException();
    }

    public String getChangeColumnType() {
        return "";
    }

    public SQLSyntaxType getSyntaxType() {
        throw new UnsupportedOperationException();
    }

    public Date fixDate(Date value) {
        return value;
    }

    public Timestamp fixDateTime(Timestamp value) {
        return value;
    }

    public boolean hasAggConcProblem() {
        return false;
    }

    public boolean hasNotNullIndexProblem() {
        return false;
    }

    public boolean hasNullWhereEstimateProblem() {
        return false;
    }

    public boolean hasTransactionSavepointProblem() { // если при ошибке откатить можно только всю транзакцию
        return false;
    }

    public String getAnalyzeSessionTable(String table) {
        return "ANALYZE " + table;
    }
    public String getVacuumSessionTable(String table, int serverMajorVersion, boolean keepPages) {
        return "VACUUM " + table;
    }

    @Override
    public String getDeadlockPriority(Long priority) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean useFailedTimeInDeadlockPriority() {
        return false;
    }

    @Override
    public int getFloatingDivisionProblem() {
        return -1;
    }

    @Override
    public String getCancelActiveTaskQuery(Integer pid) {
        throw new UnsupportedOperationException();
    }
}
