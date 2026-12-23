package lsfusion.server.logics.form.stat.struct.imports.plain;

import lsfusion.base.ExceptionUtils;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImOrderMap;
import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.col.interfaces.mutable.MOrderExclSet;
import lsfusion.server.data.type.Type;
import lsfusion.server.logics.classes.data.DataClass;
import lsfusion.server.logics.classes.data.ParseException;
import lsfusion.server.logics.classes.data.StringClass;
import lsfusion.server.physics.admin.Settings;

import java.io.IOException;

public abstract class ImportMatrixIterator extends ImportPlainIterator {

    protected final boolean noHeader;

    public ImportMatrixIterator(final ImOrderMap<String, Type> fieldTypes, ImSet<String> strictFields, String wheres, boolean noHeader) {
        super(fieldTypes, strictFields, wheres);

        this.noHeader = noHeader;
    }

    private ImMap<String, Integer> fieldIndexMap;

    @Override
    protected ImOrderSet<String> readFields() throws IOException {
        if(!noHeader) {
            if(!nextRow(false))
                return SetFact.EMPTYORDER();

            return readHeader();
        } else {
            ImOrderMap<String, Integer> sourceMap = nameToIndexColumnsMapping;
            fieldIndexMap = sourceMap.getMap();
            return sourceMap.keyOrderSet();
        }
    }

    protected ImOrderSet<String> readHeader() { // from the current row
        MOrderExclSet<String> mFields = SetFact.mOrderExclSet();
        int i = 0;
        while(true) {
            String nameValue = null;
            try {
                nameValue = (String) getPropValue(i, nameClass);
            } catch (ParseException ignored) {
            }
            if(nameValue == null || nameValue.isEmpty() || mFields.contains(nameValue)) {
                if(isLastValue(i)) {
                    break;
                } else {
                    nameValue = "_gecnshfljr" + i;
                }
            }
            i++;
            mFields.exclAdd(nameValue);
        }
        ImOrderSet<String> fields = mFields.immutableOrder();
        fieldIndexMap = fields.mapOrderValues((int index) -> index);
        return fields;
    }

    public static final DataClass nameClass = StringClass.text;

    @Override
    protected Object getPropValue(String name, Type type) throws ParseException {
        Integer fieldIndex = fieldIndexMap.get(name);
        try {
            return getPropValue(fieldIndex, type);
        } catch (ParseException e) {
            if(!noHeader) // ignoring all exceptions
                throw ExceptionUtils.propagate(e, ParseException.class);
            return null;
        }
    }

    protected abstract Object getPropValue(Integer fieldIndex, Type type) throws ParseException;

    protected abstract boolean isLastValue(Integer fieldIndex);

    public final static ImOrderMap<String, Integer> nameToIndexColumnsMapping = ListFact.consecutiveList(Settings.get().getMaxColumnsInPlainImportExport(), 0).mapOrderKeys(ImportMatrixIterator::nameToIndex);

    private static String nameToIndex(int index) {
        String columnName = "";
        int resultLen = 1;
        final int LETTERS_CNT = 26;
        int sameLenCnt = LETTERS_CNT;
        while (sameLenCnt <= index) {
            ++resultLen;
            index -= sameLenCnt;
            sameLenCnt *= LETTERS_CNT;
        }

        for (int i = 0; i < resultLen; ++i) {
            columnName = (char)('A' + (index % LETTERS_CNT)) + columnName;
            index /= LETTERS_CNT;
        }
        return columnName;
    }
}
