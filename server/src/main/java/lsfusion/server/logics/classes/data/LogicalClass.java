package lsfusion.server.logics.classes.data;

import lsfusion.server.logics.form.stat.struct.export.plain.dbf.JDBFException;
import lsfusion.interop.base.view.FlexAlignment;
import lsfusion.interop.classes.DataType;
import lsfusion.interop.form.property.ExtInt;
import lsfusion.server.data.sql.syntax.SQLSyntax;
import lsfusion.server.data.stat.Stat;
import lsfusion.server.data.type.DBType;
import lsfusion.server.data.type.ObjectType;
import lsfusion.server.data.type.Type;
import lsfusion.server.data.type.exec.TypeEnvironment;
import lsfusion.server.logics.classes.data.integral.IntegerClass;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.FormInstanceContext;
import lsfusion.server.logics.form.stat.print.design.ReportDrawField;
import lsfusion.server.logics.form.stat.struct.export.plain.dbf.JDBField;
import lsfusion.server.logics.form.stat.struct.export.plain.xls.ExportXLSWriter;
import lsfusion.server.logics.form.stat.struct.imports.plain.dbf.DbfRecord;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.dev.i18n.LocalizedString;
import net.sf.jasperreports.engine.type.HorizontalTextAlignEnum;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.CellValue;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class LogicalClass extends DataClass<Boolean> {

    public static final LogicalClass instance = new LogicalClass(false);
    
    public static final LogicalClass threeStateInstance = new LogicalClass(true);

    static {
        DataClass.storeClass(instance);
        DataClass.storeClass(threeStateInstance);
    }

    public final boolean threeState;
    
    private LogicalClass(boolean threeState) { 
        super(LocalizedString.create("{classes.logical}"));
        this.threeState = threeState;
    }

    public int getReportPreferredWidth() { return 50; }

    public Class getReportJavaClass() {
        return Boolean.class;
    }

    @Override
    public void fillReportDrawField(ReportDrawField reportField) {
        super.fillReportDrawField(reportField);

        reportField.alignment = HorizontalTextAlignEnum.CENTER;
    }

    public byte getTypeID() {
        return threeState ? DataType.TLOGICAL : DataType.LOGICAL;
    }

    public DataClass getCompatible(DataClass compClass, boolean or) {
        return compClass instanceof LogicalClass && threeState == ((LogicalClass) compClass).threeState ? this : null;
    }

    public Boolean getDefaultValue() {
        return true;
    }

    @Override
    public DBType getDBType() {
        return IntegerClass.instance;
    }

    public String getDotNetType(SQLSyntax syntax, TypeEnvironment typeEnv) {
        return "SqlInt32";
    }

    public String getDotNetRead(String reader) {
        return reader + ".ReadInt32()";
    }
    public String getDotNetWrite(String writer, String value) {
        return writer + ".Write(" + value + ");";
    }

    @Override
    public int getBaseDotNetSize() {
        return 4;
    }
    public int getSQL(SQLSyntax syntax) {
        return syntax.getBitSQL();
    }

    @Override
    public String getCast(String value, SQLSyntax syntax, TypeEnvironment typeEnv, Type typeFrom, CastType castType) {
        if(typeFrom instanceof ObjectType)
            return syntax.getBitCastFromObject(value);
        return super.getCast(value, syntax, typeEnv, typeFrom, castType);
    }

    public Boolean read(Object value) {
        if (threeState) {
            if (value instanceof Boolean)
                return (Boolean) value;
            else if (value != null)
                return value.equals(1);
        } else {
            if (value instanceof Boolean)
                return (Boolean) value ? true : null;
            else if (value != null)
                return true;
        }
        return null;
    }

    @Override
    public boolean useInputTag(boolean isPanel, boolean useBootstrap, Type changeType) {
        return true; // see LogicalCellRenderer's assertion (isTagInput)
    }

    @Override
    public boolean hasToolbar(boolean isInputPanel) {
        return !Settings.get().isNoToolbarForBoolean();
    }

    @Override
    public Boolean read(ResultSet set, SQLSyntax syntax, String name) throws SQLException {
        return super.read(set, syntax, name);//set.getBoolean(name);
    }

    public boolean isSafeString(Object value) {
        return true;
    }
    public String getString(Object value, SQLSyntax syntax) {
        return syntax.getBitString((Boolean) value);
    }

    public void writeParam(PreparedStatement statement, int num, Object value, SQLSyntax syntax) throws SQLException {
        assert threeState || (Boolean)value;
        statement.setByte(num, (byte) (threeState ? ((Boolean) value ? 1 : 0) : 1));
    }

/*    public boolean isSafeString(Object value) {
        return true;
    }
    public String getString(Object value, SQLSyntax syntax) {
        return syntax.getBitString((Boolean) value);
    }

    public void writeParam(PreparedStatement statement, int num, Object value) throws SQLException {
        statement.setByte(num, (byte) ((Boolean)value?1:0));
    }
  */

    @Override
    public ExtInt getCharLength() {
        return new ExtInt(1);
    }

    @Override
    public FlexAlignment getValueAlignmentHorz() {
        return FlexAlignment.CENTER;
    }

    @Override
    public Boolean getInfiniteValue(boolean min) {
        return true;
    }

    public Boolean shiftValue(Boolean object, boolean back) {
        return object==null?true:null;
    }

    @Override
    public Boolean parseDBF(DbfRecord dbfRecord, String fieldName, String charset) {
        return readDBF(dbfRecord.getBoolean(fieldName));
    }
    // a logical given in JSON: its text by the string route, as an http request gives it (parseString) - true or false,
    // in any case -, an empty one no value, another text refused: "false" is not read as true; any other value as JSON
    // has it (readJSON), as a number class reads its text and its number (IntegralClass.parseJSON). A call's value is
    // read so on the client too (JSValueConverter.convertFromJSValue)
    @Override
    public Boolean parseJSON(Object value) throws JSONException, ParseException {
        if(value == null || value == JSONObject.NULL)
            return null;
        if(value instanceof String) {
            String string = (String) value;
            if(!string.isEmpty() && !string.equalsIgnoreCase("true") && !string.equalsIgnoreCase("false"))
                throw new ParseException("'" + string + "' is not a logical: true or false is required");
            return super.parseJSON(value);
        }
        return readJSON(value);
    }
    // ... a value as JSON has it: true or false; a finite number, approximated as a number of another class is - 0 is
    // false, another is true, as an import's flag 0 / 1 has it -; NaN or an infinity, an object or an array is refused
    @Override
    protected Boolean readJSON(Object value) throws ParseException {
        if(value instanceof Number) {
            BigDecimal number;
            try { // by its digits: a BigDecimal past a double's range is neither 0 nor an infinity
                number = new BigDecimal(value.toString());
            } catch (NumberFormatException e) { // NaN or an infinity
                throw new ParseException("'" + value + "' is not a logical: a number given for one is finite");
            }
            value = number.signum() != 0;
        }
        if(!(value instanceof Boolean))
            throw new ParseException("Boolean is required");
        return read(value);
    }
    @Override
    public Boolean parseXLS(Cell cell, CellValue formulaValue) throws ParseException {
        if(formulaValue.getCellType().equals(CellType.BOOLEAN))
            return readXLS(formulaValue.getBooleanValue());
        return super.parseXLS(cell, formulaValue);
    }

    @Override
    public Object formatJSON(Boolean object) {
        return formatBoolean(object);
    }

    @Override
    public String formatJSONSource(String valueSource, SQLSyntax syntax) {
        if(threeState)
            return "CASE WHEN " + valueSource + " IS NOT NULL THEN " +
                    "CASE WHEN " + valueSource + "=1 THEN TRUE ELSE FALSE END" + " ELSE NULL END";
        return "CASE WHEN " + valueSource + " IS NOT NULL THEN TRUE ELSE NULL END";
    }

    @Override
    public String getJSONType() {
        return "boolean";
    }

    @Override
    public void formatXLS(Boolean object, Cell cell, ExportXLSWriter.Styles styles) {
        Boolean result = formatBoolean(object);
        if(result != null) {
            cell.setCellValue(result);
        }
    }

    private Boolean formatBoolean(Boolean object) {
        if (threeState)
            return object;
        return object != null && object ? true : null;
    }

    public Boolean parseString(String s) throws ParseException {
        if (s != null) {
            if (s.equalsIgnoreCase("true"))
                return true;
            else if (threeState && s.equalsIgnoreCase("false"))
                return false;
        }
        return null;
    }

    public String getSID() {
        return threeState ? "TBOOLEAN" : "BOOLEAN";
    }

    @Override
    public Stat getTypeStat() {
        return Stat.ONE;
    }

    @Override
    public JDBField formatDBF(String fieldName) throws JDBFException {
        return JDBField.createField(fieldName, 'L', 1, 0);
    }

    public boolean calculateStat() {
        return false;
    }

    @Override
    public String getInputType(FormInstanceContext context) {
        return "checkbox";
    }
}
