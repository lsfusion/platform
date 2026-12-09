package lsfusion.server.data.table;

import lsfusion.server.data.sql.exception.SQLHandledException;

import java.sql.SQLException;

public abstract class FillTemporaryTable {

    public abstract Long fill(String name) throws SQLException, SQLHandledException;

    public boolean canBeNotEmptyIfFailed() {
        return false;
    }

    // a fill made to give a table new statistics (see SessionTable.updateStatistics) : it is analyzed even where the statistics of its row count would not ask for it (see
    // SQLTemporaryPool.analyzedRows)
    public boolean refreshesStatistics() {
        return false;
    }
}
