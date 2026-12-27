package lsfusion.server.data.expr.formula;

import lsfusion.base.col.interfaces.immutable.ImList;

// JSON object of the fields whose JSON is not NULL : {"a":5,"b":null}, NULL if there are none
public class JSONBuildFormulaImpl extends AJSONFormulaImpl implements FormulaUnionImpl {

    private final ImList<String> fields;

    public JSONBuildFormulaImpl(ImList<String> fields, boolean returnString) {
        super(returnString);

        this.fields = fields;
    }

    @Override
    public boolean supportRemoveNull() {
        return false;
    }

    @Override
    public boolean supportSingleSimplify() {
        return false;
    }

    @Override
    public boolean supportNeedValue() {
        return true;
    }

    @Override
    public String getSource(ExprSource source) {
        return source.getSyntax().getJSONObject(fields, fields.mapListValues((i, field) -> source.getSource(i))) + "::" + getSQLType();
    }

    @Override
    public int hashCode() {
        return 31 * fields.hashCode() + (returnString ? 1 : 0);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof JSONBuildFormulaImpl && fields.equals(((JSONBuildFormulaImpl) o).fields) && returnString == ((JSONBuildFormulaImpl) o).returnString;
    }
}
