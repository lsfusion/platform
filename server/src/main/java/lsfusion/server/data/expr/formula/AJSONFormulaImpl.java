package lsfusion.server.data.expr.formula;

import lsfusion.server.data.type.Type;
import lsfusion.server.logics.classes.data.file.AJSONClass;

public abstract class AJSONFormulaImpl implements FormulaImpl {

    protected final boolean returnString;

    protected AJSONFormulaImpl(boolean returnString) {
        this.returnString = returnString;
    }

    protected String getSQLType() {
        return returnString ? "json" : "jsonb";
    }

    @Override
    public Type getType(ExprType source) {
        return AJSONClass.get(returnString);
    }
}
