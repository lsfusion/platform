package lsfusion.server.logics.form.stat;

import lsfusion.base.col.interfaces.mutable.MExclSet;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.logics.form.stat.print.FormReportInterface;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.form.struct.property.PropertyReaderEntity;

import java.sql.SQLException;

// with headers, footers, etc.
public class ReportStaticDataGenerator extends StaticDataGenerator<PropertyReaderEntity> {

    public ReportStaticDataGenerator(FormReportInterface formInterface) throws SQLException, SQLHandledException {
        super(formInterface, true);
    }

    @Override
    protected void fillQueryProps(PropertyDrawEntity property, MExclSet<PropertyReaderEntity> mResult) {
        mResult.exclAddAll(property.getQueryProps());
    }
}
