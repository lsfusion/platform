package lsfusion.server.logics.form.stat;

import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.logics.form.struct.property.PropertyReaderEntity;

import java.sql.SQLException;

public class ExportStaticDataGenerator extends StaticDataGenerator<PropertyReaderEntity> {

    public ExportStaticDataGenerator(FormDataInterface formInterface) throws SQLException, SQLHandledException {
        super(formInterface, false);
    }
}
