package lsfusion.server.data.where.classes;

import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.mutability.TwinImmutableObject;
import lsfusion.server.data.caches.AbstractOuterContext;
import lsfusion.server.data.caches.OuterContext;
import lsfusion.server.data.caches.hash.HashContext;
import lsfusion.server.data.expr.BaseExpr;
import lsfusion.server.data.expr.key.ParamExpr;
import lsfusion.server.data.translate.MapTranslate;

// a key compared with an expression with no static class (e = d + 1), the key takes its type from that expression, see MeanClassWhere.keyTypes
public class KeyTypeExpr extends AbstractOuterContext<KeyTypeExpr> {

    public final ParamExpr key;
    public final BaseExpr expr;

    public KeyTypeExpr(ParamExpr key, BaseExpr expr) {
        this.key = key;
        this.expr = expr;
    }

    protected ImSet<OuterContext> calculateOuterDepends() {
        return SetFact.toSet(key, expr);
    }

    protected KeyTypeExpr translate(MapTranslate translator) {
        return new KeyTypeExpr(translator.translate(key), expr.translateOuter(translator));
    }

    public int hash(HashContext hash) {
        return 31 * key.hashOuter(hash) + expr.hashOuter(hash);
    }

    public boolean calcTwins(TwinImmutableObject o) {
        return key.equals(((KeyTypeExpr) o).key) && expr.equals(((KeyTypeExpr) o).expr);
    }

    public String toString() {
        return key + " : " + expr;
    }
}
