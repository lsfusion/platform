package lsfusion.server.data.expr.formula;

import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.server.data.expr.BaseExpr;
import lsfusion.server.data.sql.syntax.SQLSyntax;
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
        if(type != null) {
            SQLSyntax syntax = source.getSyntax();
            if(!type.isSafeType()) // to_json(b) are polymorphic, and the SQL of a FORMULA is not always of the type of its class
                value = type.getCast(value, syntax, source.getMEnv());
            value = type.formatJSONSource(value, syntax);
        }

        return "to_" + getSQLType() + "(" + value + ")";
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
