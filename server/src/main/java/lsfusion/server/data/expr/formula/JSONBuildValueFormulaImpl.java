package lsfusion.server.data.expr.formula;

import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.server.data.expr.BaseExpr;
import lsfusion.server.data.type.Type;

// JSON of one value : 5, "x", true
public class JSONBuildValueFormulaImpl extends AJSONFormulaImpl implements FormulaJoinImpl {

    public JSONBuildValueFormulaImpl(boolean returnString) {
        super(returnString);
    }

    @Override
    public boolean hasNotNull(ImList<BaseExpr> exprs) {
        return false;
    }

    @Override
    public String getSource(ExprSource source) {
        String value = source.getSource(0);
        Type type = source.getType(0);
        if(type != null)
            value = type.formatJSONSource(value, source.getSyntax());

        return "to_" + getSQLType() + "(COALESCE(" + value + ",NULL))"; // COALESCE gives a type to a literal that has none
    }

    @Override
    public int hashCode() {
        return returnString ? 1 : 0;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof JSONBuildValueFormulaImpl && returnString == ((JSONBuildValueFormulaImpl) o).returnString;
    }
}
