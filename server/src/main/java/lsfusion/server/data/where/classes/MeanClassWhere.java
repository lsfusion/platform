package lsfusion.server.data.where.classes;

import lsfusion.base.BaseUtils;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.col.interfaces.mutable.MSet;
import lsfusion.base.mutability.TwinImmutableObject;
import lsfusion.server.data.caches.AbstractOuterContext;
import lsfusion.server.data.caches.OuterContext;
import lsfusion.server.data.caches.hash.HashContext;
import lsfusion.server.data.expr.BaseExpr;
import lsfusion.server.data.expr.classes.VariableClassExpr;
import lsfusion.server.data.translate.MapTranslate;
import lsfusion.server.data.translate.TranslateContext;
import lsfusion.server.data.where.DNFWheres;
import lsfusion.server.data.where.Equal;
import lsfusion.server.data.where.EqualMap;

// не будем выделять общий функционал с InnerWhere потому как он весьма сомнительные
public class MeanClassWhere extends AbstractOuterContext<MeanClassWhere> implements DNFWheres.Interface<MeanClassWhere>, TranslateContext<MeanClassWhere> {

    public final static MeanClassWhere TRUE = new MeanClassWhere(ClassExprWhere.TRUE); 

    private final ClassExprWhere classWhere;
    private final ClassExprWhere classNotWhere;
    private final ImSet<ImSet<VariableClassExpr>> equals;
    private final ImSet<ImSet<VariableClassExpr>> greaters; // нужны для выведения классов для случаев a<5
    // keys compared with expressions with no static class (e = d + 1), typed by those expressions when the classes are known, see ClassExprWhere.andKeyTypes
    private final ImSet<KeyTypeExpr> keyTypes;

    public ClassExprWhere getClassWhere(BaseExpr operator1, BaseExpr operator2, boolean isEquals) {
        assert classNotWhere.isFalse();
        if(operator1 instanceof VariableClassExpr && operator2 instanceof VariableClassExpr) {
            assert equals.size() + greaters.size() == 1 && ((equals.size()==1)==isEquals);
            EqualMap equalMap = new EqualMap(2);
            equalMap.add(operator1,operator2);
            return classWhere.andEquals(equalMap, !isEquals); // keyTypes is empty here, both operands are VariableClassExpr
        } else {
            assert equals.size() + greaters.size() == 0;
            return classWhere.andKeyTypes(keyTypes);
        }
    }

    private static int getCompSize(ImSet<ImSet<VariableClassExpr>> comps) {
        int result = 0;
        for(int i=0;i<comps.size();i++)
            result += comps.get(i).size();
        return result;
    }

    private static void fillEqualMap(ImSet<ImSet<VariableClassExpr>> comps, EqualMap equalMap) { // избыточное выполнение, но пока не важно
        for(int i=0;i<comps.size();i++) {
            ImSet<VariableClassExpr> equal = comps.get(i);
            VariableClassExpr firstEqual = equal.get(0);
            for(int j=1;j<equal.size();j++)
                equalMap.add(firstEqual, equal.get(j));
        }
    }

    private ClassExprWhere andComps(ClassExprWhere where) {
        EqualMap equalMap = new EqualMap((getCompSize(equals) + getCompSize(greaters)) *2);

        fillEqualMap(equals, equalMap); // сливаем equals
        where = where.andEquals(equalMap);

        fillEqualMap(greaters, equalMap); // тут могла быть проблема с staticExpr'ами, но здесь она изначально решена, так как и equals и greaters работают с VariableClassExpr
        return where.andEquals(equalMap, true);
    }

    public ClassExprWhere getClassWhere() {
        ClassExprWhere eqClassNotWhere = andComps(classNotWhere);
        ClassExprWhere result = andComps(classWhere).andNot(eqClassNotWhere);

        // a key typed by an expression gives its class to the keys compared with it (f = e AND e = d + 1), so the comps are merged again
        // each round types at least one more key, so it stops
        ClassExprWhere typed;
        while((typed = result.andKeyTypes(keyTypes)) != result)
            result = andComps(typed).andNot(eqClassNotWhere);
        return result;
    }

    public ImSet<KeyTypeExpr> getKeyTypes() {
        return keyTypes;
    }

    public MeanClassWhere(ClassExprWhere classWhere) {
        this(classWhere, SetFact.EMPTY(), true);
    }
    
    public MeanClassWhere(ClassExprWhere classWhere, boolean not) {
        this(ClassExprWhere.TRUE, classWhere, SetFact.EMPTY(), SetFact.EMPTY());
        assert not;
    }

    public MeanClassWhere(ClassExprWhere classWhere, ImSet<ImSet<VariableClassExpr>> comps, boolean isEquals) {
        this(classWhere, comps, isEquals, SetFact.EMPTY());
    }

    public MeanClassWhere(ClassExprWhere classWhere, ImSet<ImSet<VariableClassExpr>> comps, boolean isEquals, ImSet<KeyTypeExpr> keyTypes) {
        this(classWhere, ClassExprWhere.FALSE, isEquals ? comps : SetFact.EMPTY(), isEquals ? SetFact.EMPTY() : comps, keyTypes);
    }

    public MeanClassWhere(ClassExprWhere classWhere, ClassExprWhere classNotWhere, ImSet<ImSet<VariableClassExpr>> equals, ImSet<ImSet<VariableClassExpr>> greaters) {
        this(classWhere, classNotWhere, equals, greaters, SetFact.EMPTY());
    }

    public MeanClassWhere(ClassExprWhere classWhere, ClassExprWhere classNotWhere, ImSet<ImSet<VariableClassExpr>> equals, ImSet<ImSet<VariableClassExpr>> greaters, ImSet<KeyTypeExpr> keyTypes) {
        this.classWhere = classWhere;
        this.classNotWhere = classNotWhere;
        this.equals = equals;
        this.greaters = greaters;
        this.keyTypes = keyTypes;
    }

    // пока так потом компоненты надо образовывать будет
    public MeanClassWhere and(MeanClassWhere where) {
        return new MeanClassWhere(classWhere.and(where.classWhere), classNotWhere.or(where.classNotWhere), andComps(equals, where.equals), andComps(greaters, where.greaters), keyTypes.merge(where.keyTypes));
    }

    private static ImSet<ImSet<VariableClassExpr>> andComps(ImSet<ImSet<VariableClassExpr>> comps, ImSet<ImSet<VariableClassExpr>> whereComps) {
        EqualMap equalMap = new EqualMap((getCompSize(comps) + getCompSize(whereComps)) * 2);
        fillEqualMap(comps, equalMap);
        fillEqualMap(whereComps, equalMap);

        MSet<ImSet<VariableClassExpr>> mAndEquals = SetFact.mSet();
        for(int i=0;i<equalMap.num;i++) {
            Equal equal = equalMap.comps[i];
            if(!equal.dropped)
                mAndEquals.add(BaseUtils.immutableCast(SetFact.toExclSet(equal.size, equal.exprs)));
        }
        return mAndEquals.immutable();
    }

    public MeanClassWhere translate(final MapTranslate translator) {
        return new MeanClassWhere(classWhere.translateOuter(translator), classNotWhere.translateOuter(translator), translateComps(translator, equals), translateComps(translator, greaters), keyTypes.mapSetValues(keyType -> keyType.translateOuter(translator)));
    }

    private ImSet<ImSet<VariableClassExpr>> translateComps(final MapTranslate translator, ImSet<ImSet<VariableClassExpr>> comps) {
        return comps.mapSetValues(translator::translateVariable);
    }

    public int hash(HashContext hash) {
        return 31 * (31 * (31 * (classWhere.hashOuter(hash) * 31 + classNotWhere.hashOuter(hash)) + hashComps(hash, equals)) + hashComps(hash, greaters)) + AbstractOuterContext.hashOuter(keyTypes, hash);
    }

    private static int hashComps(HashContext hash, ImSet<ImSet<VariableClassExpr>> comps) {
        int result = 0;
        for(int i=0,size= comps.size();i<size;i++)
            result ^= AbstractOuterContext.hashOuter(comps.get(i), hash);
        return result;
    }

    protected boolean isComplex() {
        return true;
    }

    public ImSet<OuterContext> calculateOuterDepends() {
        return classWhere.getOuterDepends().merge(classNotWhere.getOuterDepends()).merge(getOuterDepends(equals)).merge(getOuterDepends(greaters)).merge(BaseUtils.<ImSet<OuterContext>>immutableCast(keyTypes));
    }

    private static ImSet<OuterContext> getOuterDepends(ImSet<ImSet<VariableClassExpr>> comps) {
        MSet<OuterContext> mEqualContext = SetFact.mSet();
        for(int i=0,size= comps.size();i<size;i++)
            mEqualContext.addAll(comps.get(i));
        return mEqualContext.immutable();
    }

    public boolean calcTwins(TwinImmutableObject o) {
        return classWhere.equals(((MeanClassWhere) o).classWhere) && classNotWhere.equals(((MeanClassWhere) o).classNotWhere) && equals.equals(((MeanClassWhere) o).equals) && greaters.equals(((MeanClassWhere) o).greaters) && keyTypes.equals(((MeanClassWhere) o).keyTypes);
    }

    public String toString() {
        return classWhere.toString() + " N " + classNotWhere.toString() + " " + equals.toString() + " " + greaters.toString() + " " + keyTypes;
    }
}
