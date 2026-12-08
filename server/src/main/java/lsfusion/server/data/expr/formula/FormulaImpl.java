package lsfusion.server.data.expr.formula;

import lsfusion.server.data.type.Type;

public interface FormulaImpl {
    Type getType(ExprType source);

    // the type for the static class of an expression, which is built without the classes of the keys
    // differs from getType when an operand of unknown type can change the result type (e.g. unknown + 1 can be INTEGER or DATE)
    default Type getStaticType(ExprType source) {
        return getType(source);
    }

    String getSource(ExprSource source);
}
